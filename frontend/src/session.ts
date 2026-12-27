import { type QueryClient, queryOptions, useQuery } from '@tanstack/react-query';
import { appeler, type Compte, type Declaration, ErreurApi } from './api';

export const requeteMoi = queryOptions({
  queryKey: ['moi'],
  queryFn: async () => {
    try {
      return await appeler<Compte>('GET', '/auth/moi');
    } catch (e) {
      if (e instanceof ErreurApi && e.statut === 401) return null;
      throw e;
    }
  },
  staleTime: 60_000,
});

export const useMoi = () => useQuery(requeteMoi);

export const requeteDeclaration = (id: number) =>
  queryOptions({ queryKey: ['declaration', id], queryFn: () => appeler<Declaration>('GET', `/declarations/${id}`) });

export async function seConnecter(client: QueryClient, email: string, motDePasse: string): Promise<Compte> {
  await appeler('POST', '/auth/connexion', new URLSearchParams({ email, motDePasse }));
  client.clear();
  const compte = await client.fetchQuery(requeteMoi);
  if (!compte) throw new ErreurApi(401, 'COOKIES_REFUSES');
  return compte;
}

/** Vide aussi les données gardées en mémoire : un téléphone est souvent partagé. */
export async function seDeconnecter(client: QueryClient) {
  await appeler('POST', '/auth/deconnexion').catch((e) => {
    if (!(e instanceof ErreurApi && e.statut === 401)) throw e;
  });
  client.clear();
  client.setQueryData(requeteMoi.queryKey, null);
}
