import { useQuery, useQueryClient } from '@tanstack/react-query';
import { type FormEvent, type ReactNode, useEffect, useLayoutEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Navigate, useLocation, useNavigate, useParams } from 'react-router';
import { appeler, type Declaration, ErreurApi, type Piece, type TypePiece } from '../api';
import { Acte, type Zone } from '../composants/Acte';
import { Alerte, Charge, Entete, Page } from '../composants/Cadre';
import { Choix, Texte } from '../composants/Champs';
import { aujourdhui, dateCameroun, dateLongue } from '../dates';
import {
  type Champ, depuisContenu, type Erreurs, ETAPES, type Etape, erreursServeur, etapeDe, etapes, fautes, type Formulaire, horsDelai, piecesDemandees, premiereEtapeIncomplete, VIDE, versContenu,
} from '../formulaire';
import { preparerPhoto } from '../photo';
import { requeteDeclaration } from '../session';

const ZONES: Partial<Record<Etape, Zone>> = { enfant: 'enfant', sexe: 'enfant', quand: 'enfant', ou: 'enfant', mere: 'mere', mere2: 'mere', pere: 'pere', pere1: 'pere', pere2: 'pere', decl: 'fin' };
const estEtape = (e?: string): e is Etape => ETAPES.includes(e as Etape);

/** Le même assistant sert au parent en ligne et à l'agent au guichet, seules les adresses changent. */
function useChemins() {
  const guichet = useLocation().pathname.startsWith('/mairie');
  return {
    nouveau: guichet ? '/mairie/guichet' : '/declarer',
    dossier: (id: number) => (guichet ? `/mairie/dossiers/${id}` : `/declarations/${id}`),
    modifier: (id: number, etape: Etape) => (guichet ? `/mairie/guichet/${id}/${etape}` : `/declarations/${id}/modifier/${etape}`),
  };
}

export const NouvelleDeclaration = () => <Assistant etape="enfant" />;

export function ModifierDeclaration() {
  const { t } = useTranslation();
  const params = useParams();
  const chemins = useChemins();
  const id = Number(params.id);
  // Pas de rechargement automatique : il écraserait une saisie en cours
  const { data: d, error } = useQuery({ ...requeteDeclaration(id), staleTime: Infinity, refetchOnWindowFocus: false });
  if (error && !d) return <Page titre={t('commun.declarer')}><Alerte erreur={error} /></Page>;
  if (!d) return <Charge />;
  if (!d.modifiable) return <Navigate to={chemins.dossier(id)} replace />;
  const f = depuisContenu(d.contenu);
  if (!estEtape(params.etape) || !etapes(f).includes(params.etape)) {
    const manque = premiereEtapeIncomplete(f, { pieces: d.pieces, premierEnvoi: d.soumiseLe ? dateCameroun(new Date(d.soumiseLe)) : undefined });
    // En correction, les réponses ne sont pas encore enregistrées : l'assistant connaît mieux les étapes
    if (!estEtape(params.etape) || d.statut === 'BROUILLON') return <Navigate to={chemins.modifier(id, manque)} replace />;
  }
  return <Assistant key={id} declaration={d} etape={params.etape} />;
}

function Assistant({ declaration, etape }: { declaration?: Declaration; etape: Etape }) {
  const { t, i18n } = useTranslation();
  const client = useQueryClient();
  const naviguer = useNavigate();
  const chemins = useChemins();
  const [f, setF] = useState<Formulaire>(() => (declaration ? depuisContenu(declaration.contenu) : VIDE));
  const [erreurs, setErreurs] = useState<{ etape: Etape; champs: Erreurs }>({ etape, champs: {} });
  const [refus, setRefus] = useState<unknown>();
  const [enCours, setEnCours] = useState(false);
  const [acteVisible, setActeVisible] = useState(false);
  // Version et contenu connus de l'API : une version plus récente ailleurs sera refusée, pas écrasée
  const connu = useRef({ version: declaration?.version ?? 0, contenu: declaration ? JSON.stringify(versContenu(f)) : '' });
  const formulaire = useRef<HTMLFormElement>(null);
  const titre = useRef<HTMLHeadingElement>(null);

  const brouillon = !declaration || declaration.statut === 'BROUILLON';
  const pieces = declaration?.pieces ?? [];
  const premierEnvoi = declaration?.soumiseLe ? dateCameroun(new Date(declaration.soumiseLe)) : undefined;
  const contexte = { pieces, premierEnvoi };
  const liste = etapes(f);
  const rang = liste.indexOf(etape);
  const champs = erreurs.etape === etape ? erreurs.champs : {};

  useEffect(() => {
    if (!Object.keys(champs).length) titre.current?.focus();
    // Uniquement au changement d'étape
  }, [etape]);
  useEffect(() => {
    if (Object.keys(champs).length) formulaire.current?.querySelector<HTMLElement>('[aria-invalid=true], .pick:has(.err) input')?.focus();
  }, [erreurs]);

  const aller = (e: Etape, id = declaration?.id) => naviguer(id ? chemins.modifier(id, e) : chemins.nouveau);
  const signaler = (e: Etape, x: Erreurs) => {
    setErreurs({ etape: e, champs: x });
    if (e !== etape) void aller(e);
  };
  const retenir = (d: Declaration, contenu: string) => {
    connu.current = { version: d.version, contenu };
    client.setQueryData(requeteDeclaration(d.id).queryKey, d);
    void client.invalidateQueries({ queryKey: ['declarations'] });
    return d;
  };

  async function enregistrer(): Promise<Declaration> {
    const contenu = versContenu(f);
    const texte = JSON.stringify(contenu);
    if (!declaration) return retenir(await appeler<Declaration>('POST', '/declarations', contenu), texte);
    if (texte === connu.current.contenu) return declaration;
    return retenir(await appeler<Declaration>('PUT', `/declarations/${declaration.id}`, { version: connu.current.version, contenu }), texte);
  }

  async function envoyer() {
    const incomplete = liste.find((e) => Object.keys(fautes(e, f, contexte)).length);
    if (incomplete) return signaler(incomplete, fautes(incomplete, f, contexte));
    const d = await enregistrer();
    await appeler('POST', `/declarations/${d.id}/actions`, { action: 'SOUMETTRE', version: connu.current.version });
    await client.fetchQuery({ ...requeteDeclaration(d.id), staleTime: 0 });
    void client.invalidateQueries({ queryKey: ['declarations'] });
    await naviguer(chemins.dossier(d.id), { replace: true });
  }

  async function continuer(e: FormEvent) {
    e.preventDefault();
    if (enCours) return;
    setRefus(undefined);
    const x = fautes(etape, f, contexte);
    if (Object.keys(x).length) return signaler(etape, x);
    setErreurs({ etape, champs: {} });
    setEnCours(true);
    try {
      if (etape === 'fin') await envoyer();
      else {
        // Une correction part en une fois : l'API refuse un dossier déjà envoyé qui redevient incomplet
        const id = brouillon ? (await enregistrer()).id : declaration.id;
        await aller(liste[rang + 1]!, id);
      }
    } catch (x) {
      const surChamps = x instanceof ErreurApi ? erreursServeur(x.champs) : {};
      const premier = (Object.keys(surChamps) as (Champ | 'docs')[])[0];
      if (premier) signaler(etapeDe(premier), surChamps);
      setRefus(x);
    } finally {
      setEnCours(false);
    }
  }

  const nom = f.prenoms.trim().split(/\s+/)[0] || t('form.votreEnfant');
  const erreur = (k: Champ | 'docs') => champs[k] && t(`erreur.${champs[k]}`);
  const lien = (k: Champ) => ({ id: k, erreur: erreur(k), onChange: (v: string) => setF((a) => ({ ...a, [k]: v })) });
  const texte = (k: Champ, libelle: string, plus: Partial<Parameters<typeof Texte>[0]> = {}) => <Texte {...lien(k)} value={f[k]} libelle={libelle} {...plus} />;
  const jour = (k: Champ, libelle: string) => texte(k, libelle, { type: 'date', max: aujourdhui(), min: '1900-01-01' });
  const qui = (q: 'm' | 'p') => (
    <>
      {texte(`${q}pre`, t('form.prenoms'), { maxLength: 150, aide: t('form.facultatif') })}{texte(`${q}nom`, t('form.nom'))}
      <div className="two">{jour(`${q}date`, t('form.dateNaissance'))}{texte(`${q}lieu`, t('form.lieuNaissance'), { maxLength: 150 })}</div>
    </>
  );
  const vie = (q: 'm' | 'p') => (
    <>
      <div className="two">{texte(`${q}prof`, t('form.profession'), { maxLength: 120 })}{texte(`${q}nat`, t('form.nationalite'), { maxLength: 80 })}</div>
      {texte(`${q}dom`, t('form.domicile'), { maxLength: 200, aide: t('form.domicileA') })}{texte(`${q}doc`, t('form.piece'), { maxLength: 50, aide: t('form.pieceA') })}
    </>
  );
  const tardif = horsDelai(f, premierEnvoi);
  const genre = f.sexe === 'M' ? 'M' : 'F';

  const questions: Record<Etape, () => [string, string, ReactNode]> = {
    enfant: () => [t('form.enfant'), t('form.enfantT'), <>{texte('prenoms', t('form.prenoms'), { maxLength: 150 })}{texte('nom', t('form.nom'))}</>],
    sexe: () => [t('form.sexe', { nom }), '', <Choix {...lien('sexe')} valeur={f.sexe} legende={t('form.sexeL')} options={[['F', t('form.F')], ['M', t('form.M')]]} />],
    quand: () => [t(`form.quand${genre}`, { nom }), t('form.quandT'), (
      <>
        <div className="two">{jour('date', t('form.date'))}{texte('heure', t('form.heure'), { type: 'time' })}</div>
        {tardif && <div className="warn" role="alert"><b>{t('form.delai')}</b><p>{t('form.delaiT')}</p></div>}
      </>
    )],
    ou: () => [t(`form.ou${genre}`, { nom }), '', <>{texte('etab', t('form.etab'), { maxLength: 150 })}{texte('lieu', t('form.lieu'), { maxLength: 150 })}</>],
    mere: () => [t('form.mere'), t('form.recopier'), qui('m')],
    mere2: () => [t('form.mere2'), t('form.mentions'), vie('m')],
    pere: () => [t('form.pere'), '', <Choix {...lien('pere')} valeur={f.pere} legende={t('form.pereL')} options={[['oui', t('form.oui'), t('form.ouiT')], ['non', t('form.non'), t('form.nonT')]]} />],
    pere1: () => [t('form.pere1'), t('form.recopier'), qui('p')],
    pere2: () => [t('form.pere2'), t('form.mentions'), vie('p')],
    decl: () => [t('form.decl'), '', (
      <>
        <Choix {...lien('qual')} valeur={f.qual} legende={t('form.declL')} options={[['MERE', t('form.MERE')], ...(f.pere === 'oui' ? [['PERE', t('form.PERE')] as [string, string]] : []), ['AUTRE', t('form.AUTRE')]]} />
        {f.qual === 'AUTRE' && <div className="two">{texte('dpre', t('form.dpre'), { maxLength: 150 })}{texte('dnom', t('form.dnom'))}</div>}
        {texte('tel', t('form.tel'), { type: 'tel', maxLength: 25, aide: t('form.telA') })}
      </>
    )],
    docs: () => [t('form.docs'), t('form.docsT'), declaration && <><Pieces declaration={declaration} demandees={piecesDemandees(f)} />{champs.docs && <span className="err" role="alert">{erreur('docs')}</span>}</>],
    fin: () => [t('form.fin'), t('form.finT'), (
      <div className="recap">
        {([
          ['enfant', t('form.rEnfant'), `${f.prenoms} ${f.nom}`], ['quand', t('form.rNaissance'), f.date && `${dateLongue(f.date, i18n.language)}, ${f.heure}`],
          ['mere', t('form.rMere'), `${f.mpre} ${f.mnom}`], ['pere', t('form.rPere'), f.pere === 'oui' ? `${f.ppre} ${f.pnom}` : t('form.nonDeclare')],
        ] as const).map(([e, libelle, valeur]) => (
          <div className="doc" key={e}><small>{libelle}</small><b>{valeur}</b><button type="button" className="btn" onClick={() => aller(e)}>{t('form.modifier')}<span className="sr"> {libelle}</span></button></div>
        ))}
      </div>
    )],
  };
  const [question, aide, reponses] = questions[etape]();

  return (
    <main className="decl">
      <title>{`${question} ${t('commun.mairie')}`}</title>
      <form className="form" ref={formulaire} onSubmit={continuer} noValidate>
        <Entete />
        <div className="prog"><i style={{ width: `${((rang + 1) / liste.length) * 100}%` }} /></div>
        <small>{t('form.etape', { n: rang + 1, total: liste.length })}, {t(brouillon ? 'form.enregistre' : 'form.correction')}</small>
        <button type="button" className="btn quiet see" onClick={() => setActeVisible(true)}>{t('form.voir')}</button>
        <div className="q" key={etape}>
          <h1 tabIndex={-1} ref={titre}>{question}</h1>
          {aide && <p className="lead">{aide}</p>}
          <Alerte erreur={refus} />
          {reponses}
        </div>
        <div className="nav">
          {rang > 0 && <button type="button" className="btn quiet" onClick={() => aller(liste[rang - 1]!)}>{t('commun.retour')}</button>}
          <button type="submit" className="btn main" disabled={enCours || (etape === 'quand' && tardif)}>{t(etape === 'fin' ? 'form.envoyer' : 'commun.continuer')}</button>
        </div>
      </form>
      <ActeEnDirect f={f} zone={ZONES[etape]} ouvert={acteVisible} fermer={() => setActeVisible(false)} />
    </main>
  );
}

/** Sur grand écran, la vue se rapproche de la partie de l'acte en cours de saisie. */
function ActeEnDirect({ f, zone, ouvert, fermer }: { f: Formulaire; zone?: Zone; ouvert: boolean; fermer: () => void }) {
  const { t } = useTranslation();
  const cadre = useRef<HTMLElement>(null);
  const vue = useRef<HTMLDivElement>(null);
  useLayoutEffect(() => {
    const placer = () => {
      const boite = cadre.current;
      const acte = vue.current;
      if (!boite || !acte || innerWidth <= 860) return;
      const partie = zone && acte.querySelector<HTMLElement>(`[data-zone=${zone}]`);
      const visible = boite.clientHeight - 68;
      if (!partie) {
        acte.style.transform = `scale(${Math.min(1, (visible - 40) / acte.offsetHeight)})`;
        return;
      }
      const k = Math.min(1.16, (boite.clientWidth - 24) / acte.offsetWidth);
      const milieu = (partie.offsetTop + partie.offsetHeight / 2) * k;
      acte.style.transform = `translateY(${-Math.max(0, Math.min(acte.offsetHeight * k - visible + 40, milieu - visible / 2))}px) scale(${k})`;
    };
    placer();
    const o = new ResizeObserver(placer);
    o.observe(cadre.current!);
    return () => o.disconnect();
  }, [zone]);
  useEffect(() => {
    if (!ouvert) return;
    const echap = (e: KeyboardEvent) => e.key === 'Escape' && fermer();
    addEventListener('keydown', echap);
    return () => removeEventListener('keydown', echap);
  }, [ouvert, fermer]);
  return (
    <aside className={`live${ouvert ? ' open' : ''}`} ref={cadre} aria-label={t('form.direct')}>
      <button type="button" className="btn sun" onClick={fermer}>{t('commun.fermer')}</button>
      <div className="cam" ref={vue}><Acte f={f} zone={zone} /></div>
      <p>{t('form.direct')}</p>
    </aside>
  );
}

function Pieces({ declaration, demandees }: { declaration: Declaration; demandees: TypePiece[] }) {
  const { t } = useTranslation();
  const client = useQueryClient();
  const [occupe, setOccupe] = useState<TypePiece>();
  const [erreur, setErreur] = useState<unknown>();
  const enTrop = !demandees.includes('PIECE_IDENTITE_PERE') && declaration.pieces.some((p) => p.type === 'PIECE_IDENTITE_PERE');
  const types: TypePiece[] = enTrop ? [...demandees, 'PIECE_IDENTITE_PERE'] : demandees;

  async function agir(type: TypePiece, action: () => Promise<(liste: Piece[]) => Piece[]>) {
    setErreur(undefined);
    setOccupe(type);
    try {
      const change = await action();
      client.setQueryData(requeteDeclaration(declaration.id).queryKey, (d) => d && { ...d, pieces: change(d.pieces) });
    } catch (e) {
      setErreur(e);
    } finally {
      setOccupe(undefined);
    }
  }
  const ajouter = (type: TypePiece, fichier: File) =>
    agir(type, async () => {
      const envoi = new FormData();
      envoi.append('fichier', await preparerPhoto(fichier).catch(() => { throw new ErreurApi(400, 'PHOTO_ILLISIBLE'); }));
      const piece = await appeler<Piece>('POST', `/declarations/${declaration.id}/pieces?type=${type}`, envoi);
      return (l) => [...l, piece];
    });
  const retirer = (p: Piece) =>
    agir(p.type, async () => {
      await appeler('DELETE', `/declarations/${declaration.id}/pieces/${p.id}`);
      return (l) => l.filter((x) => x.id !== p.id);
    });

  return (
    <div className="recap">
      <Alerte erreur={erreur} />
      {types.map((type) => {
        const siennes = declaration.pieces.filter((p) => p.type === type);
        const refusee = !demandees.includes(type);
        const titre = t(`pieces.${type}`);
        return (
          <div className={`doc${siennes.length && !refusee ? ' on' : ''}`} key={type}>
            <b>{titre}</b>
            <small role="status">{occupe === type ? t('pieces.envoi') : t(refusee ? 'pieces.enTrop' : 'pieces.aide')}</small>
            {!refusee && (
              <>
                <input type="file" id={type} accept="image/jpeg,image/png,application/pdf" disabled={!!occupe}
                  onChange={(e) => { const fichier = e.target.files?.[0]; e.target.value = ''; if (fichier) void ajouter(type, fichier); }} />
                <label className="btn" htmlFor={type}>{t(siennes.length ? 'pieces.autre' : 'pieces.ajouter')}<span className="sr"> {titre}</span></label>
              </>
            )}
            {siennes.length > 0 && (
              <ul>{siennes.map((p) => <li key={p.id}><a href={`/api/declarations/${declaration.id}/pieces/${p.id}`} download>{p.nomFichier}</a><button type="button" className="lien" disabled={!!occupe} onClick={() => void retirer(p)}>{t('pieces.retirer')}<span className="sr"> {p.nomFichier}</span></button></li>)}</ul>
            )}
          </div>
        );
      })}
    </div>
  );
}
