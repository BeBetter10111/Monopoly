/**
 * Game audio, generated live with the Web Audio API: an original 8-bar chiptune loop and short sound effects.
 * No audio files and no copyrighted music. Browsers only allow sound after a click or key press,
 * so music starts on the first interaction when it is switched on.
 */

export type Sfx = 'click' | 'dice' | 'coin' | 'card' | 'jail' | 'turn' | 'win' | 'error' | 'trap' | 'notify' | 'bid';

interface Prefs {
  music: boolean;
  sfx: boolean;
}

const PREFS_KEY = 'monopoly.sound';
const MUSIC_VOLUME = 0.07;
const SFX_VOLUME = 0.22;

let ctx: AudioContext | null = null;
let musicGain: GainNode | null = null;
let sfxGain: GainNode | null = null;
let pulseWave: PeriodicWave | null = null;
let noiseBuffer: AudioBuffer | null = null;
let prefs: Prefs = loadPrefs();
const listeners = new Set<(p: Prefs) => void>();

function loadPrefs(): Prefs {
  try {
    const raw = localStorage.getItem(PREFS_KEY);
    if (raw) return { music: false, sfx: true, ...JSON.parse(raw) };
  } catch {
    /* ignore */
  }
  return { music: false, sfx: true };
}

function savePrefs() {
  try {
    localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
  } catch {
    /* ignore */
  }
  listeners.forEach((l) => l({ ...prefs }));
}

export function getSoundPrefs(): Prefs {
  return { ...prefs };
}

export function onSoundPrefsChange(listener: (p: Prefs) => void): () => void {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

/** Creates the audio graph lazily (must happen after a user gesture). */
function audio(): AudioContext | null {
  if (typeof window === 'undefined') return null;
  if (!ctx) {
    const Ctor = window.AudioContext ?? (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!Ctor) return null;
    ctx = new Ctor();
    const master = ctx.createGain();
    master.gain.value = 1;
    master.connect(ctx.destination);
    musicGain = ctx.createGain();
    musicGain.gain.value = 0;
    musicGain.connect(master);
    sfxGain = ctx.createGain();
    sfxGain.gain.value = SFX_VOLUME;
    sfxGain.connect(master);

    // 25% pulse wave: the classic "chiptune" lead sound.
    const n = 32;
    const real = new Float32Array(n);
    const imag = new Float32Array(n);
    for (let i = 1; i < n; i++) imag[i] = (2 / (i * Math.PI)) * Math.sin(i * Math.PI * 0.25);
    pulseWave = ctx.createPeriodicWave(real, imag);

    noiseBuffer = ctx.createBuffer(1, ctx.sampleRate * 0.5, ctx.sampleRate);
    const data = noiseBuffer.getChannelData(0);
    for (let i = 0; i < data.length; i++) data[i] = Math.random() * 2 - 1;
  }
  if (ctx.state === 'suspended') ctx.resume().catch(() => undefined);
  return ctx;
}

const midiToHz = (m: number) => 440 * Math.pow(2, (m - 69) / 12);

function tone(
  out: AudioNode,
  freq: number,
  start: number,
  duration: number,
  type: OscillatorType | 'pulse',
  volume: number,
  slideTo?: number,
) {
  const c = ctx!;
  const osc = c.createOscillator();
  if (type === 'pulse' && pulseWave) osc.setPeriodicWave(pulseWave);
  else osc.type = type === 'pulse' ? 'square' : type;
  osc.frequency.setValueAtTime(freq, start);
  if (slideTo) osc.frequency.exponentialRampToValueAtTime(slideTo, start + duration);
  const g = c.createGain();
  g.gain.setValueAtTime(0.0001, start);
  g.gain.exponentialRampToValueAtTime(volume, start + 0.008);
  g.gain.exponentialRampToValueAtTime(0.0001, start + duration);
  osc.connect(g).connect(out);
  osc.start(start);
  osc.stop(start + duration + 0.02);
}

function noise(out: AudioNode, start: number, duration: number, volume: number, filterHz: number, filterType: BiquadFilterType = 'highpass') {
  const c = ctx!;
  const src = c.createBufferSource();
  src.buffer = noiseBuffer;
  const filter = c.createBiquadFilter();
  filter.type = filterType;
  filter.frequency.value = filterHz;
  const g = c.createGain();
  g.gain.setValueAtTime(volume, start);
  g.gain.exponentialRampToValueAtTime(0.0001, start + duration);
  src.connect(filter).connect(g).connect(out);
  src.start(start);
  src.stop(start + duration + 0.02);
}

// ═════════════════════════ music ═════════════════════════

/** Original melody, one value per eighth note (null = rest). Chords: C Am F G | C Am Dm G. */
const MELODY: (number | null)[] = [
  76, 79, 84, 79, 76, null, 74, 76,
  72, 76, 81, 76, 72, null, 71, 72,
  69, 72, 77, 81, 79, 77, 76, 77,
  79, null, 74, null, 71, 74, 79, null,
  76, 79, 84, 86, 88, 86, 84, 79,
  81, 79, 76, 72, 76, null, 81, null,
  77, 76, 74, 77, 81, 79, 77, 74,
  79, 77, 74, 71, 67, null, null, null,
];
const CHORDS = [
  [60, 64, 67], [57, 60, 64], [53, 57, 60], [55, 59, 62],
  [60, 64, 67], [57, 60, 64], [50, 53, 57], [55, 59, 62],
];
const BASS_ROOTS = [48, 45, 41, 43, 48, 45, 38, 43];
const TEMPO = 116;
const SIXTEENTH = 60 / TEMPO / 4;
const STEPS = MELODY.length * 2; // sixteenth-note steps in the loop

let schedulerTimer: number | null = null;
let nextStepTime = 0;
let step = 0;

function scheduleStep(s: number, t: number) {
  const out = musicGain!;
  const bar = Math.floor(s / 16);
  const inBar = s % 16;

  if (s % 2 === 0) {
    const note = MELODY[s / 2];
    if (note !== null) tone(out, midiToHz(note), t, SIXTEENTH * 1.7, 'pulse', 0.5);
  }
  // arpeggio, quiet, one octave up
  const chord = CHORDS[bar];
  tone(out, midiToHz(chord[inBar % 3] + 12), t, SIXTEENTH * 0.8, 'square', 0.08);
  // bass: root and fifth on quarter notes
  if (inBar % 4 === 0) {
    const root = BASS_ROOTS[bar];
    tone(out, midiToHz(inBar % 8 === 0 ? root : root + 7), t, SIXTEENTH * 3.2, 'triangle', 0.7);
  }
  // drums
  if (inBar === 0 || inBar === 8) tone(out, 150, t, 0.12, 'sine', 0.9, 45);
  if (inBar === 4 || inBar === 12) noise(out, t, 0.09, 0.35, 1500, 'bandpass');
  if (inBar % 4 === 2) noise(out, t, 0.03, 0.18, 7000);
}

function runScheduler() {
  const c = ctx;
  if (!c) return;
  while (nextStepTime < c.currentTime + 0.15) {
    scheduleStep(step, nextStepTime);
    nextStepTime += SIXTEENTH;
    step = (step + 1) % STEPS;
  }
}

function startMusic() {
  const c = audio();
  if (!c || schedulerTimer !== null) return;
  musicGain!.gain.cancelScheduledValues(c.currentTime);
  musicGain!.gain.setValueAtTime(musicGain!.gain.value, c.currentTime);
  musicGain!.gain.linearRampToValueAtTime(MUSIC_VOLUME, c.currentTime + 1);
  step = 0;
  nextStepTime = c.currentTime + 0.1;
  schedulerTimer = window.setInterval(runScheduler, 25);
}

function stopMusic() {
  if (schedulerTimer !== null) {
    window.clearInterval(schedulerTimer);
    schedulerTimer = null;
  }
  if (ctx && musicGain) {
    musicGain.gain.cancelScheduledValues(ctx.currentTime);
    musicGain.gain.setValueAtTime(musicGain.gain.value, ctx.currentTime);
    musicGain.gain.linearRampToValueAtTime(0, ctx.currentTime + 0.3);
  }
}

export function setMusicEnabled(on: boolean) {
  prefs = { ...prefs, music: on };
  savePrefs();
  if (on) startMusic();
  else stopMusic();
}

export function setSfxEnabled(on: boolean) {
  prefs = { ...prefs, sfx: on };
  savePrefs();
  if (on) sfx('click');
}

/** Music can only start after a user gesture: start it on the first click/key press if it is switched on. */
export function installAudioUnlock() {
  const unlock = () => {
    if (prefs.music) startMusic();
    else audio();
    window.removeEventListener('pointerdown', unlock);
    window.removeEventListener('keydown', unlock);
  };
  window.addEventListener('pointerdown', unlock);
  window.addEventListener('keydown', unlock);
}

// ═════════════════════════ sound effects ═════════════════════════

export function sfx(name: Sfx) {
  if (!prefs.sfx) return;
  const c = audio();
  if (!c || !sfxGain) return;
  const t = c.currentTime + 0.01;
  const out = sfxGain;
  switch (name) {
    case 'click':
      tone(out, 880, t, 0.04, 'square', 0.25);
      break;
    case 'dice':
      for (let i = 0; i < 7; i++) noise(out, t + i * 0.055 + Math.random() * 0.02, 0.035, 0.5, 2500 + Math.random() * 2500);
      tone(out, 220, t + 0.42, 0.06, 'square', 0.3);
      break;
    case 'coin':
      tone(out, midiToHz(83), t, 0.08, 'pulse', 0.5);
      tone(out, midiToHz(88), t + 0.07, 0.25, 'pulse', 0.5);
      break;
    case 'bid':
      tone(out, midiToHz(79), t, 0.06, 'square', 0.35);
      tone(out, midiToHz(84), t + 0.06, 0.1, 'square', 0.35);
      break;
    case 'card':
      tone(out, 300, t, 0.22, 'triangle', 0.6, 950);
      noise(out, t, 0.12, 0.15, 4000);
      break;
    case 'jail':
      [60, 56, 53].forEach((m, i) => tone(out, midiToHz(m), t + i * 0.14, 0.16, 'square', 0.4));
      tone(out, midiToHz(41), t + 0.42, 0.35, 'triangle', 0.6);
      break;
    case 'turn':
      tone(out, midiToHz(76), t, 0.14, 'triangle', 0.7);
      tone(out, midiToHz(81), t + 0.12, 0.3, 'triangle', 0.7);
      break;
    case 'win':
      [72, 76, 79, 84].forEach((m, i) => tone(out, midiToHz(m), t + i * 0.12, 0.14, 'pulse', 0.5));
      tone(out, midiToHz(88), t + 0.5, 0.6, 'pulse', 0.5);
      tone(out, midiToHz(76), t + 0.5, 0.6, 'triangle', 0.5);
      break;
    case 'error':
      tone(out, 140, t, 0.16, 'sawtooth', 0.25, 110);
      break;
    case 'trap':
      tone(out, 700, t, 0.3, 'square', 0.35, 120);
      noise(out, t + 0.05, 0.2, 0.3, 800, 'lowpass');
      break;
    case 'notify':
      tone(out, midiToHz(84), t, 0.18, 'sine', 0.5);
      break;
  }
}
