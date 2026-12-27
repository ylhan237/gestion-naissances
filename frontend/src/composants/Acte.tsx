import { memo } from 'react';
import { dateActe } from '../dates';
import type { Formulaire } from '../formulaire';
import { Cachet, Drapeau, FauxQr, Signature } from './Dessins';

export type Zone = 'enfant' | 'pere' | 'mere' | 'fin';

interface Props {
  f: Formulaire;
  numero?: string;
  dresse?: string;
  /** Exemple de l'accueil : signatures, cachet et QR code d'illustration. */
  exemple?: boolean;
  zone?: Zone;
  className?: string;
}

const joindre = (...t: string[]) => t.map((s) => s.trim()).filter(Boolean).join(' ');

/** Une réponse modifiée relance le bref éclat jaune, sans toucher aux autres lignes. */
const Ligne = memo(function Ligne({ fr, en, valeur, n }: { fr: string; en: string; valeur: string; n: number }) {
  return (
    <div className="r">
      <span>{fr} <i>/ {en}</i></span>
      <b key={valeur} className={valeur ? 'flash' : undefined} style={{ '--n': n } as React.CSSProperties}>{valeur}</b>
    </div>
  );
});

/** Aperçu de l'acte : mêmes rubriques et même ordre que le PDF produit par l'API. */
export function Acte({ f, numero, dresse, exemple, zone, className = '' }: Props) {
  const pere = f.pere === 'oui';
  const complet = (nom: string, prenoms: string) => joindre(nom.toUpperCase(), prenoms);
  const naissance = dateActe(f.date);
  const declarant =
    { PERE: pere ? `${complet(f.pnom, f.ppre)}, père` : '', MERE: `${complet(f.mnom, f.mpre)}, mère`, AUTRE: f.dnom ? `${complet(f.dnom, f.dpre)}, déclarant` : '' }[f.qual] ?? '';

  const groupe = (nom: Zone, lignes: [string, string, string][], debut: number) => (
    <div className={`g${zone === nom ? ' on' : ''}`} data-zone={nom}>
      {lignes.map(([fr, en, valeur], i) => <Ligne key={en} fr={fr} en={en} valeur={valeur} n={debut + i} />)}
    </div>
  );
  const parent = (q: 'm' | 'p', actif: boolean): [string, string, string][] => {
    const v = (s: string) => (actif ? s : '');
    return [
      [q === 'm' ? 'Et de' : 'De', q === 'm' ? 'And of' : 'Of', v(complet(f[`${q}nom`], f[`${q}pre`]))],
      [q === 'm' ? 'Née à' : 'Né à', 'Born at', v(f[`${q}lieu`])],
      ['Le', 'On the', v(dateActe(f[`${q}date`]))],
      [q === 'm' ? 'Domiciliée à' : 'Domicilié à', 'Resident at', v(f[`${q}dom`])],
      ['Profession', 'Occupation', v(f[`${q}prof`])],
      ['Nationalité', 'Nationality', v(f[`${q}nat`])],
      ['Document de référence', 'Reference document', v(f[`${q}doc`])],
    ];
  };

  return (
    <div className={`acte ${className}`} lang="fr">
      <div className="a">
        <header>
          <p>RÉPUBLIQUE DU CAMEROUN<span>Paix, Travail, Patrie</span><span>Région : exemple</span><span>Département : exemple</span><span>Arrondissement : Ndoumba</span></p>
          <Drapeau />
          <p lang="en">REPUBLIC OF CAMEROON<span>Peace, Work, Fatherland</span><span>Region: exemple</span><span>Division: exemple</span><span>Subdivision: Ndoumba</span></p>
        </header>
        <p className="ctr"><b>CENTRE D’ÉTAT CIVIL</b> / CIVIL STATUS REGISTRATION CENTRE<br /><b>Ndoumba (commune fictive)</b></p>
        <h4>ACTE DE NAISSANCE <span>/ BIRTH CERTIFICATE</span></h4>
        <p className="num">N° {numero ?? '……… / ………'}</p>
        {groupe('enfant', [
          ['Nom de l’enfant', 'Surname of the child', f.nom.toUpperCase()],
          ['Prénoms de l’enfant', 'Given names of the child', f.prenoms],
          [f.sexe === 'F' ? 'Née le' : 'Né le', 'Born on the', naissance + (naissance && f.heure ? `, à ${f.heure.replace(':', ' h ')}` : '')],
          ['À', 'At', [f.etab, f.lieu].filter(Boolean).join(', ')],
          ['De sexe', 'Sex', { F: 'Féminin', M: 'Masculin' }[f.sexe] ?? ''],
        ], 0)}
        {groupe('pere', parent('p', pere), 5)}
        {groupe('mere', parent('m', true), 12)}
        {groupe('fin', [
          ['Dressé le', 'Drawn up on the', dresse ? dateActe(dresse) : ''],
          ['Sur la déclaration de', 'In accordance with the declaration of', declarant],
          ['Par nous, officier d’état civil', 'By us, civil status registrar', exemple ? 'Paul ESSOMBA (nom fictif)' : ''],
          ['Assisté de, secrétaire d’état civil', 'In the presence of, secretary', exemple ? 'Carine ATEBA (nom fictif)' : ''],
        ], 19)}
        <div className="sig">
          <div><Signature n={exemple ? 0 : undefined} /><p>Le secrétaire d’état civil<span>Secretary</span></p></div>
          {exemple ? <FauxQr /> : <span />}
          <div><Signature n={exemple ? 1 : undefined} /><p>L’officier d’état civil<span>Civil status registrar</span></p></div>
        </div>
        {exemple && <Cachet />}
      </div>
    </div>
  );
}
