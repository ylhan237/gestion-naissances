import { useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, Navigate, Route, Routes, useLocation } from 'react-router';
import { Page, Reserve } from './composants/Cadre';
import { Accueil } from './pages/Accueil';
import { ModifierDeclaration, NouvelleDeclaration } from './pages/Assistant';
import { Connexion, Inscription, MotDePasse } from './pages/Compte';
import { Comptes } from './pages/mairie/Comptes';
import { Dossiers } from './pages/mairie/Dossiers';
import { Registre } from './pages/mairie/Registre';
import { Dossier } from './pages/Dossier';
import { Espace } from './pages/Espace';
import { Verification } from './pages/Verification';

function Introuvable() {
  const { t } = useTranslation();
  return (
    <Page titre={t('introuvable.titre')}>
      <div className="etroit"><h1>{t('introuvable.titre')}</h1><p className="lead">{t('introuvable.texte')}</p><Link className="btn main" to="/">{t('commun.accueil')}</Link></div>
    </Page>
  );
}

export function App() {
  const { t } = useTranslation();
  const { pathname, hash } = useLocation();
  useEffect(() => {
    if (!hash) window.scrollTo(0, 0);
  }, [pathname, hash]);
  return (
    <>
      <p className="demo">{t('commun.demo')}</p>
      <Routes>
        <Route path="/" element={<Accueil />} />
        <Route path="/verification/:code?" element={<Verification />} />
        <Route path="/connexion" element={<Connexion />} />
        <Route path="/inscription" element={<Inscription />} />
        <Route path="/mot-de-passe" element={<MotDePasse />} />
        <Route path="/mairie" element={<Reserve roles={['AGENT', 'OFFICIER', 'ADMIN']}>{(moi) => <Navigate to={moi.role === 'ADMIN' ? '/mairie/comptes' : '/mairie/dossiers'} replace />}</Reserve>} />
        <Route path="/mairie/dossiers/:id?" element={<Reserve roles={['AGENT', 'OFFICIER']}>{(moi) => <Dossiers moi={moi} />}</Reserve>} />
        <Route path="/mairie/registre" element={<Reserve roles={['AGENT', 'OFFICIER']}>{(moi) => <Registre moi={moi} />}</Reserve>} />
        <Route path="/mairie/guichet" element={<Reserve roles={['AGENT']}>{() => <NouvelleDeclaration />}</Reserve>} />
        <Route path="/mairie/guichet/:id/:etape?" element={<Reserve roles={['AGENT']}>{() => <ModifierDeclaration />}</Reserve>} />
        <Route path="/mairie/comptes" element={<Reserve roles={['ADMIN']}>{(moi) => <Comptes moi={moi} />}</Reserve>} />
        <Route path="/declarations" element={<Reserve>{(moi) => <Espace moi={moi} />}</Reserve>} />
        <Route path="/declarer" element={<Reserve>{() => <NouvelleDeclaration />}</Reserve>} />
        <Route path="/declarations/:id" element={<Reserve>{() => <Dossier />}</Reserve>} />
        <Route path="/declarations/:id/modifier/:etape?" element={<Reserve>{() => <ModifierDeclaration />}</Reserve>} />
        <Route path="*" element={<Introuvable />} />
      </Routes>
    </>
  );
}
