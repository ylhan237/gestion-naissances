import { keepPreviousData, queryOptions, useQueries, useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Link, useParams } from 'react-router';
import { appeler, type Compte, type PageDeclarations, type Statut } from '../../api';
import { Alerte } from '../../composants/Cadre';
import { CadreMairie, Pagination, Recherche, useListe } from '../../composants/Mairie';
import { dateCameroun, dateLongue } from '../../dates';
import { Examen } from './Examen';

const FILES: Record<'AGENT' | 'OFFICIER', Statut[]> = {
  AGENT: ['SOUMISE', 'EN_VERIFICATION', 'A_CORRIGER', 'BROUILLON', 'TRANSMISE', 'REJETEE'],
  OFFICIER: ['TRANSMISE', 'VALIDEE', 'REJETEE'],
};

const requeteFile = (statut: Statut | '', q: string, page: number) =>
  queryOptions({
    queryKey: ['declarations', 'mairie', statut, q, page],
    queryFn: () => appeler<PageDeclarations>('GET', `/declarations?${new URLSearchParams({ ...(statut && { statut }), recherche: q, page: String(page) })}`),
    // De nouveaux dossiers arrivent pendant que l'écran est ouvert
    refetchInterval: 60_000,
  });

export function Dossiers({ moi }: { moi: Compte }) {
  const { t, i18n } = useTranslation();
  const { id } = useParams();
  const liste = useListe();
  const { q, page, params, changer } = liste;
  const files = FILES[moi.role as 'AGENT' | 'OFFICIER'];
  const file = files.find((s) => s === params.get('file')) ?? files[0]!;
  const totaux = useQueries({ queries: files.map((s) => requeteFile(s, '', 0)) });
  const { data, error } = useQuery({ ...requeteFile(q ? '' : file, q, page), placeholderData: keepPreviousData });

  return (
    <CadreMairie moi={moi} titre={t('mairie.dossiers')} className={id ? 'ouvert' : ''}>
      <section className="inbox">
        <h1>{t('mairie.dossiers')}</h1>
        <Recherche libelle={t('mairie.chercher')} liste={liste} />
        <div className="tabs">
          {files.map((s, i) => (
            <button type="button" key={s} aria-pressed={!q && s === file} onClick={() => changer({ file: s, q: '', page: '' })}>
              {t(`mairie.file.${s}`)} ({totaux[i]?.data?.total ?? '…'})
            </button>
          ))}
        </div>
        <Alerte erreur={error} />
        <ul className="list" aria-label={q ? t('mairie.resultats') : t(`mairie.file.${file}`)}>
          {data?.declarations.map((d) => (
            <li key={d.id}>
              <Link to={`/mairie/dossiers/${d.id}?${params}`} aria-current={String(d.id) === id ? 'true' : undefined}>
                <b>{[d.enfantPrenoms, d.enfantNom].filter(Boolean).join(' ') || t('espace.sansNom')}</b>
                <small>{d.reference}{d.canal === 'GUICHET' && `, ${t('mairie.auGuichet').toLowerCase()}`}</small>
                <small>{dateLongue(dateCameroun(new Date(d.soumiseLe ?? d.modifieeLe)), i18n.language)}</small>
                {q && <span className={`st ${d.statut}`}>{t(`statut.${d.statut}`)}</span>}
              </Link>
            </li>
          ))}
          {data?.total === 0 && <li className="none">{t(q ? 'mairie.aucun' : 'mairie.rien')}</li>}
        </ul>
        {data && <Pagination page={page} pages={data.pages} changer={changer} />}
      </section>
      <section className="file">
        {id ? <><Link className="lien retour" to={`/mairie/dossiers?${params}`}>{t('mairie.liste')}</Link><Examen key={id} id={Number(id)} /></> : <p className="none">{t('mairie.choisir')}</p>}
      </section>
    </CadreMairie>
  );
}
