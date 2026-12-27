import { expect, test } from '@playwright/test';
import { continuer, inscrire, membre, MOT_DE_PASSE, naissance, remplirJusquAuPere, terminerSansPere } from './aides';

// Toute erreur dans la console fait échouer le test, sauf le 401 normal d'un visiteur non connecté
test.beforeEach(({ page }) => {
  page.on('pageerror', (e) => { throw e; });
  page.on('console', (m) => { if (m.type() === 'error' && !m.text().includes('401')) throw new Error(m.text()); });
});

test('un parent déclare, corrige, puis voit l’acte établi', async ({ page }) => {
  test.setTimeout(90_000);
  const email = await inscrire(page);
  await remplirJusquAuPere(page);

  // Le brouillon survit à une déconnexion
  await page.getByRole('button', { name: 'Se déconnecter' }).click();
  await expect(page.getByRole('link', { name: 'Se connecter' })).toBeVisible();
  await page.goto('/connexion');
  await page.getByLabel('Adresse e-mail').fill(email);
  await page.getByLabel('Mot de passe').fill(MOT_DE_PASSE);
  await page.getByRole('button', { name: 'Se connecter' }).click();
  await page.getByRole('link', { name: /Awa Grâce Mbarga/ }).click();
  await page.getByRole('link', { name: 'Reprendre' }).click();
  await expect(page.getByRole('heading', { name: 'Inscrire le père sur l’acte ?' })).toBeVisible();

  const id = await terminerSansPere(page);
  await expect(page.getByRole('heading', { name: 'C’est envoyé' })).toBeVisible();
  const agent = await membre('AGENT');
  await agent.agir(id, { action: 'PRENDRE_EN_CHARGE' }, { action: 'DEMANDER_CORRECTION', commentaire: 'Le second prénom ne correspond pas.' });

  await page.reload();
  await expect(page.getByText('Le second prénom ne correspond pas.')).toBeVisible();
  await page.getByRole('link', { name: 'Corriger la déclaration' }).click();
  await page.getByLabel('Prénoms').fill('Awa Gloire');
  while (await page.getByRole('button', { name: 'Continuer' }).isVisible()) {
    const titre = await page.getByRole('heading', { level: 1 }).textContent();
    await continuer(page);
    await expect(page.getByRole('heading', { level: 1 })).not.toHaveText(titre!);
  }
  await page.getByRole('button', { name: 'Envoyer la déclaration' }).click();
  await expect(page.getByRole('heading', { name: 'C’est envoyé' })).toBeVisible();

  await agent.agir(id, { action: 'PRENDRE_EN_CHARGE' }, { action: 'TRANSMETTRE' });
  await (await membre('OFFICIER')).agir(id, { action: 'VALIDER' });
  await page.reload();
  await expect(page.getByRole('heading', { name: 'L’acte est établi' })).toBeVisible();
  await expect(page.getByText(/Acte n° \d{4}\/\d{4}/)).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Awa Gloire Mbarga' })).toBeVisible();
});

test('les réponses fausses sont signalées avant de continuer', async ({ page }) => {
  await inscrire(page);
  await continuer(page);
  await expect(page.getByText('Remplissez ce champ')).toHaveCount(2);
  await expect(page.getByLabel('Prénoms')).toBeFocused();

  await page.getByLabel('Prénoms').fill('Awa 😀');
  await page.getByLabel('Nom', { exact: true }).fill('Mbarga');
  await continuer(page);
  await continuer(page);
  await expect(page.getByText('Choisissez une réponse')).toBeVisible();
  await page.getByRole('radio', { name: 'Un garçon' }).check();
  await continuer(page);
  await page.getByLabel('Date').fill(naissance(120));
  await expect(page.getByText('Cette naissance date de plus de 90 jours')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Continuer' })).toBeDisabled();
});

test('un fichier qui n’est pas une photo est refusé', async ({ page }) => {
  test.setTimeout(60_000);
  await inscrire(page);
  await remplirJusquAuPere(page);
  await page.getByRole('radio', { name: 'Oui, le déclarer' }).check();
  await continuer(page);
  await expect(page.getByRole('heading', { name: 'Qui est le père ?' })).toBeVisible();
  await page.goBack();
  await page.getByRole('radio', { name: 'Non, continuer sans' }).check();
  await continuer(page);
  await page.getByRole('radio', { name: 'Une autre personne' }).check();
  await page.getByLabel('Nom du déclarant').fill('Fotso');
  await page.getByLabel('Téléphone').fill('123');
  await continuer(page);
  await expect(page.getByText('Entrez 9 chiffres')).toBeVisible();
  await page.getByLabel('Téléphone').fill('600000000');
  await continuer(page);
  page.removeAllListeners('console'); // le navigateur note le refus 415 dans la console
  await page.locator('#CERTIFICAT_NAISSANCE').setInputFiles({ name: 'faux.pdf', mimeType: 'application/pdf', buffer: Buffer.from('<script>') });
  await expect(page.getByText('Ce fichier n’est ni une photo ni un PDF.')).toBeVisible();
  await continuer(page);
  await expect(page.getByText('Ajoutez toutes les photos pour continuer')).toBeVisible();
});

test('un visiteur vérifie un code et change de langue', async ({ page }) => {
  await page.goto('/');
  await expect(page.locator('.pays')).toBeVisible();
  await page.getByRole('button', { name: 'EN' }).click();
  await expect(page.getByRole('heading', { name: 'Register a birth without the queue' })).toBeVisible();
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await page.getByLabel('Code printed under the QR code').fill('abcd-efgh-jklm-npqr');
  await page.getByRole('button', { name: 'Check this certificate' }).click();
  await expect(page).toHaveURL(/verification\/ABCDEFGHJKLMNPQR$/);
  await expect(page.getByText('No certificate has this code')).toBeVisible();
});

test('un lien piégé ne fait pas sortir du site après la connexion', async ({ page }) => {
  await inscrire(page);
  await page.goto('/connexion?retour=//exemple.test');
  await expect(page).toHaveURL('http://localhost:4173/declarations');
});

test('aucune page ne déborde en largeur', async ({ page }) => {
  await inscrire(page);
  for (const chemin of ['/', '/verification', '/declarations', '/declarer', '/mot-de-passe', '/nulle-part']) {
    await page.goto(chemin);
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth), chemin).toBeLessThanOrEqual(0);
    // Rien ne sort non plus de l'en-tête, même si la page masque ce qui dépasse
    const depassement = await page.locator('.head').evaluate((t) => {
      const bord = t.getBoundingClientRect().right;
      return Math.max(...[...t.querySelectorAll('*')].map((e) => e.getBoundingClientRect().right - bord));
    });
    expect(depassement, chemin).toBeLessThanOrEqual(1);
    const lien = await page.locator('.head nav .lien').boundingBox();
    const langue = await page.locator('.head .lang').boundingBox();
    expect(lien!.x + lien!.width, `${chemin} : le lien passe sous le choix de langue`).toBeLessThanOrEqual(langue!.x);
  }
});
