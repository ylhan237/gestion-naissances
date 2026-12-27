const COTE_MAX = 2200;

/**
 * Réduit une photo avant l'envoi : une photo de téléphone dépasse souvent 5 Mo.
 * La refaire retire aussi la position GPS que l'appareil y inscrit.
 */
export async function preparerPhoto(fichier: File): Promise<File> {
  if (!fichier.type.startsWith('image/')) return fichier;
  const image = await createImageBitmap(fichier, { imageOrientation: 'from-image' });
  const echelle = Math.min(1, COTE_MAX / Math.max(image.width, image.height));
  const toile = document.createElement('canvas');
  toile.width = Math.round(image.width * echelle);
  toile.height = Math.round(image.height * echelle);
  const dessin = toile.getContext('2d')!;
  dessin.fillStyle = '#fff';
  dessin.fillRect(0, 0, toile.width, toile.height);
  dessin.drawImage(image, 0, 0, toile.width, toile.height);
  image.close();
  const blob = await new Promise<Blob | null>((fini) => toile.toBlob(fini, 'image/jpeg', 0.85));
  if (!blob) throw new Error('Photo illisible');
  return new File([blob], fichier.name.replace(/\.[^.]*$/, '') + '.jpg', { type: 'image/jpeg' });
}
