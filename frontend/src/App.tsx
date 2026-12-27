import { useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { Link, Route, Routes, useLocation } from 'react-router';
import { Page, Reserve } from './composants/Cadre';
import { Accueil } from './pages/Accueil';
import { ModifierDeclaration, NouvelleDeclaration } from './pages/Assistant';
import { Connexion, EspaceMairie, Inscription, MotDePasse } from './pages/Compte';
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
        <Route path="/mairie" element={<EspaceMairie />} />
        <Route path="/declarations" element={<Reserve>{(moi) => <Espace moi={moi} />}</Reserve>} />
        <Route path="/declarer" element={<Reserve>{() => <NouvelleDeclaration />}</Reserve>} />
        <Route path="/declarations/:id" element={<Reserve>{() => <Dossier />}</Reserve>} />
        <Route path="/declarations/:id/modifier/:etape?" element={<Reserve>{() => <ModifierDeclaration />}</Reserve>} />
        <Route path="*" element={<Introuvable />} />
      </Routes>
    </>
  );
}
