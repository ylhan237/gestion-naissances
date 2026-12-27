import '@fontsource-variable/host-grotesk';
import './styles.css';
import './i18n';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router';
import { App } from './App';
import { ErreurApi } from './api';

const client = new QueryClient({
  defaultOptions: {
    queries: {
      // Réessaie une panne passagère, jamais un refus de l'API
      retry: (essais, e) => essais < 2 && (!(e instanceof ErreurApi) || e.statut === 0 || e.statut >= 502),
    },
  },
});

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={client}>
      <BrowserRouter>
        <App />
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
);
