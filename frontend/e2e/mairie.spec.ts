import { expect, type Page, test } from '@playwright/test';
import { declarer, inscrire, membre, MOT_DE_PASSE, nouvelEmail, remplirJusquAuPere, seConnecter, terminerSansPere } from './aides';

// Un prénom différent à chaque fois : la file d'attente est partagée par tous les tests
const prenomUnique = () => `Awa${Math.random().toString(36).replace(/[^a-z]/g, '').slice(0, 8)}`;
const bouton = (page: Page, name: string) => page.getByRole('button', { name, exact: true });

async function ouvrirDossier(page: Page, prenom: string) {
  await page.getByRole('searchbox').fill(prenom);
  await page.getByRole('link', { name: new RegExp(prenom) }).click();
  await expect(page.getByRole('heading', { name: new RegExp(prenom), level: 2 })).toBeVisible();
}

test.beforeEach(({ page }) => {
  page.on('pageerror', (e) => { throw e; });
  page.on('console', (m) => { if (m.type() === 'error' && !/401|409/.test(m.text())) throw new Error(m.text()); });
});

test('l’agent compare et transmet, l’officier établit l’acte, le registre le retrouve', async ({ page }) => {
  test.setTimeout(60_000);
  const prenom = prenomUnique();
  const [, agent, officier] = await Promise.all([declarer(prenom), membre('AGENT'), membre('OFFICIER')]);

  await seConnecter(page, agent.email);
  await ouvrirDossier(page, prenom);
  await bouton(page, 'Commencer la vérification').click();
  await bouton(page, 'Pièce d’identité de la mère').click();
  await expect(page.getByRole('img', { name: 'Pièce d’identité de la mère' })).toBeVisible();
  await expect(bouton(page, 'Valider et transmettre')).toBeDisabled();
  for (const case_ of await page.getByRole('checkbox').all()) await case_.check();
  await bouton(page, 'Valider et transmettre').click();
  await expect(page.getByText('Dossier transmis à l’officier.')).toBeVisible();
  await bouton(page, 'Se déconnecter').click();
  await expect(page).toHaveURL(/connexion/);

  await seConnecter(page, officier.email);
  await ouvrirDossier(page, prenom);
  await bouton(page, 'Établir l’acte').click();
  await expect(page.getByText('ne pourra plus être modifié')).toBeVisible();
  await bouton(page, 'Établir l’acte').click();
  await expect(page.getByText(/Acte n° \d{4}\/\d{4}/)).toBeVisible();

  await page.getByRole('link', { name: 'Registre' }).click();
  await page.getByRole('searchbox').fill(prenom);
  await expect(page.getByRole('listitem').filter({ hasText: prenom })).toHaveCount(1);
  const telechargement = page.waitForEvent('download');
  await page.getByRole('link', { name: /Télécharger/ }).first().click();
  expect((await telechargement).suggestedFilename()).toMatch(/^acte-\d{4}-\d{4}\.pdf$/);
});

test('une correction et un rejet exigent un motif', async ({ page }) => {
  test.setTimeout(60_000);
  const [aCorriger, aRejeter] = [prenomUnique(), prenomUnique()];
  const [, id, agent, officier] = await Promise.all([declarer(aCorriger), declarer(aRejeter), membre('AGENT'), membre('OFFICIER')]);

  await seConnecter(page, agent.email);
  await ouvrirDossier(page, aCorriger);
  await bouton(page, 'Commencer la vérification').click();
  await bouton(page, 'Demander une correction').click();
  await expect(bouton(page, 'Envoyer la demande')).toBeDisabled();
  await page.getByLabel('Que doit corriger le parent ?').fill('La date ne correspond pas au certificat.');
  await bouton(page, 'Envoyer la demande').click();
  await expect(page.getByText('Demande envoyée au parent.')).toBeVisible();
  await expect(page.getByText('La date ne correspond pas au certificat.')).toBeVisible();
  await bouton(page, 'Se déconnecter').click();
  await expect(page).toHaveURL(/connexion/);

  await agent.agir(id, { action: 'PRENDRE_EN_CHARGE' }, { action: 'TRANSMETTRE' });
  await seConnecter(page, officier.email);
  await ouvrirDossier(page, aRejeter);
  await bouton(page, 'Rejeter').click();
  await page.getByLabel('Pourquoi rejeter cette déclaration ?').fill('Certificat non conforme.');
  await bouton(page, 'Confirmer le rejet').click();
  await expect(page.getByText('Déclaration rejetée, le parent voit le motif.')).toBeVisible();
});

test('deux agents sur le même dossier : le second est prévenu', async ({ page }) => {
  const prenom = prenomUnique();
  const [id, agent, collegue] = await Promise.all([declarer(prenom), membre('AGENT'), membre('AGENT')]);
  await seConnecter(page, agent.email);
  await ouvrirDossier(page, prenom);
  await expect(bouton(page, 'Commencer la vérification')).toBeVisible();
  await collegue.agir(id, { action: 'PRENDRE_EN_CHARGE' });
  await bouton(page, 'Commencer la vérification').click();
  await expect(page.getByText('Un collègue a modifié ce dossier')).toBeVisible();
  await expect(bouton(page, 'Valider et transmettre')).toBeVisible();
});

test('un dossier ouvert juste après la frappe reste ouvert', async ({ page }) => {
  const [prenom, agent] = await Promise.all([prenomUnique(), membre('AGENT')]);
  const id = await declarer(prenom);
  await seConnecter(page, agent.email);
  await expect(page.getByRole('heading', { name: 'Dossiers' })).toBeVisible();
  await page.goto(`/mairie/dossiers?q=${prenom}`);
  const lien = page.getByRole('link', { name: new RegExp(prenom) });
  await expect(lien).toBeVisible();
  // Frappe et clic dans le même instant, avant que la recherche parte
  await page.getByRole('searchbox').fill(`${prenom} Atangana`);
  await lien.click();
  await expect(page).toHaveURL(/q=.*Atangana/);
  await expect(page).toHaveURL(new RegExp(`/mairie/dossiers/${id}\\?`));
});

test('un agent saisit une déclaration au guichet', async ({ page }) => {
  test.setTimeout(60_000);
  await seConnecter(page, (await membre('AGENT')).email);
  await page.getByRole('link', { name: 'Saisir au guichet' }).click();
  await remplirJusquAuPere(page);
  const id = await terminerSansPere(page);
  await expect(page).toHaveURL(new RegExp(`/mairie/dossiers/${id}$`));
  await expect(page.getByText(/^D-.*, guichet$/).last()).toBeVisible();
  await expect(bouton(page, 'Commencer la vérification')).toBeVisible();
});

test('l’administrateur crée un compte, puis le désactive', async ({ page }) => {
  test.setTimeout(60_000);
  await membre('AGENT'); // garantit que l'administrateur a déjà changé son mot de passe
  const email = nouvelEmail('agent');
  await seConnecter(page, process.env.ADMIN_EMAIL!);
  await page.getByRole('button', { name: 'Créer un compte' }).click();
  await page.getByLabel('Prénoms').fill('Carine');
  await page.getByLabel('Nom', { exact: true }).fill('Ateba');
  await page.getByLabel('Adresse e-mail').fill(email);
  await page.getByLabel('Rôle').selectOption('AGENT');
  await page.getByRole('button', { name: 'Créer un compte' }).click();
  const provisoire = (await page.locator('code').textContent())!;
  await bouton(page, 'Se déconnecter').click();
  await expect(page).toHaveURL(/connexion/);

  await seConnecter(page, email, provisoire);
  await page.getByLabel('Mot de passe actuel').fill(provisoire);
  await page.getByLabel('Nouveau mot de passe').fill(MOT_DE_PASSE);
  await page.getByRole('button', { name: 'Changer le mot de passe' }).click();
  await expect(page.getByText('Mot de passe changé')).toBeVisible();
  await seConnecter(page, email);
  await expect(page.getByRole('heading', { name: 'Dossiers' })).toBeVisible();
  await bouton(page, 'Se déconnecter').click();
  await expect(page).toHaveURL(/connexion/);

  await seConnecter(page, process.env.ADMIN_EMAIL!);
  await page.getByRole('searchbox').fill(email);
  await page.getByRole('listitem').filter({ hasText: email }).getByRole('button', { name: 'Modifier' }).click();
  await page.getByLabel('Ce compte peut se connecter').uncheck();
  await bouton(page, 'Enregistrer').click();
  await expect(page.getByRole('listitem').filter({ hasText: email }).getByText('Désactivé')).toBeVisible();
  await bouton(page, 'Se déconnecter').click();
  await seConnecter(page, email);
  await expect(page.getByText('E-mail ou mot de passe incorrect')).toBeVisible();
});

test('chacun reste dans son espace, et rien ne déborde', async ({ page }) => {
  test.setTimeout(60_000);
  const [id, agent, officier] = await Promise.all([declarer(prenomUnique()), membre('AGENT'), membre('OFFICIER')]);
  await inscrire(page);
  await page.goto('/mairie/dossiers');
  await expect(page).toHaveURL(/\/declarations$/);
  await bouton(page, 'Se déconnecter').click();
  await expect(page.getByRole('link', { name: 'Se connecter' })).toBeVisible();

  await seConnecter(page, officier.email);
  await expect(page).toHaveURL(/dossiers/);
  await page.goto('/mairie/guichet');
  await expect(page).toHaveURL(/dossiers/);
  await bouton(page, 'Se déconnecter').click();
  await expect(page).toHaveURL(/connexion/);

  await agent.agir(id, { action: 'PRENDRE_EN_CHARGE' });
  await seConnecter(page, agent.email);
  await expect(page).toHaveURL(/dossiers/);
  for (const chemin of ['/mairie/dossiers', `/mairie/dossiers/${id}`, '/mairie/registre', '/mairie/guichet']) {
    await page.goto(chemin);
    await expect(page.locator('h1:visible, h2:visible').first()).toBeVisible();
    await page.waitForLoadState('networkidle');
    expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth), chemin).toBeLessThanOrEqual(0);
  }
});
