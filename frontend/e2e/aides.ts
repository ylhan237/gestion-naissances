import { type APIRequestContext, expect, type Page, request } from '@playwright/test';
import { VIDE, versContenu } from '../src/formulaire';

const API = process.env.API_URL ?? 'http://localhost:8080';
// Le cluster local a son propre certificat, inconnu du navigateur
export const CERTIFICAT_LOCAL = API.startsWith('https://localhost');
export const MOT_DE_PASSE = 'une phrase de passe fictive';
export const PDF = { name: 'certificat.pdf', mimeType: 'application/pdf', buffer: Buffer.from('%PDF-1.7 fictif') };

const IMAGE = { name: 'cni.png', mimeType: 'image/png', buffer: Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==', 'base64') };

export const nouvelEmail = (qui: string) => `${qui}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}@exemple.test`;

/** Un compte piloté directement par l'API, pour préparer ou compléter un parcours. */
class Client {
  email = '';

  constructor(private readonly http: APIRequestContext) {}

  async appeler(methode: 'get' | 'post', chemin: string, options: object = {}) {
    await this.http.get('/api/auth/moi');
    const jeton = (await this.http.storageState()).cookies.find((c) => c.name === 'XSRF-TOKEN')!.value;
    return this.http[methode](`/api${chemin}`, { headers: { 'X-XSRF-TOKEN': jeton }, ...options });
  }

  async connecter(email: string, motDePasse: string) {
    this.email = email;
    return (await this.appeler('post', '/auth/connexion', { form: { email, motDePasse } })).status() === 204;
  }

  async agir(id: string, ...actions: { action: string; commentaire?: string }[]) {
    for (const a of actions) {
      const { version } = await (await this.appeler('get', `/declarations/${id}`)).json();
      const reponse = await this.appeler('post', `/declarations/${id}/actions`, { data: { ...a, version } });
      expect(reponse.status(), await reponse.text()).toBe(200);
    }
  }
}

const ouvrir = async () => new Client(await request.newContext({ baseURL: API, ignoreHTTPSErrors: CERTIFICAT_LOCAL }));

/**
 * Lancé une seule fois avant tous les tests (playwright.config.ts). Changer un mot de passe ferme les autres
 * sessions du compte : si chaque test s'en chargeait, ils se déconnecteraient entre eux.
 */
export default async function preparerAdmin() {
  const email = process.env.ADMIN_EMAIL!;
  const provisoire = process.env.ADMIN_PASSWORD!;
  const a = await ouvrir();
  if (await a.connecter(email, MOT_DE_PASSE)) return;
  expect(await a.connecter(email, provisoire), 'ADMIN_EMAIL et ADMIN_PASSWORD doivent être ceux de l’API').toBe(true);
  const reponse = await a.appeler('post', '/auth/mot-de-passe', { data: { actuel: provisoire, nouveau: MOT_DE_PASSE } });
  expect(reponse.ok(), await reponse.text()).toBe(true);
}

async function admin() {
  const a = await ouvrir();
  expect(await a.connecter(process.env.ADMIN_EMAIL!, MOT_DE_PASSE)).toBe(true);
  return a;
}

export async function membre(role: 'AGENT' | 'OFFICIER') {
  const email = nouvelEmail(role.toLowerCase());
  const creation = await (await admin()).appeler('post', '/admin/utilisateurs', { data: { nom: 'Fictif', prenoms: role, email, role } });
  const { motDePasseProvisoire } = await creation.json();
  const m = await ouvrir();
  await m.connecter(email, motDePasseProvisoire);
  await m.appeler('post', '/auth/mot-de-passe', { data: { actuel: motDePasseProvisoire, nouveau: MOT_DE_PASSE } });
  const n = await ouvrir();
  expect(await n.connecter(email, MOT_DE_PASSE)).toBe(true);
  return n;
}

export async function inscrire(page: Page) {
  const email = nouvelEmail('parent');
  await page.goto('/declarer');
  await page.getByRole('link', { name: 'Créer un compte' }).click();
  await page.getByLabel('Prénoms').fill('Clarisse');
  await page.getByLabel('Nom', { exact: true }).fill('Mbarga');
  await page.getByLabel('Adresse e-mail').fill(email);
  await page.getByLabel('Mot de passe').fill(MOT_DE_PASSE);
  await page.getByRole('button', { name: 'Créer mon compte' }).click();
  await expect(page.getByRole('heading', { name: 'Comment s’appelle votre enfant ?' })).toBeVisible();
  return email;
}

export const continuer = (page: Page) => page.getByRole('button', { name: 'Continuer' }).click();
export const naissance = (jours: number) => new Date(Date.now() - jours * 86_400_000).toISOString().slice(0, 10);

/** Une photo de 3000 x 2000 pixels, comme celle d'un téléphone. */
export async function photo(page: Page) {
  const donnees = await page.evaluate(() => {
    const toile = document.createElement('canvas');
    toile.width = 3000;
    toile.height = 2000;
    toile.getContext('2d')!.fillRect(100, 100, 500, 500);
    return toile.toDataURL('image/png').split(',')[1]!;
  });
  return { name: 'photo.png', mimeType: 'image/png', buffer: Buffer.from(donnees, 'base64') };
}

export async function remplirJusquAuPere(page: Page) {
  await page.getByLabel('Prénoms').fill('Awa Grâce');
  await page.getByLabel('Nom', { exact: true }).fill('Mbarga');
  await continuer(page);
  await page.getByRole('radio', { name: 'Une fille' }).check();
  await continuer(page);
  await page.getByLabel('Date').fill(naissance(5));
  await page.getByLabel('Heure').fill('06:30');
  await continuer(page);
  await page.getByLabel('Hôpital ou centre de santé').fill('Centre de santé fictif');
  await page.getByLabel('Ville ou village').fill('Ndoumba');
  await continuer(page);
  await page.getByLabel('Prénoms').fill('Clarisse');
  await page.getByLabel('Nom', { exact: true }).fill('Mbarga');
  await page.getByLabel('Date de naissance').fill('1998-04-12');
  await page.getByLabel('Lieu de naissance').fill('Ndoumba');
  await continuer(page);
  await page.getByLabel('Profession').fill('Infirmière');
  await page.getByLabel('Domicile').fill('Quartier fictif, Ndoumba');
  await page.getByLabel('Numéro de la pièce').fill('FICTIF-001');
  await continuer(page);
  await expect(page.getByRole('heading', { name: 'Inscrire le père sur l’acte ?' })).toBeVisible();
}

export async function terminerSansPere(page: Page) {
  await page.getByRole('radio', { name: 'Non, continuer sans' }).check();
  await continuer(page);
  await page.getByRole('radio', { name: 'La mère' }).check();
  await page.getByLabel('Téléphone').fill('6 00 00 00 00');
  await continuer(page);
  await page.locator('#CERTIFICAT_NAISSANCE').setInputFiles(PDF);
  await expect(page.getByRole('link', { name: 'certificat.pdf' })).toBeVisible();
  await page.locator('#PIECE_IDENTITE_MERE').setInputFiles(await photo(page));
  await expect(page.getByRole('link', { name: 'photo.jpg' })).toBeVisible();
  await continuer(page);
  await page.getByRole('button', { name: 'Envoyer la déclaration' }).click();
  await page.waitForURL(/(declarations|dossiers)\/\d+$/);
  return /(?:declarations|dossiers)\/(\d+)/.exec(page.url())![1]!;
}

/** Une déclaration complète, envoyée par un nouveau parent. */
export async function declarer(prenoms: string) {
  const parent = await ouvrir();
  const email = nouvelEmail('parent');
  await parent.appeler('post', '/auth/inscription', { data: { nom: 'Fictif', prenoms: 'Parent', email, motDePasse: MOT_DE_PASSE, langue: 'FR' } });
  expect(await parent.connecter(email, MOT_DE_PASSE)).toBe(true);
  const contenu = versContenu({
    ...VIDE, prenoms, nom: 'Atangana', sexe: 'F', date: naissance(12), heure: '06:30', etab: 'Hôpital de district', lieu: 'Ndoumba', pere: 'non', qual: 'MERE', tel: '600000000',
    mpre: 'Jeanne', mnom: 'Atangana', mdate: '1997-04-18', mlieu: 'Ebolowa', mprof: 'Institutrice', mdom: 'Ndoumba', mdoc: 'FICTIF-002',
  });
  const { id } = await (await parent.appeler('post', '/declarations', { data: contenu })).json();
  await parent.appeler('post', `/declarations/${id}/pieces?type=CERTIFICAT_NAISSANCE`, { multipart: { fichier: PDF } });
  await parent.appeler('post', `/declarations/${id}/pieces?type=PIECE_IDENTITE_MERE`, { multipart: { fichier: IMAGE } });
  await parent.agir(String(id), { action: 'SOUMETTRE' });
  return String(id);
}

export async function seConnecter(page: Page, email: string, motDePasse = MOT_DE_PASSE) {
  await page.goto('/connexion');
  await page.getByLabel('Adresse e-mail').fill(email);
  await page.getByLabel('Mot de passe').fill(motDePasse);
  await page.getByRole('button', { name: 'Se connecter' }).click();
}
