import type { Contenu, Identite, Piece, TypePiece } from './api';
import { aujourdhui, DELAI_JOURS, joursEntre } from './dates';

/** Le formulaire est à plat : un champ, une chaîne. L'API reçoit la version structurée. */
export const VIDE = {
  prenoms: '', nom: '', sexe: '', date: '', heure: '', etab: '', lieu: '',
  mpre: '', mnom: '', mdate: '', mlieu: '', mprof: '', mnat: 'Camerounaise', mdom: '', mdoc: '',
  pere: '',
  ppre: '', pnom: '', pdate: '', plieu: '', pprof: '', pnat: 'Camerounaise', pdom: '', pdoc: '',
  qual: '', dnom: '', dpre: '', tel: '',
};
export type Formulaire = typeof VIDE;
export type Champ = keyof Formulaire;
export type CleErreur =
  | 'obligatoire' | 'choisir' | 'futur' | 'verifierDate' | 'telephone' | 'photos' | 'photoPere' | 'caractere' | 'verifier' | 'delai';
export type Erreurs = Partial<Record<Champ | 'docs', CleErreur>>;

export const ETAPES = ['enfant', 'sexe', 'quand', 'ou', 'mere', 'mere2', 'pere', 'pere1', 'pere2', 'decl', 'docs', 'fin'] as const;
export type Etape = (typeof ETAPES)[number];

/** Champs de chaque étape. Les prénoms des adultes sont facultatifs : certaines personnes n'en ont pas. */
const CHAMPS: Record<Etape, Champ[]> = {
  enfant: ['prenoms', 'nom'], sexe: ['sexe'], quand: ['date', 'heure'], ou: ['etab', 'lieu'],
  mere: ['mpre', 'mnom', 'mdate', 'mlieu'], mere2: ['mprof', 'mnat', 'mdom', 'mdoc'],
  pere: ['pere'], pere1: ['ppre', 'pnom', 'pdate', 'plieu'], pere2: ['pprof', 'pnat', 'pdom', 'pdoc'],
  decl: ['qual', 'dpre', 'dnom', 'tel'], docs: [], fin: [],
};
const FACULTATIFS: Champ[] = ['etab', 'mpre', 'ppre', 'dpre'];
const CHOIX: Champ[] = ['sexe', 'pere', 'qual'];

export interface Contexte {
  pieces: Pick<Piece, 'type'>[];
  /** Jour du premier envoi. Une correction ne fait pas repartir le délai. */
  premierEnvoi?: string;
}

export const etapes = (f: Formulaire): Etape[] => ETAPES.filter((e) => f.pere === 'oui' || (e !== 'pere1' && e !== 'pere2'));

export const etapeDe = (champ: Champ | 'docs'): Etape =>
  champ === 'docs' ? 'docs' : ETAPES.find((e) => CHAMPS[e].includes(champ))!;

export const horsDelai = (f: Formulaire, premierEnvoi = aujourdhui()) => !!f.date && joursEntre(f.date, premierEnvoi) > DELAI_JOURS;

export const piecesDemandees = (f: Formulaire): TypePiece[] => [
  'CERTIFICAT_NAISSANCE', 'PIECE_IDENTITE_MERE', ...(f.pere === 'oui' ? (['PIECE_IDENTITE_PERE'] as const) : []),
];

const telephone = (t: string) => t.replace(/[\s.-]/g, '');

export function fautes(etape: Etape, f: Formulaire, c: Contexte): Erreurs {
  const e: Erreurs = {};
  for (const k of CHAMPS[etape]) {
    if (f[k].trim() || FACULTATIFS.includes(k) || (k === 'dnom' && f.qual !== 'AUTRE')) continue;
    e[k] = CHOIX.includes(k) ? 'choisir' : 'obligatoire';
  }
  if (etape === 'quand' && f.date) {
    if (f.date > aujourdhui()) e.date = 'futur';
    else if (horsDelai(f, c.premierEnvoi)) e.date = 'delai';
  }
  for (const k of ['mdate', 'pdate'] as const) {
    if (CHAMPS[etape].includes(k) && f[k] && f.date && joursEntre(f[k], f.date) < 10 * 365) e[k] = 'verifierDate';
  }
  if (etape === 'decl') {
    if (f.qual === 'PERE' && f.pere !== 'oui') e.qual = 'choisir';
    if (f.tel && !/^(\+?237)?\d{9}$/.test(telephone(f.tel))) e.tel = 'telephone';
  }
  if (etape === 'docs') {
    const a = (t: TypePiece) => c.pieces.some((p) => p.type === t);
    if (!piecesDemandees(f).every(a)) e.docs = 'photos';
    else if (f.pere !== 'oui' && a('PIECE_IDENTITE_PERE')) e.docs = 'photoPere';
  }
  return e;
}

export const premiereEtapeIncomplete = (f: Formulaire, c: Contexte): Etape =>
  etapes(f).find((e) => Object.keys(fautes(e, f, c)).length) ?? 'fin';

const ouNul = (s: string) => s.trim() || null;

function identite(f: Formulaire, qui: 'm' | 'p'): Identite {
  return {
    nom: ouNul(f[`${qui}nom`]), prenoms: ouNul(f[`${qui}pre`]), dateNaissance: ouNul(f[`${qui}date`]),
    lieuNaissance: ouNul(f[`${qui}lieu`]), nationalite: ouNul(f[`${qui}nat`]), profession: ouNul(f[`${qui}prof`]),
    domicile: ouNul(f[`${qui}dom`]), numeroPieceIdentite: ouNul(f[`${qui}doc`]),
  };
}

export function versContenu(f: Formulaire): Contenu {
  const pere = f.pere === 'oui';
  const qualite = f.qual === 'PERE' && !pere ? null : (ouNul(f.qual) as 'PERE' | 'MERE' | 'AUTRE' | null);
  // Si le déclarant est un parent, son nom vient de la partie déjà remplie
  const qui = { MERE: [f.mnom, f.mpre], PERE: [f.pnom, f.ppre], AUTRE: [f.dnom, f.dpre] }[qualite ?? 'AUTRE'] as [string, string];
  return {
    declarant: { nom: ouNul(qui[0]), prenoms: ouNul(qui[1]), qualite, telephone: ouNul(telephone(f.tel)) },
    enfant: {
      nom: ouNul(f.nom), prenoms: ouNul(f.prenoms), sexe: ouNul(f.sexe) as 'F' | 'M' | null, dateNaissance: ouNul(f.date),
      heureNaissance: ouNul(f.heure), lieuNaissance: ouNul(f.lieu), etablissementSante: ouNul(f.etab),
    },
    pereDeclare: f.pere ? pere : null,
    mere: identite(f, 'm'),
    pere: pere ? identite(f, 'p') : null,
  };
}

export function depuisContenu(c: Contenu): Formulaire {
  const parent = (q: 'm' | 'p', i: Identite | null) =>
    i && {
      [`${q}nom`]: i.nom ?? '', [`${q}pre`]: i.prenoms ?? '', [`${q}date`]: i.dateNaissance ?? '', [`${q}lieu`]: i.lieuNaissance ?? '',
      [`${q}nat`]: i.nationalite ?? '', [`${q}prof`]: i.profession ?? '', [`${q}dom`]: i.domicile ?? '', [`${q}doc`]: i.numeroPieceIdentite ?? '',
    };
  const autre = c.declarant?.qualite === 'AUTRE';
  return {
    ...VIDE,
    prenoms: c.enfant?.prenoms ?? '', nom: c.enfant?.nom ?? '', sexe: c.enfant?.sexe ?? '', date: c.enfant?.dateNaissance ?? '',
    heure: c.enfant?.heureNaissance?.slice(0, 5) ?? '', lieu: c.enfant?.lieuNaissance ?? '', etab: c.enfant?.etablissementSante ?? '',
    ...parent('m', c.mere), ...parent('p', c.pere),
    pere: c.pereDeclare === null ? '' : c.pereDeclare ? 'oui' : 'non',
    qual: c.declarant?.qualite ?? '', tel: c.declarant?.telephone ?? '',
    dnom: (autre && c.declarant?.nom) || '', dpre: (autre && c.declarant?.prenoms) || '',
  };
}

/** Traduit « mere.dateNaissance », renvoyé par l'API, vers le champ « mdate » du formulaire. */
export function erreursServeur(champs: Record<string, string>): Erreurs {
  const suffixes: Record<string, string> = {
    nom: 'nom', prenoms: 'pre', dateNaissance: 'date', lieuNaissance: 'lieu', nationalite: 'nat', profession: 'prof', domicile: 'dom', numeroPieceIdentite: 'doc',
  };
  const enfant: Record<string, Champ> = {
    nom: 'nom', prenoms: 'prenoms', sexe: 'sexe', dateNaissance: 'date', heureNaissance: 'heure', lieuNaissance: 'lieu', etablissementSante: 'etab',
  };
  const declarant: Record<string, Champ> = { nom: 'dnom', prenoms: 'dpre', qualite: 'qual', telephone: 'tel' };
  const e: Erreurs = {};
  for (const [chemin, message] of Object.entries(champs)) {
    const morceaux = chemin.replace(/^contenu\./, '').split('.');
    const [groupe, nom = ''] = morceaux;
    const cle = message === 'Obligatoire' ? 'obligatoire' : message.includes('imprimer') ? 'caractere' : 'verifier';
    if (groupe === 'pieces') e.docs = nom === 'PIECE_IDENTITE_PERE' && message !== 'Obligatoire' ? 'photoPere' : 'photos';
    else if (groupe === 'pereDeclare') e.pere = 'choisir';
    else if (groupe === 'enfant' && enfant[nom]) e[enfant[nom]] = cle;
    else if (groupe === 'declarant' && declarant[nom]) e[declarant[nom]] = cle;
    else if ((groupe === 'mere' || groupe === 'pere') && suffixes[nom]) e[(groupe[0] + suffixes[nom]) as Champ] = cle;
  }
  return e;
}
