import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { appeler, type Compte, type PageActes } from '../../api';
import { Alerte, Charge } from '../../composants/Cadre';
import { CadreMairie, Pagination, Recherche, useListe } from '../../composants/Mairie';
import { dateLongue } from '../../dates';

const PAR_PAGE = 20;

export function Registre({ moi }: { moi: Compte }) {
  const { t, i18n } = useTranslation();
  const liste = useListe();
  const { q, page } = liste;
  const { data, error } = useQuery({
    queryKey: ['actes', q, page],
    queryFn: () => appeler<PageActes>('GET', `/actes?${new URLSearchParams({ recherche: q, page: String(page) })}`),
    placeholderData: keepPreviousData,
  });
  return (
    <CadreMairie moi={moi} titre={t('mairie.registre')} className="large">
      <section className="file">
        <header><h1>{t('mairie.registre')}</h1></header>
        <Recherche libelle={t('mairie.chercherActe')} liste={liste} />
        <Alerte erreur={error} />
        {!data && !error && <Charge />}
        <ul className="lignes">
          {data?.actes.map((a) => (
            <li key={a.id}>
              <div><b>{[a.enfantPrenoms, a.enfantNom].filter(Boolean).join(' ')}</b>{a.enfantDateNaissance && <small>{t('mairie.neLe', { date: dateLongue(a.enfantDateNaissance, i18n.language) })}</small>}</div>
              <div><b>{a.numero}</b><small>{t('mairie.acteDu', { date: dateLongue(a.etabliLe, i18n.language) })}</small></div>
              <a className="btn quiet" href={`/api/actes/${a.id}/pdf`} download>{t('mairie.telecharger')}<span className="sr"> {a.numero}</span></a>
            </li>
          ))}
          {data?.total === 0 && <li className="none">{t('mairie.aucunActe')}</li>}
        </ul>
        {data && <Pagination page={page} pages={Math.ceil(data.total / PAR_PAGE)} changer={liste.changer} />}
      </section>
    </CadreMairie>
  );
}
