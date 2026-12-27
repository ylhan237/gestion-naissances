import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router';
import { appeler, type Compte, type PageDeclarations } from '../api';
import { Alerte, Charge, Page } from '../composants/Cadre';
import { dateCameroun, dateLongue } from '../dates';

export function Espace({ moi }: { moi: Compte }) {
  const { t, i18n } = useTranslation();
  const [page, setPage] = useState(0);
  const { data, error } = useQuery({
    queryKey: ['declarations', page],
    queryFn: () => appeler<PageDeclarations>('GET', `/declarations?page=${page}`),
    placeholderData: keepPreviousData,
  });
  const jour = (iso: string) => dateLongue(dateCameroun(new Date(iso)), i18n.language);
  return (
    <Page titre={t('espace.titre')}>
      <p className="lead">{t('espace.bonjour', { nom: moi.prenoms })}</p>
      <div className="titre"><h1>{t('espace.titre')}</h1>{!!data?.total && <Link className="btn main" to="/declarer">{t('commun.declarer')}</Link>}</div>
      <Alerte erreur={error} />
      {!data && !error && <Charge />}
      {data?.total === 0 && (
        <div className="vide"><h2>{t('espace.vide')}</h2><p className="lead">{t('espace.videT')}</p><Link className="btn main" to="/declarer">{t('commun.declarer')}</Link></div>
      )}
      <ul className="dossiers">
        {data?.declarations.map((d) => (
          <li key={d.id}>
            <Link to={`/declarations/${d.id}`}>
              <b>{[d.enfantPrenoms, d.enfantNom].filter(Boolean).join(' ') || t('espace.sansNom')}</b>
              <small>{d.reference}</small>
              <small>{d.soumiseLe ? t('espace.envoye', { date: jour(d.soumiseLe) }) : t('espace.modifie', { date: jour(d.modifieeLe) })}</small>
              <span className={`st ${d.statut}`}>{t(`statut.${d.statut}`)}</span>
            </Link>
          </li>
        ))}
      </ul>
      {!!data && data.pages > 1 && (
        <div className="nav" style={{ marginTop: 20 }}>
          <button type="button" className="btn quiet" disabled={page === 0} onClick={() => setPage(page - 1)}>{t('espace.precedent')}</button>
          <button type="button" className="btn quiet" disabled={page + 1 >= data.pages} onClick={() => setPage(page + 1)}>{t('espace.suivant')}</button>
        </div>
      )}
    </Page>
  );
}
