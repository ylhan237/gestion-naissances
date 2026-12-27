export type Role = 'PARENT' | 'AGENT' | 'OFFICIER' | 'ADMIN';
export type Statut = 'BROUILLON' | 'SOUMISE' | 'EN_VERIFICATION' | 'A_CORRIGER' | 'TRANSMISE' | 'VALIDEE' | 'REJETEE';
export type Canal = 'EN_LIGNE' | 'GUICHET';
export type Action = 'SOUMETTRE' | 'PRENDRE_EN_CHARGE' | 'DEMANDER_CORRECTION' | 'TRANSMETTRE' | 'VALIDER' | 'REJETER';
export type TypePiece = 'CERTIFICAT_NAISSANCE' | 'PIECE_IDENTITE_PERE' | 'PIECE_IDENTITE_MERE' | 'AUTRE';

export interface Compte {
  id: number;
  nom: string;
  prenoms: string;
  email: string;
  role: Role;
  actif: boolean;
  motDePasseProvisoire: boolean;
}

export interface Identite {
  nom: string | null;
  prenoms: string | null;
  dateNaissance: string | null;
  lieuNaissance: string | null;
  nationalite: string | null;
  profession: string | null;
  domicile: string | null;
  numeroPieceIdentite: string | null;
}

export interface Contenu {
  declarant: { nom: string | null; prenoms: string | null; qualite: 'PERE' | 'MERE' | 'AUTRE' | null; telephone: string | null } | null;
  enfant: {
    nom: string | null;
    prenoms: string | null;
    sexe: 'F' | 'M' | null;
    dateNaissance: string | null;
    heureNaissance: string | null;
    lieuNaissance: string | null;
    etablissementSante: string | null;
  } | null;
  pereDeclare: boolean | null;
  mere: Identite | null;
  pere: Identite | null;
}

export interface Piece {
  id: number;
  type: TypePiece;
  nomFichier: string;
  typeMime: string;
  taille: number;
}

export interface Declaration {
  id: number;
  reference: string;
  statut: Statut;
  canal: Canal;
  version: number;
  soumiseLe: string | null;
  contenu: Contenu;
  pieces: Piece[];
  historique: { ancien: Statut | null; nouveau: Statut; commentaire: string | null; date: string; auteur: string | null }[];
  modifiable: boolean;
  actions: Action[];
  acte: { id: number; numero: string; etabliLe: string } | null;
}

export interface Resume {
  id: number;
  reference: string;
  statut: Statut;
  canal: Canal;
  modifieeLe: string;
  soumiseLe: string | null;
  enfantNom: string | null;
  enfantPrenoms: string | null;
}

export interface PageDeclarations {
  declarations: Resume[];
  page: number;
  pages: number;
  total: number;
}

export interface PageActes {
  actes: { id: number; numero: string; etabliLe: string; enfantNom: string | null; enfantPrenoms: string | null; enfantDateNaissance: string | null }[];
  page: number;
  total: number;
}

export interface PageComptes {
  comptes: Compte[];
  page: number;
  pages: number;
  total: number;
}

export interface Verification {
  authentique: boolean;
  numero: string | null;
  etabliLe: string | null;
}

/** L'API renvoie un code, le site le traduit. « champs » indique les réponses à corriger. */
export class ErreurApi extends Error {
  constructor(
    readonly statut: number,
    readonly code: string,
    readonly champs: Record<string, string> = {},
  ) {
    super(code);
  }
}

const jetonCsrf = () => /(?:^|; )XSRF-TOKEN=([^;]*)/.exec(document.cookie)?.[1] ?? '';

export async function appeler<T>(methode: string, chemin: string, corps?: unknown): Promise<T> {
  // Le jeton est posé par n'importe quelle réponse de l'API
  if (methode !== 'GET' && !jetonCsrf()) await fetch('/api/auth/moi').catch(() => undefined);

  const entetes: Record<string, string> = methode === 'GET' ? {} : { 'X-XSRF-TOKEN': decodeURIComponent(jetonCsrf()) };
  let body: BodyInit | undefined;
  if (corps instanceof FormData || corps instanceof URLSearchParams) body = corps;
  else if (corps !== undefined) {
    entetes['Content-Type'] = 'application/json';
    body = JSON.stringify(corps);
  }

  let reponse: Response;
  try {
    reponse = await fetch(`/api${chemin}`, { method: methode, headers: entetes, body });
  } catch {
    throw new ErreurApi(0, 'HORS_LIGNE');
  }
  if (!reponse.ok) {
    const detail = await reponse.json().catch(() => ({}));
    const secours = { 401: 'NON_CONNECTE', 403: 'ACTION_INTERDITE', 413: 'FICHIER_TROP_LOURD' }[reponse.status];
    throw new ErreurApi(reponse.status, detail.code ?? secours ?? 'INCONNUE', detail.champs);
  }
  return (reponse.headers.get('Content-Type')?.includes('json') ? reponse.json() : undefined) as Promise<T>;
}

/** Une pièce jointe, à afficher dans la page. Le type vient du contrôle de l'API, pas du nom du fichier. */
export async function lireFichier(chemin: string, type: string): Promise<Blob> {
  const reponse = await fetch(`/api${chemin}`).catch(() => {
    throw new ErreurApi(0, 'HORS_LIGNE');
  });
  if (!reponse.ok) throw new ErreurApi(reponse.status, reponse.status === 401 ? 'NON_CONNECTE' : 'INCONNUE');
  return new Blob([await reponse.arrayBuffer()], { type });
}
