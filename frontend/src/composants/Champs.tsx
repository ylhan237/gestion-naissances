import type { InputHTMLAttributes } from 'react';

interface Champ extends Omit<InputHTMLAttributes<HTMLInputElement>, 'onChange'> {
  id: string;
  libelle: string;
  aide?: string;
  erreur?: string;
  onChange: (valeur: string) => void;
}

export function Texte({ id, libelle, aide, erreur, onChange, ...reste }: Champ) {
  return (
    <div className="f">
      <label htmlFor={id}>{libelle}</label>
      <input id={id} type="text" autoComplete="off" maxLength={100} {...reste} onChange={(e) => onChange(e.target.value)}
        aria-invalid={erreur ? true : undefined} aria-describedby={[aide && `${id}-a`, erreur && `${id}-e`].filter(Boolean).join(' ') || undefined} />
      {aide && <small id={`${id}-a`}>{aide}</small>}
      {erreur && <span className="err" id={`${id}-e`} role="alert">{erreur}</span>}
    </div>
  );
}

interface Choix {
  id: string;
  legende: string;
  valeur: string;
  options: [string, string, string?][];
  erreur?: string;
  onChange: (valeur: string) => void;
}

export function Choix({ id, legende, valeur, options, erreur, onChange }: Choix) {
  return (
    <fieldset className="pick">
      <legend className="sr">{legende}</legend>
      {options.map(([v, texte, detail]) => (
        <label key={v}>
          <input type="radio" name={id} value={v} checked={valeur === v} onChange={() => onChange(v)} aria-describedby={erreur ? `${id}-e` : undefined} />
          <span>{texte}{detail && <small>{detail}</small>}</span>
        </label>
      ))}
      {erreur && <span className="err" id={`${id}-e`} role="alert">{erreur}</span>}
    </fieldset>
  );
}
