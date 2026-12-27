// Dates du site. « Aujourd'hui » est celui du Cameroun, comme dans l'API.
const UNITES =
  ' un deux trois quatre cinq six sept huit neuf dix onze douze treize quatorze quinze seize dix-sept dix-huit dix-neuf'.split(' ');
const DIZAINES = ['', '', 'vingt', 'trente', 'quarante', 'cinquante', 'soixante'];
const JOUR = 86_400_000;

export const DELAI_JOURS = 90;

export function aujourdhui(): string {
  return dateCameroun(new Date());
}

export function dateCameroun(moment: Date): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Africa/Douala' }).format(moment);
}

const midi = (iso: string) => new Date(`${iso}T12:00:00Z`);

export function joursEntre(debut: string, fin: string): number {
  return Math.round((midi(fin).getTime() - midi(debut).getTime()) / JOUR);
}

export function ilYA(jours: number): string {
  return dateCameroun(new Date(midi(aujourdhui()).getTime() - jours * JOUR));
}

export function dateLongue(iso: string, langue: string): string {
  return midi(iso).toLocaleDateString(langue === 'en' ? 'en-GB' : 'fr-FR', { day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC' });
}

export function momentLong(iso: string, langue: string): string {
  return new Date(iso).toLocaleString(langue === 'en' ? 'en-GB' : 'fr-FR', { day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit', timeZone: 'Africa/Douala' });
}

/** Même règle que l'acte PDF : dans une date, « cent » et « vingt » restent invariables. */
function nombre(n: number): string {
  const suite = (debut: string, reste: number) => (reste ? `${debut} ${nombre(reste)}` : debut);
  if (n >= 1000) return suite(n >= 2000 ? `${UNITES[Math.floor(n / 1000)]} mille` : 'mille', n % 1000);
  if (n >= 100) return suite(n >= 200 ? `${UNITES[Math.floor(n / 100)]} cent` : 'cent', n % 100);
  if (n < 20) return UNITES[n]!;
  if (n >= 80) return n === 80 ? 'quatre-vingt' : `quatre-vingt-${UNITES[n - 80]}`;
  const dizaine = n >= 70 ? 6 : Math.floor(n / 10);
  const reste = n - dizaine * 10;
  return DIZAINES[dizaine]! + (reste ? (reste === 1 || reste === 11 ? ' et ' : '-') + UNITES[reste] : '');
}

/** Date en chiffres puis en lettres, toujours en français, comme sur l'acte. */
export function dateActe(iso: string): string {
  if (!/^(19|20)\d\d-\d\d-\d\d$/.test(iso)) return '';
  const d = midi(iso);
  const jour = d.getUTCDate();
  const mois = d.toLocaleDateString('fr-FR', { month: 'long', timeZone: 'UTC' });
  return `${iso.split('-').reverse().join('/')}, ${jour === 1 ? 'premier' : nombre(jour)} ${mois} ${nombre(d.getUTCFullYear())}`;
}
