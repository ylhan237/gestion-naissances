import { useTranslation } from 'react-i18next';

const TRAIT = { fill: 'none', stroke: 'currentColor', strokeWidth: 5, strokeLinecap: 'round', strokeLinejoin: 'round' } as const;

/** Motifs originaux inspirés du ndop, l'étoffe des Grassfields. */
const MOTIFS = [
  <><circle cx="50" cy="50" r="34" {...TRAIT} /><circle cx="50" cy="50" r="12" fill="currentColor" /></>,
  <><path d="M50 10 90 50 50 90 10 50Z" {...TRAIT} /><path d="M50 34 66 50 50 66 34 50Z" fill="currentColor" /></>,
  <path d="M8 36 29 16 50 36 71 16 92 36M8 60 29 40 50 60 71 40 92 60M8 84 29 64 50 84 71 64 92 84" {...TRAIT} />,
  <path d="M50 12V88M12 50H88M24 24 76 76M76 24 24 76" {...TRAIT} />,
  <path d="M14 14H86L50 48ZM14 86H86L50 52Z" fill="currentColor" />,
  <><path d="M12 88A76 76 0 0 1 88 12M40 88A48 48 0 0 1 88 40" {...TRAIT} /><circle cx="28" cy="28" r="9" fill="currentColor" /></>,
];

export function Ndop({ colonnes, lignes, className }: { colonnes: number; lignes: number; className?: string }) {
  return (
    <svg className={className} viewBox={`0 0 ${colonnes * 100} ${lignes * 100}`} preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      {Array.from({ length: colonnes * lignes }, (_, i) => {
        const c = i % colonnes;
        const l = Math.floor(i / colonnes);
        return <g key={i} transform={`translate(${c * 100} ${l * 100})`}>{MOTIFS[(Math.min(c, colonnes - 1 - c) * 2 + l * 5) % MOTIFS.length]}</g>;
      })}
    </svg>
  );
}

/** « decoratif » quand le drapeau accompagne un texte qui dit déjà la même chose. */
export function Drapeau({ className, decoratif }: { className?: string; decoratif?: boolean }) {
  const { t } = useTranslation();
  return <img className={className} src="/drapeau.svg" width="60" height="40" alt={decoratif ? '' : t('commun.drapeau')} />;
}

export const Oui = ({ className }: { className?: string }) => (
  <svg className={className} viewBox="0 0 28 28" aria-hidden="true"><circle cx="14" cy="14" r="14" fill="currentColor" /><path d="M8 14.5 12.5 19 20.5 10" fill="none" stroke="#fff" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" /></svg>
);
export const Non = () => (
  <svg viewBox="0 0 28 28" aria-hidden="true"><circle cx="14" cy="14" r="14" fill="currentColor" /><path d="M9 9 19 19M19 9 9 19" stroke="#fff" strokeWidth="3" strokeLinecap="round" /></svg>
);

const TRACES = [
  'M18 56C34 8 52 6 46 40S30 74 40 58 74 24 78 40 68 62 82 52 100 32 104 46 116 56 126 40 142 26 144 44 160 58 202 28M30 68Q110 54 196 62',
  'M22 30C60 2 78 20 52 46S14 70 40 62 96 14 100 30 82 66 98 58 124 26 130 36 126 60 144 48 168 20 166 42 184 56 204 40M70 14 176 8',
];
export const Signature = ({ n }: { n?: 0 | 1 }) => (
  <svg viewBox="0 0 220 80" aria-hidden="true">{n !== undefined && <path className="ink" pathLength="1" d={TRACES[n]} />}</svg>
);

/** Faux QR code, illisible par un téléphone : il illustre seulement l'acte d'exemple. */
const FAUX_QR = (() => {
  let points = '';
  let s = 7;
  const oeil = (x: number, y: number) => `M${x} ${y}h7v7h-7zM${x + 1} ${y + 1}v5h5v-5zM${x + 2} ${y + 2}h3v3h-3z`;
  for (let y = 0; y < 25; y++)
    for (let x = 0; x < 25; x++) {
      s = (s * 137 + 71) % 4099;
      if (!((x < 8 && y < 8) || (x > 16 && y < 8) || (x < 8 && y > 16)) && s % 9 < 4) points += `M${x} ${y}h1v1h-1z`;
    }
  return points + oeil(0, 0) + oeil(18, 0) + oeil(0, 18);
})();
export const FauxQr = () => <svg className="qr" viewBox="0 0 25 25" aria-hidden="true"><path fillRule="evenodd" d={FAUX_QR} /></svg>;

export const Cachet = () => (
  <svg className="seal" viewBox="0 0 100 100" aria-hidden="true">
    <circle cx="50" cy="50" r="47" fill="none" stroke="currentColor" strokeWidth="3" /><circle cx="50" cy="50" r="31" fill="none" stroke="currentColor" strokeWidth="1.5" />
    <path id="arc" d="M11.500 50a38.500 38.500 0 1 1 77 0a38.500 38.500 0 1 1 -77 0" fill="none" />
    <text fontSize="9.5" fontWeight="700" fill="currentColor" letterSpacing="1"><textPath href="#arc">COMMUNE FICTIVE DE NDOUMBA, SPÉCIMEN</textPath></text>
    <g transform="translate(32 32) scale(.36)">{MOTIFS[1]}</g>
  </svg>
);
