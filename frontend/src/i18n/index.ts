import i18next from 'i18next';
import { initReactI18next } from 'react-i18next';
import { en } from './en';
import { fr } from './fr';

declare module 'i18next' {
  interface CustomTypeOptions {
    defaultNS: 'site';
    resources: { site: typeof fr };
  }
}

const CLE = 'langue';
const lire = () => {
  try {
    return localStorage.getItem(CLE);
  } catch {
    return null;
  }
};

i18next.on('languageChanged', (langue) => {
  document.documentElement.lang = langue;
  try {
    localStorage.setItem(CLE, langue);
  } catch {
    // Navigation privée : la langue ne sera pas retenue
  }
});

void i18next.use(initReactI18next).init({
  resources: { fr: { site: fr }, en: { site: en } },
  defaultNS: 'site',
  lng: lire() === 'en' ? 'en' : 'fr',
  fallbackLng: 'fr',
  interpolation: { escapeValue: false }, // React échappe déjà
});

export default i18next;
