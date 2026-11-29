import { useEffect, useState } from 'react';
import { getSoundPrefs, onSoundPrefsChange, setMusicEnabled, setSfxEnabled } from '../audio';

/** Music and sound-effect switches (shown in the header). */
export default function SoundControls() {
  const [prefs, setPrefs] = useState(getSoundPrefs());
  useEffect(() => onSoundPrefsChange(setPrefs), []);

  return (
    <div className="sound-controls" role="group" aria-label="Sound">
      <button
        type="button"
        className={`sound-btn${prefs.music ? ' on' : ''}`}
        aria-pressed={prefs.music}
        title={prefs.music ? 'Music on' : 'Music off'}
        onClick={() => setMusicEnabled(!prefs.music)}
      >
        <span aria-hidden>🎵</span>
        <span className="sound-label">{prefs.music ? 'Music' : 'Music off'}</span>
      </button>
      <button
        type="button"
        className={`sound-btn${prefs.sfx ? ' on' : ''}`}
        aria-pressed={prefs.sfx}
        title={prefs.sfx ? 'Sound effects on' : 'Sound effects off'}
        onClick={() => setSfxEnabled(!prefs.sfx)}
      >
        <span aria-hidden>{prefs.sfx ? '🔊' : '🔇'}</span>
        <span className="sound-label">SFX</span>
      </button>
    </div>
  );
}
