import { useQuery } from '@tanstack/react-query';
import { type FormEvent, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useNavigate, useParams } from 'react-router';
import { appeler, type Verification as Resultat } from '../api';
import { Alerte, Charge, Page } from '../composants/Cadre';
import { Texte } from '../composants/Champs';
import { Non, Oui } from '../composants/Dessins';
import { dateLongue } from '../dates';

export function FormulaireCode({ initial = '' }: { initial?: string }) {
  const { t } = useTranslation();
  const naviguer = useNavigate();
  const [code, setCode] = useState(initial);
  const envoyer = (e: FormEvent) => {
    e.preventDefault();
    const propre = code.replace(/[^a-z0-9]/gi, '').toUpperCase();
    if (propre) void naviguer(`/verification/${propre}`);
  };
  return (
    <form onSubmit={envoyer}>
      <Texte id="code" libelle={t('verification.code')} aide={t('verification.aide')} value={code} onChange={setCode} placeholder="ABCD-EFGH-JKLM-NPQR" autoCapitalize="characters" spellCheck={false} maxLength={40} required />
      <button type="submit" className="btn sun">{t('verification.bouton')}</button>
    </form>
  );
}

export function Verification() {
  const { t, i18n } = useTranslation();
  const { code } = useParams();
  const { data, error } = useQuery({
    queryKey: ['verification', code],
    queryFn: () => appeler<Resultat>('GET', `/verification/${encodeURIComponent(code!.slice(0, 40))}`),
    enabled: !!code,
  });
  return (
    <Page titre={t('verification.titre')}>
      <div className="etroit verifier">
        <h1>{t('verification.titre')}</h1>
        {code && !data && !error && <Charge />}
        <Alerte erreur={error} />
        {data?.authentique && (
          <section className="etat VALIDEE" role="status">
            <div className="res"><Oui />{t('verification.oui')}</div>
            <dl><dt>{t('verification.numero')}</dt><dd>{data.numero}</dd><dt>{t('verification.etabli')}</dt><dd>{dateLongue(data.etabliLe!, i18n.language)}</dd></dl>
            <p>{t('verification.comparer')}</p><p>{t('verification.prive')}</p>
          </section>
        )}
        {data && !data.authentique && (
          <section className="etat REJETEE" role="status"><div className="res no"><Non />{t('verification.non')}</div><p>{t('verification.nonT')}</p></section>
        )}
        <FormulaireCode key={code} initial={code?.match(/.{1,4}/g)?.join('-')} />
      </div>
    </Page>
  );
}
