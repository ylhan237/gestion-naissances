import { useQuery, useQueryClient } from '@tanstack/react-query';
import { type FormEvent, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router';
import { type Action, appeler, type Declaration, ErreurApi, type Identite, lireFichier, type Piece } from '../../api';
import { Acte } from '../../composants/Acte';
import { Alerte, Charge } from '../../composants/Cadre';
import { dateLongue, momentLong } from '../../dates';
import { depuisContenu } from '../../formulaire';
import { requeteDeclaration } from '../../session';

const MOTIF: Action[] = ['DEMANDER_CORRECTION', 'REJETER'];
/** Actions secondaires à gauche, décision principale à droite. */
const ORDRE: Action[] = ['DEMANDER_CORRECTION', 'REJETER', 'PRENDRE_EN_CHARGE', 'TRANSMETTRE', 'VALIDER'];
type Point = 'enfant' | 'naissance' | 'lieu' | 'mere' | 'pere';

/** Un dossier ouvert à la mairie. Les boutons viennent de l'API, qui connaît le rôle et le statut. */
export function Examen({ id }: { id: number }) {
  const { t, i18n } = useTranslation();
  const client = useQueryClient();
  const { data: d, error } = useQuery(requeteDeclaration(id));
  const [demande, setDemande] = useState<Action>();
  const [motif, setMotif] = useState('');
  const [coches, setCoches] = useState<Point[]>([]);
  const [fait, setFait] = useState<Action>();
  const [refus, setRefus] = useState<unknown>();
  const [enCours, setEnCours] = useState(false);

  if (!d) return error ? <Alerte erreur={error} /> : <Charge />;

  async function agir(action: Action, commentaire?: string) {
    if (enCours) return;
    setEnCours(true);
    setRefus(undefined);
    setFait(undefined);
    try {
      client.setQueryData(requeteDeclaration(id).queryKey, await appeler<Declaration>('POST', `/declarations/${id}/actions`, { action, version: d!.version, commentaire }));
      setFait(action);
      setMotif('');
      setDemande(undefined);
    } catch (e) {
      setRefus(e);
      if (e instanceof ErreurApi && e.statut === 409) {
        // Le contenu a pu changer : on recharge, et la comparaison est à refaire
        setCoches([]);
        setDemande(undefined);
        await client.invalidateQueries({ queryKey: requeteDeclaration(id).queryKey });
      }
    } finally {
      setEnCours(false);
      void client.invalidateQueries({ queryKey: ['declarations'] });
    }
  }

  const f = depuisContenu(d.contenu);
  const nom = [f.prenoms, f.nom].filter(Boolean).join(' ') || t('espace.sansNom');
  const verification = d.actions.includes('TRANSMETTRE');
  const jour = (iso: string | null) => (iso ? dateLongue(iso, i18n.language) : '');
  const parent = (i: Identite | null) => `${[i?.prenoms, i?.nom].filter(Boolean).join(' ')}, ${t('mairie.ne', { date: jour(i?.dateNaissance ?? null), piece: i?.numeroPieceIdentite ?? '' })}`;
  const points: [Point, string][] = [
    ['enfant', `${nom}, ${f.sexe && t(`form.${f.sexe as 'F' | 'M'}`).toLowerCase()}`], ['naissance', `${jour(f.date || null)}, ${f.heure}`], ['lieu', [f.etab, f.lieu].filter(Boolean).join(', ')],
    ['mere', parent(d.contenu.mere)], ...(d.contenu.pereDeclare ? [['pere', parent(d.contenu.pere)] as [Point, string]] : []),
  ];
  const tout = points.every(([p]) => coches.includes(p));
  const perime = refus instanceof ErreurApi && (refus.code === 'VERSION_PERIMEE' || refus.code === 'ACTION_IMPOSSIBLE');
  const confirmer = (e: FormEvent) => {
    e.preventDefault();
    if (demande) void agir(demande, MOTIF.includes(demande) ? motif : undefined);
  };

  return (
    <>
      <header>
        <div><h2>{nom}</h2><p>{d.reference}{d.canal === 'GUICHET' && `, ${t('mairie.auGuichet').toLowerCase()}`}</p></div>
        <span className={`st ${d.statut}`}>{t(`statut.${d.statut}`)}</span>
        {!demande && (
          <div className="acts">
            {d.modifiable && <Link className="btn main" to={`/mairie/guichet/${d.id}${d.statut === 'A_CORRIGER' ? '/enfant' : ''}`}>{t('mairie.completer')}</Link>}
            {ORDRE.filter((a) => d.actions.includes(a)).map((a) => (
              <button type="button" key={a} className={`btn ${MOTIF.includes(a) ? 'quiet' : 'main'}`} disabled={enCours || (a === 'TRANSMETTRE' && !tout)} aria-describedby={a === 'TRANSMETTRE' && !tout ? 'cochez' : undefined}
                onClick={() => (a === 'VALIDER' || MOTIF.includes(a) ? setDemande(a) : void agir(a))}>{t(`mairie.action.${a}`)}</button>
            ))}
          </div>
        )}
      </header>

      {fait && <p className="etat VALIDEE" role="status">{t(`mairie.fait.${fait}`)}</p>}
      {perime ? <p className="alerte" role="alert">{t('mairie.perime')}</p> : <Alerte erreur={refus} />}

      {demande && (
        <form className="why" onSubmit={confirmer} onKeyDown={(e) => e.key === 'Escape' && setDemande(undefined)}>
          {demande === 'VALIDER' ? (
            <><h3>{t('mairie.etablir', { nom })}</h3><p>{t('mairie.etablirT')}</p></>
          ) : (
            <div className="f">
              <label htmlFor="motif">{t(demande === 'REJETER' ? 'mairie.motifRejet' : 'mairie.motifCorrection')}</label>
              <textarea id="motif" rows={3} maxLength={1000} required autoFocus value={motif} onChange={(e) => setMotif(e.target.value)} aria-describedby="motif-a" />
              <small id="motif-a">{t('mairie.motifAide')}</small>
            </div>
          )}
          <div className="acts">
            <button type="submit" className="btn main" autoFocus={demande === 'VALIDER'} disabled={enCours || (demande !== 'VALIDER' && !motif.trim())}>{t(demande === 'VALIDER' ? 'mairie.action.VALIDER' : demande === 'REJETER' ? 'mairie.confirmerRejet' : 'mairie.envoyerDemande')}</button>
            <button type="button" className="btn quiet" onClick={() => setDemande(undefined)}>{t('mairie.annuler')}</button>
          </div>
        </form>
      )}

      {d.acte && <div className="card acts"><p className="ref">{t('dossier.numero', { numero: d.acte.numero })}</p><a className="btn main" href={`/api/actes/${d.acte.id}/pdf`} download>{t('mairie.pdf')}</a></div>}

      <div className={verification ? 'cols' : undefined}>
        {verification && (
          <fieldset className="card">
            <legend className="sr">{t('mairie.comparer')}</legend>
            <h3>{t('mairie.comparer')}</h3>
            {points.map(([p, valeur]) => (
              <label className="pt" key={p}>
                <input type="checkbox" checked={coches.includes(p)} onChange={(e) => setCoches((l) => (e.target.checked ? [...l, p] : l.filter((x) => x !== p)))} />
                <span>{t(`mairie.${p}`)}</span><b>{valeur}</b>
              </label>
            ))}
            {!tout && <p id="cochez"><small>{t('mairie.cochezTout')}</small></p>}
          </fieldset>
        )}
        {d.pieces.length > 0 && <Documents d={d} />}
      </div>

      <div className="off"><Acte f={f} numero={d.acte?.numero} dresse={d.acte?.etabliLe} /></div>
      <div className="card">
        <h3>{t('dossier.historique')}</h3>
        <ol className="hist">
          {d.historique.map((h) => (
            <li key={h.date}><time dateTime={h.date}>{momentLong(h.date, i18n.language)}</time><span>{t(`statut.${h.nouveau}`)}{h.auteur && `, ${t('mairie.par', { nom: h.auteur })}`}{h.commentaire && <em>{h.commentaire}</em>}</span></li>
          ))}
        </ol>
      </div>
    </>
  );
}

function Documents({ d }: { d: Declaration }) {
  const { t } = useTranslation();
  const [choisie, setChoisie] = useState(d.pieces[0]!.id);
  const piece = d.pieces.find((p) => p.id === choisie) ?? d.pieces[0]!;
  return (
    <section className="card docs">
      <h3>{t('mairie.documents')}</h3>
      <div className="tabs">{d.pieces.map((p) => <button type="button" key={p.id} aria-pressed={p.id === piece.id} onClick={() => setChoisie(p.id)}>{t(`pieces.${p.type}`)}</button>)}</div>
      <Apercu key={piece.id} d={d} piece={piece} />
    </section>
  );
}

/** Un aperçu par document : l'adresse temporaire du précédent n'est jamais réutilisée. */
function Apercu({ d, piece }: { d: Declaration; piece: Piece }) {
  const { t } = useTranslation();
  const chemin = `/declarations/${d.id}/pieces/${piece.id}`;
  const image = piece.typeMime.startsWith('image/');
  const { data, error } = useQuery({ queryKey: ['piece', d.id, piece.id], queryFn: () => lireFichier(chemin, image ? piece.typeMime : 'application/pdf'), staleTime: Infinity, gcTime: 60_000 });
  const [url, setUrl] = useState<string>();
  useEffect(() => {
    if (!data) return setUrl(undefined);
    const u = URL.createObjectURL(data);
    setUrl(u);
    return () => URL.revokeObjectURL(u);
  }, [data]);
  return (
    <>
      <Alerte erreur={error} />
      {!url && !error && <Charge />}
      {url && (image ? <a href={url} target="_blank" rel="noreferrer"><img src={url} alt={t(`pieces.${piece.type}`)} /></a> : <iframe src={url} title={t(`pieces.${piece.type}`)} />)}
      <a className="lien" href={`/api${chemin}`} download>{t('mairie.telecharger')}</a>
    </>
  );
}
