import { keepPreviousData, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { appeler, type Compte, type PageComptes, type Role } from '../../api';
import { Alerte, Charge } from '../../composants/Cadre';
import { Texte } from '../../composants/Champs';
import { CadreMairie, Pagination, Recherche, useListe } from '../../composants/Mairie';
import { useEnvoi } from '../Compte';

const ROLES: Role[] = ['AGENT', 'OFFICIER', 'ADMIN', 'PARENT'];
interface Remise { nom: string; motDePasse: string }

function ChoixRole({ id, role, changer }: { id: string; role: Role; changer: (r: Role) => void }) {
  const { t } = useTranslation();
  return <div className="f"><label htmlFor={id}>{t('mairie.role')}</label><select id={id} value={role} onChange={(e) => changer(e.target.value as Role)}>{ROLES.map((r) => <option key={r} value={r}>{t(`mairie.${r}`)}</option>)}</select></div>;
}

export function Comptes({ moi }: { moi: Compte }) {
  const { t } = useTranslation();
  const liste = useListe();
  const { q, page } = liste;
  const [creation, setCreation] = useState(false);
  const [ouvert, setOuvert] = useState<number>();
  // Gardé seulement en mémoire, le temps de le noter
  const [remise, setRemise] = useState<Remise>();
  const { data, error } = useQuery({
    queryKey: ['comptes', q, page],
    queryFn: () => appeler<PageComptes>('GET', `/admin/utilisateurs?${new URLSearchParams({ recherche: q, page: String(page) })}`),
    placeholderData: keepPreviousData,
  });
  const remettre = (r: Remise) => {
    setRemise(r);
    setCreation(false);
    setOuvert(undefined);
    scrollTo(0, 0);
  };
  return (
    <CadreMairie moi={moi} titre={t('mairie.comptes')} className="large">
      <section className="file">
        <header><div><h1>{t('mairie.comptes')}</h1></div>{!creation && <button type="button" className="btn main" onClick={() => { setCreation(true); setRemise(undefined); }}>{t('mairie.creer')}</button>}</header>
        {remise && <MotDePasseRemis key={remise.motDePasse} {...remise} fermer={() => setRemise(undefined)} />}
        {creation && <Creation remettre={remettre} fermer={() => setCreation(false)} />}
        <Recherche libelle={t('mairie.chercherCompte')} liste={liste} />
        <Alerte erreur={error} />
        {!data && !error && <Charge />}
        <ul className="lignes">
          {data?.comptes.map((c) => (
            <li key={c.id}>
              <div><b>{c.prenoms} {c.nom}</b><small>{c.email}</small></div>
              <div className="etiquettes"><span className="st">{t(`mairie.${c.role}`)}</span>{!c.actif && <span className="st REJETEE">{t('mairie.desactive')}</span>}{c.motDePasseProvisoire && <span className="st A_CORRIGER">{t('mairie.provisoire')}</span>}</div>
              {c.id === moi.id ? <small>{t('mairie.vous')}</small> : <button type="button" className="btn quiet" aria-expanded={ouvert === c.id} onClick={() => setOuvert(ouvert === c.id ? undefined : c.id)}>{t(ouvert === c.id ? 'commun.fermer' : 'mairie.modifier')}<span className="sr"> {c.prenoms} {c.nom}</span></button>}
              {ouvert === c.id && <Acces compte={c} remettre={remettre} />}
            </li>
          ))}
          {data?.total === 0 && <li className="none">{t('mairie.aucunCompte')}</li>}
        </ul>
        {data && <Pagination page={page} pages={data.pages} changer={liste.changer} />}
      </section>
    </CadreMairie>
  );
}

function MotDePasseRemis({ nom, motDePasse, fermer }: Remise & { fermer: () => void }) {
  const { t } = useTranslation();
  const [copie, setCopie] = useState(false);
  return (
    <div className="etat VALIDEE" role="status">
      <h2>{t('mairie.remettre', { nom })}</h2>
      <code>{motDePasse}</code>
      <p>{t('mairie.remettreT')}</p>
      <div className="acts">
        <button type="button" className="btn main" onClick={() => void navigator.clipboard?.writeText(motDePasse).then(() => setCopie(true), () => undefined)}>{t(copie ? 'mairie.copie' : 'mairie.copier')}</button>
        <button type="button" className="btn quiet" onClick={fermer}>{t('commun.fermer')}</button>
      </div>
    </div>
  );
}

function Creation({ remettre, fermer }: { remettre: (r: Remise) => void; fermer: () => void }) {
  const { t, i18n } = useTranslation();
  const client = useQueryClient();
  const [f, setF] = useState({ prenoms: '', nom: '', email: '' });
  const [role, setRole] = useState<Role>('AGENT');
  const { erreur, enCours, envoyer } = useEnvoi(async () => {
    const r = await appeler<{ compte: Compte; motDePasseProvisoire: string }>('POST', '/admin/utilisateurs', { ...f, role, langue: i18n.language.toUpperCase() });
    void client.invalidateQueries({ queryKey: ['comptes'] });
    remettre({ nom: `${r.compte.prenoms} ${r.compte.nom}`, motDePasse: r.motDePasseProvisoire });
  });
  const champ = (id: keyof typeof f) => ({ id, value: f[id], onChange: (v: string) => setF((a) => ({ ...a, [id]: v })), required: true });
  return (
    <form className="card saisie" onSubmit={envoyer}>
      <h2>{t('mairie.creer')}</h2>
      <Alerte erreur={erreur} />
      <div className="two"><Texte {...champ('prenoms')} libelle={t('compte.prenoms')} maxLength={150} /><Texte {...champ('nom')} libelle={t('compte.nom')} /></div>
      <div className="two"><Texte {...champ('email')} type="email" libelle={t('compte.email')} maxLength={254} /><ChoixRole id="role" role={role} changer={setRole} /></div>
      <div className="acts"><button type="submit" className="btn main" disabled={enCours}>{t('mairie.creer')}</button><button type="button" className="btn quiet" onClick={fermer}>{t('mairie.annuler')}</button></div>
    </form>
  );
}

function Acces({ compte, remettre }: { compte: Compte; remettre: (r: Remise) => void }) {
  const { t } = useTranslation();
  const client = useQueryClient();
  const [role, setRole] = useState(compte.role);
  const [actif, setActif] = useState(compte.actif);
  const [fait, setFait] = useState(false);
  const acces = useEnvoi(async () => {
    setFait(false);
    await appeler('PUT', `/admin/utilisateurs/${compte.id}/acces`, { role, actif });
    setFait(true);
    await client.invalidateQueries({ queryKey: ['comptes'] });
  });
  const reinitialisation = useEnvoi(async () => {
    const { motDePasseProvisoire } = await appeler<{ motDePasseProvisoire: string }>('POST', `/admin/utilisateurs/${compte.id}/mot-de-passe-provisoire`);
    void client.invalidateQueries({ queryKey: ['comptes'] });
    remettre({ nom: `${compte.prenoms} ${compte.nom}`, motDePasse: motDePasseProvisoire });
  });
  return (
    <form className="saisie" onSubmit={acces.envoyer}>
      <Alerte erreur={acces.erreur ?? reinitialisation.erreur} />
      {fait && <p role="status">{t('mairie.enregistre')}</p>}
      <ChoixRole id={`role-${compte.id}`} role={role} changer={setRole} />
      <label className="case"><input type="checkbox" checked={actif} onChange={(e) => setActif(e.target.checked)} />{t('mairie.actif')}</label>
      <div className="acts">
        <button type="submit" className="btn main" disabled={acces.enCours || (role === compte.role && actif === compte.actif)}>{t('mairie.enregistrer')}</button>
        <button type="button" className="btn quiet" disabled={reinitialisation.enCours} onClick={reinitialisation.envoyer}>{t('mairie.reinitialiser')}</button>
      </div>
    </form>
  );
}
