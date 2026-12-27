import { useQueryClient } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, Navigate, useLocation, useNavigate } from 'react-router';
import { type Compte, ErreurApi } from '../api';
import { seDeconnecter, useMoi } from '../session';
import { Drapeau } from './Dessins';

export function Entete() {
  const { t, i18n } = useTranslation();
  const { data: moi } = useMoi();
  const client = useQueryClient();
  const naviguer = useNavigate();
  return (
    <div className="head">
      <Link className="brand" to="/">
        <Drapeau decoratif />
        <span>{t('commun.mairie')}<small>{t('commun.service')}</small></span>
      </Link>
      <nav>
        {moi ? (
          <button type="button" className="lien" onClick={() => seDeconnecter(client).then(() => naviguer('/'), () => undefined)}>{t('commun.deconnexion')}</button>
        ) : (
          moi === null && <Link className="lien" to="/connexion">{t('commun.connexion')}</Link>
        )}
        <div className="lang" role="group" aria-label={t('commun.langue')}>
          {(['fr', 'en'] as const).map((l) => (
            <button type="button" key={l} aria-pressed={i18n.language === l} onClick={() => void i18n.changeLanguage(l)}>{l.toUpperCase()}</button>
          ))}
        </div>
      </nav>
    </div>
  );
}

export function Page({ titre, children }: { titre: string; children: ReactNode }) {
  const { t } = useTranslation();
  return (
    <main className="page">
      <title>{`${titre}, ${t('commun.mairie')}`}</title>
      <Entete />
      {children}
    </main>
  );
}

export const Charge = () => <p className="charge" role="status">{useTranslation().t('commun.charge')}</p>;

export function Alerte({ erreur }: { erreur: unknown }) {
  const { t, i18n } = useTranslation();
  if (!erreur) return null;
  const code = erreur instanceof ErreurApi && i18n.exists(`api.${erreur.code}`) ? erreur.code : 'INCONNUE';
  return <p className="alerte" role="alert">{t(`api.${code}` as 'api.INCONNUE')}</p>;
}

/** Réservé aux parents connectés. L'API contrôle de toute façon chaque accès, ceci ne fait que guider. */
export function Reserve({ children }: { children: (compte: Compte) => ReactNode }) {
  const { t } = useTranslation();
  const { data: moi, error, refetch } = useMoi();
  const { pathname } = useLocation();
  if (error) return <Page titre={t('commun.espace')}><Alerte erreur={error} /><button type="button" className="btn quiet" style={{ marginTop: 16 }} onClick={() => void refetch()}>{t('commun.reessayer')}</button></Page>;
  if (moi === undefined) return <Charge />;
  if (moi === null) return <Navigate to={`/connexion?retour=${encodeURIComponent(pathname)}`} replace />;
  if (moi.motDePasseProvisoire) return <Navigate to="/mot-de-passe" replace />;
  if (moi.role !== 'PARENT') return <Navigate to="/mairie" replace />;
  return children(moi);
}
