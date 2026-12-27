import { describe, expect, it } from 'vitest';
import { aujourdhui, dateActe, ilYA } from './dates';
import { depuisContenu, erreursServeur, etapes, fautes, type Formulaire, premiereEtapeIncomplete, VIDE, versContenu } from './formulaire';

const complet: Formulaire = {
  ...VIDE, prenoms: 'Awa', nom: 'Mbarga', sexe: 'F', date: aujourdhui(), heure: '06:30', lieu: 'Ndoumba', etab: 'Hôpital',
  mpre: 'Clarisse', mnom: 'Mbarga', mdate: '1998-04-12', mlieu: 'Ndoumba', mprof: 'Infirmière', mdom: 'Ndoumba', mdoc: 'FICTIF',
  pere: 'non', qual: 'MERE', tel: '600000000',
};
const pieces = [{ type: 'CERTIFICAT_NAISSANCE' as const }, { type: 'PIECE_IDENTITE_MERE' as const }];

describe('formulaire', () => {
  it('revient identique après un passage par l’API', () => {
    expect(depuisContenu(versContenu(complet))).toEqual(complet);
    const autre = { ...complet, qual: 'AUTRE', dnom: 'Fotso', dpre: 'Rose', pere: 'oui', pnom: 'Essomba', pdate: '1990-01-01' };
    expect(depuisContenu(versContenu(autre))).toEqual(autre);
  });

  it('n’envoie jamais le père s’il n’est pas déclaré', () => {
    const contenu = versContenu({ ...complet, pnom: 'Essomba', qual: 'PERE' });
    expect(contenu.pere).toBeNull();
    expect(contenu.declarant?.qualite).toBeNull();
  });

  it('reprend le nom du parent qui déclare et nettoie le téléphone', () => {
    const { declarant } = versContenu({ ...complet, tel: '+237 6 00 00 00 00' });
    expect(declarant).toEqual({ nom: 'Mbarga', prenoms: 'Clarisse', qualite: 'MERE', telephone: '+237600000000' });
  });

  it('saute les étapes du père s’il n’est pas déclaré', () => {
    expect(etapes(complet)).not.toContain('pere1');
    expect(etapes({ ...complet, pere: 'oui' })).toContain('pere1');
  });

  it('ouvre le brouillon à la première étape incomplète', () => {
    expect(premiereEtapeIncomplete(VIDE, { pieces: [] })).toBe('enfant');
    expect(premiereEtapeIncomplete(complet, { pieces: [] })).toBe('docs');
    expect(premiereEtapeIncomplete(complet, { pieces })).toBe('fin');
  });

  it('applique le délai de 90 jours, compté jusqu’au premier envoi', () => {
    expect(fautes('quand', { ...complet, date: ilYA(90) }, { pieces })).toEqual({});
    expect(fautes('quand', { ...complet, date: ilYA(91) }, { pieces })).toEqual({ date: 'delai' });
    expect(fautes('quand', { ...complet, date: ilYA(91) }, { pieces, premierEnvoi: ilYA(5) })).toEqual({});
    expect(fautes('quand', { ...complet, date: ilYA(-1) }, { pieces })).toEqual({ date: 'futur' });
  });

  it('demande de retirer la pièce d’un père non déclaré', () => {
    expect(fautes('docs', complet, { pieces: [...pieces, { type: 'PIECE_IDENTITE_PERE' }] })).toEqual({ docs: 'photoPere' });
  });

  it('place les refus de l’API sur le bon champ', () => {
    expect(
      erreursServeur({ 'mere.dateNaissance': 'Doit précéder', 'enfant.prenoms': 'Contient un caractère impossible à imprimer', 'pieces.CERTIFICAT_NAISSANCE': 'Obligatoire' }),
    ).toEqual({ mdate: 'verifier', prenoms: 'caractere', docs: 'photos' });
  });
});

describe('dateActe', () => {
  it.each([
    ['2026-12-27', '27/12/2026, vingt-sept décembre deux mille vingt-six'],
    ['1980-01-01', '01/01/1980, premier janvier mille neuf cent quatre-vingt'],
    ['1971-08-21', '21/08/1971, vingt et un août mille neuf cent soixante et onze'],
    ['', ''],
  ])('%s', (iso, attendu) => expect(dateActe(iso)).toBe(attendu));
});
