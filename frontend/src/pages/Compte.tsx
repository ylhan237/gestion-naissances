import { useQueryClient } from '@tanstack/react-query';
import { type FormEvent, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router';
import { appeler, type Compte, ErreurApi } from '../api';
import { Alerte, Charge, Page } from '../composants/Cadre';
import { Texte } from '../composants/Champs';
import { seConnecter, seDeconnecter, useMoi } from '../session';

/** Lance un envoi, garde l'erreur et bloque le bouton pendant l'attente. */
function useEnvoi(action: () => Promise<void>) {
  const [erreur, setErreur] = useState<unknown>();
  const [enCours, setEnCours] = useState(false);
  const envoyer = async (e: FormEvent) => {
    e.preventDefault();
    if (enCours) return;
    setErreur(undefined);
    setEnCours(true);
    try {
      await action();
    } catch (x) {
      setErreur(x);
    } finally {
      setEnCours(false);
    }
  };
  return { erreur, enCours, envoyer };
}

/** Seulement un chemin de ce site : un lien piégé ne doit pas envoyer ailleurs après la connexion. */
export const cheminSur = (retour: string | null) => (retour && /^\/(?![/\\])/.test(retour) ? retour : '/declarations');

const accueilDe = (moi: Compte, retour: string | null) =>
  moi.motDePasseProvisoire ? '/mot-de-passe' : moi.role === 'PARENT' ? cheminSur(retour) : '/mairie';

export function Connexion() {
  const { t } = useTranslation();
  const client = useQueryClient();
  const naviguer = useNavigate();
  const [recherche] = useSearchParams();
  const { state } = useLocation();
  const { data: moi } = useMoi();
  const [email, setEmail] = useState('');
  const [motDePasse, setMotDePasse] = useState('');
  const { erreur, enCours, envoyer } = useEnvoi(async () => {
    try {
      const compte = await seConnecter(client, email, motDePasse);
      await naviguer(accueilDe(compte, recherche.get('retour')), { replace: true });
    } catch (e) {
      throw e instanceof ErreurApi && e.statut === 401 && e.code !== 'COOKIES_REFUSES' ? new ErreurApi(401, 'IDENTIFIANTS') : e;
    }
  });
  if (moi && !enCours) return <Navigate to={accueilDe(moi, recherche.get('retour'))} replace />;
  return (
    <Page titre={t('compte.connexion')}>
      <form className="etroit" onSubmit={envoyer}>
        <h1>{t('compte.connexion')}</h1>
        {state?.change && <p className="etat VALIDEE" role="status">{t('compte.change')}</p>}
        <Alerte erreur={erreur} />
        <Texte id="email" type="email" libelle={t('compte.email')} value={email} onChange={setEmail} autoComplete="username" maxLength={254} required />
        <Texte id="motDePasse" type="password" libelle={t('compte.motDePasse')} value={motDePasse} onChange={setMotDePasse} autoComplete="current-password" required />
        <button type="submit" className="btn main" disabled={enCours}>{t('compte.connexion')}</button>
        <p>{t('compte.pasDeCompte')} <Link to={`/inscription?${recherche}`}>{t('compte.inscription')}</Link></p>
        <p className="lead">{t('compte.oublie')}</p>
      </form>
    </Page>
  );
}

const INSCRIPTION = { prenoms: '', nom: '', email: '', telephone: '', motDePasse: '' };
const CHAMPS_INSCRIPTION = { email: 'email', motDePasse: 'motDePasse', telephone: 'telephoneCompte' } as const;

export function Inscription() {
  const { t, i18n } = useTranslation();
  const client = useQueryClient();
  const naviguer = useNavigate();
  const [recherche] = useSearchParams();
  const { data: moi } = useMoi();
  const [f, setF] = useState(INSCRIPTION);
  const { erreur, enCours, envoyer } = useEnvoi(async () => {
    const telephone = f.telephone.replace(/[\s.-]/g, '') || null;
    await appeler('POST', '/auth/inscription', { ...f, telephone, langue: i18n.language.toUpperCase() });
    const compte = await seConnecter(client, f.email, f.motDePasse);
    await naviguer(accueilDe(compte, recherche.get('retour')), { replace: true });
  });
  if (moi && !enCours) return <Navigate to={accueilDe(moi, recherche.get('retour'))} replace />;
  const champs = erreur instanceof ErreurApi ? erreur.champs : {};
  const champ = (id: keyof typeof INSCRIPTION) => ({
    id, value: f[id], onChange: (v: string) => setF((a) => ({ ...a, [id]: v })),
    erreur: champs[id] && t(`erreur.${id in CHAMPS_INSCRIPTION ? CHAMPS_INSCRIPTION[id as keyof typeof CHAMPS_INSCRIPTION] : 'obligatoire'}`),
  });
  return (
    <Page titre={t('compte.inscription')}>
      <form className="etroit" onSubmit={envoyer}>
        <h1>{t('compte.inscription')}</h1>
        <p className="lead">{t('compte.inscriptionT')}</p>
        <Alerte erreur={erreur} />
        <Texte {...champ('prenoms')} libelle={t('compte.prenoms')} autoComplete="given-name" maxLength={150} required />
        <Texte {...champ('nom')} libelle={t('compte.nom')} autoComplete="family-name" required />
        <Texte {...champ('email')} type="email" libelle={t('compte.email')} autoComplete="username" maxLength={254} required />
        <Texte {...champ('telephone')} type="tel" libelle={t('compte.telephone')} autoComplete="tel" maxLength={25} />
        <Texte {...champ('motDePasse')} type="password" libelle={t('compte.motDePasse')} aide={t('compte.regle')} autoComplete="new-password" minLength={12} maxLength={72} required />
        <button type="submit" className="btn main" disabled={enCours}>{t('compte.creer')}</button>
        <p>{t('compte.dejaCompte')} <Link to={`/connexion?${recherche}`}>{t('compte.connexion')}</Link></p>
      </form>
    </Page>
  );
}

export function MotDePasse() {
  const { t } = useTranslation();
  const client = useQueryClient();
  const naviguer = useNavigate();
  const { data: moi } = useMoi();
  const [actuel, setActuel] = useState('');
  const [nouveau, setNouveau] = useState('');
  const { erreur, enCours, envoyer } = useEnvoi(async () => {
    await appeler('POST', '/auth/mot-de-passe', { actuel, nouveau });
    // L'API a fermé toutes les sessions du compte
    await naviguer('/connexion', { replace: true, state: { change: true } });
    await seDeconnecter(client);
  });
  if (moi === undefined) return <Charge />;
  if (moi === null && !enCours) return <Navigate to="/connexion" replace />;
  return (
    <Page titre={t('compte.changer')}>
      <form className="etroit" onSubmit={envoyer}>
        <h1>{t('compte.provisoire')}</h1>
        {moi?.motDePasseProvisoire && <p className="lead">{t('compte.provisoireT')}</p>}
        <Alerte erreur={erreur} />
        <Texte id="actuel" type="password" libelle={t('compte.actuel')} value={actuel} onChange={setActuel} autoComplete="current-password" required />
        <Texte id="nouveau" type="password" libelle={t('compte.nouveau')} aide={t('compte.regle')} value={nouveau} onChange={setNouveau} autoComplete="new-password" minLength={12} maxLength={72} required />
        <button type="submit" className="btn main" disabled={enCours}>{t('compte.changer')}</button>
      </form>
    </Page>
  );
}

/** Provisoire : les écrans des agents, officiers et administrateurs arrivent à l'étape 8. */
export function EspaceMairie() {
  const { t } = useTranslation();
  const { data: moi } = useMoi();
  if (moi === undefined) return <Charge />;
  if (moi === null) return <Navigate to="/connexion" replace />;
  if (moi.role === 'PARENT') return <Navigate to="/declarations" replace />;
  return <Page titre={t('compte.mairie')}><div className="etroit"><h1>{t('compte.mairie')}</h1><p className="lead">{t('compte.mairieT')}</p></div></Page>;
}
