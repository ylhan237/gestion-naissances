import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Link, useParams } from 'react-router';
import type { Statut } from '../api';
import { Acte } from '../composants/Acte';
import { Alerte, Charge, Page } from '../composants/Cadre';
import { momentLong } from '../dates';
import { depuisContenu } from '../formulaire';
import { requeteDeclaration } from '../session';

/** Nombre de jalons franchis : envoyée, vérifiée, signée, à retirer. */
const JALONS: Record<Statut, number> = { BROUILLON: 0, A_CORRIGER: 0, SOUMISE: 1, EN_VERIFICATION: 1, TRANSMISE: 2, REJETEE: 2, VALIDEE: 4 };

export function Dossier() {
  const { t, i18n } = useTranslation();
  const { id } = useParams();
  const { data: d, error } = useQuery(requeteDeclaration(Number(id)));
  if (!d) return <Page titre={t('espace.titre')}>{error ? <div className="etroit"><Alerte erreur={error} /><Link className="btn quiet" to="/declarations">{t('commun.espace')}</Link></div> : <Charge />}</Page>;

  const f = depuisContenu(d.contenu);
  const nom = [f.prenoms, f.nom].filter(Boolean).join(' ') || t('espace.sansNom');
  const motif = d.statut === 'A_CORRIGER' || d.statut === 'REJETEE' ? d.historique.at(-1)?.commentaire : null;
  return (
    <Page titre={nom}>
      <Link className="lien" to="/declarations">{t('commun.espace')}</Link>
      <div className="titre"><h1>{nom}</h1><span className={`st ${d.statut}`}>{t(`statut.${d.statut}`)}</span></div>
      <div className="suivi">
        <div>
          <section className={`etat ${d.statut}`}>
            <h2>{t(`dossier.${d.statut}`)}</h2>
            {d.acte && <p className="ref">{t('dossier.numero', { numero: d.acte.numero })}</p>}
            <p>{t(`dossier.${d.statut}t`)}</p>
            {motif && <blockquote>{motif}</blockquote>}
            {d.modifiable && <Link className="btn main" to={`/declarations/${d.id}/modifier${d.statut === 'A_CORRIGER' ? '/enfant' : ''}`}>{t(d.statut === 'A_CORRIGER' ? 'dossier.corriger' : 'dossier.reprendre')}</Link>}
            <p><small>{d.reference}</small></p>
          </section>
          {d.statut !== 'REJETEE' && (
            <ol className="jalons">{(['j1', 'j2', 'j3', 'j4'] as const).map((j, i) => <li key={j} className={i < JALONS[d.statut] ? 'fait' : undefined}>{t(`dossier.${j}`)}</li>)}</ol>
          )}
          {d.pieces.length > 0 && (
            <section><h2>{t('dossier.pieces')}</h2><ul className="pieces">{d.pieces.map((p) => <li key={p.id}><a href={`/api/declarations/${d.id}/pieces/${p.id}`} download>{t(`pieces.${p.type}`)}</a></li>)}</ul></section>
          )}
          <section>
            <h2>{t('dossier.historique')}</h2>
            <ol className="hist">{d.historique.map((h) => <li key={h.date}><time dateTime={h.date}>{momentLong(h.date, i18n.language)}</time>{t(`statut.${h.nouveau}`)}</li>)}</ol>
          </section>
        </div>
        <section aria-label={t('dossier.apercu')}><Acte f={f} numero={d.acte?.numero} dresse={d.acte?.etabliLe} /></section>
      </div>
    </Page>
  );
}
