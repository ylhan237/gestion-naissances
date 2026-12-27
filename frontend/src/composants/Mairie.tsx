import { useQueryClient } from '@tanstack/react-query';
import { type ReactNode, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, NavLink, useNavigate, useSearchParams } from 'react-router';
import type { Compte } from '../api';
import { seDeconnecter } from '../session';
import { Langues } from './Cadre';
import { Drapeau } from './Dessins';

/** Menu commun à tous les écrans de la mairie. Chacun ne voit que ce que son rôle permet. */
export function CadreMairie({ moi, titre, className = '', children }: { moi: Compte; titre: string; className?: string; children: ReactNode }) {
  const { t } = useTranslation();
  const client = useQueryClient();
  const naviguer = useNavigate();
  const liens = moi.role === 'ADMIN' ? (['comptes'] as const) : moi.role === 'AGENT' ? (['dossiers', 'registre', 'guichet'] as const) : (['dossiers', 'registre'] as const);
  return (
    <main className={`town ${className}`}>
      <title>{`${titre}, ${t('commun.mairie')}`}</title>
      <aside className="rail">
        <Link className="brand" to="/"><Drapeau decoratif /><span>{t('commun.mairie')}</span></Link>
        <nav aria-label={t('mairie.menu')}>{liens.map((l) => <NavLink key={l} to={`/mairie/${l}`}>{t(`mairie.${l}`)}</NavLink>)}</nav>
        <div className="qui">
          <p><b>{moi.prenoms} {moi.nom}</b><small>{t(`mairie.${moi.role}`)}</small></p>
          <button type="button" className="lien" onClick={() => seDeconnecter(client).then(() => naviguer('/connexion'), () => undefined)}>{t('commun.deconnexion')}</button>
          <Langues />
        </div>
      </aside>
      {children}
    </main>
  );
}

/** Recherche et page gardées dans l'adresse : le bouton Retour et un lien partagé retrouvent la même liste. */
export function useListe() {
  const [params] = useSearchParams();
  const naviguer = useNavigate();
  const q = params.get('q') ?? '';
  // Part de l'adresse réelle du navigateur : un dossier ouvert à l'instant doit le rester
  const changer = (valeurs: Record<string, string>, replace = false) => {
    const apres = new URLSearchParams(window.location.search);
    for (const [k, v] of Object.entries(valeurs)) v ? apres.set(k, v) : apres.delete(k);
    void naviguer({ pathname: window.location.pathname, search: apres.toString() }, { replace });
  };
  return { q, page: Math.max(0, Math.trunc(Number(params.get('page'))) || 0), params, changer };
}

/** Attend une courte pause dans la frappe avant d'interroger l'API. */
export function Recherche({ libelle, liste: { q, changer } }: { libelle: string; liste: ReturnType<typeof useListe> }) {
  const [texte, setTexte] = useState(q);
  useEffect(() => setTexte((t) => (t.trim() === q ? t : q)), [q]);
  useEffect(() => {
    if (texte.trim() === q) return;
    const attente = setTimeout(() => changer({ q: texte.trim(), page: '' }, true), 300);
    return () => clearTimeout(attente);
    // Seule la frappe relance l'attente
  }, [texte]);
  return <input type="search" aria-label={libelle} placeholder={libelle} autoComplete="off" maxLength={100} value={texte} onChange={(e) => setTexte(e.target.value)} />;
}

export function Pagination({ page, pages, changer }: { page: number; pages: number; changer: ReturnType<typeof useListe>['changer'] }) {
  const { t } = useTranslation();
  if (pages <= 1) return null;
  return (
    <div className="nav">
      <button type="button" className="btn quiet" disabled={page === 0} onClick={() => changer({ page: String(page - 1) })}>{t('mairie.precedent')}</button>
      <button type="button" className="btn quiet" disabled={page + 1 >= pages} onClick={() => changer({ page: String(page + 1) })}>{t('mairie.suivant')}</button>
    </div>
  );
}
