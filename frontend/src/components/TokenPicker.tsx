import { TOKEN_IMAGES, TOKEN_NAMES } from '../boardMeta';

interface Props {
  value: number;
  onChange: (index: number) => void;
  taken?: number[];
}

export default function TokenPicker({ value, onChange, taken = [] }: Props) {
  return (
    <div className="token-picker" role="radiogroup" aria-label="Token">
      {TOKEN_IMAGES.map((src, i) => {
        const isTaken = taken.includes(i);
        return (
          <button
            key={src}
            type="button"
            role="radio"
            aria-checked={value === i}
            aria-label={TOKEN_NAMES[i] + (isTaken ? ' (taken)' : '')}
            title={TOKEN_NAMES[i] + (isTaken ? ' (taken)' : '')}
            className={`token-option${value === i ? ' selected' : ''}`}
            disabled={isTaken}
            onClick={() => onChange(i)}
          >
            <img src={src} alt="" />
          </button>
        );
      })}
    </div>
  );
}
