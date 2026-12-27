import { type CSSProperties, type ReactNode, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router';
import { Acte } from '../composants/Acte';
import { Entete } from '../composants/Cadre';
import { Drapeau, FauxQr, Ndop, Oui, Signature } from '../composants/Dessins';
import { aujourdhui, DELAI_JOURS, ilYA, joursEntre } from '../dates';
import { VIDE } from '../formulaire';
import { useMoi } from '../session';
import { FormulaireCode } from './Verification';

const EXEMPLE = {
  ...VIDE, prenoms: 'Amina Rose', nom: 'Atangana', sexe: 'F', date: ilYA(46), heure: '06:30', etab: 'Hôpital de district', lieu: 'Ndoumba',
  mpre: 'Jeanne', mnom: 'Atangana', mdate: '1997-04-18', mlieu: 'Ebolowa', mprof: 'Institutrice', mdom: 'Ndoumba', mdoc: 'CNI (exemple) 000',
  pere: 'oui', ppre: 'Samuel', pnom: 'Atangana', pdate: '1992-10-03', plieu: 'Yaoundé', pprof: 'Menuisier', pdom: 'Ndoumba', pdoc: 'CNI (exemple) 111', qual: 'PERE',
};
const ETABLI = ilYA(38);
const NUMERO = `${ETABLI.slice(0, 4)}/0312`;
const COULEURS = ['#2a35c9', '#ffc83d', '#0a7a55', '#0d1240'];
const n = (i: number) => ({ '--n': i }) as CSSProperties;
const couleur = (i: number) => ({ '--c': COULEURS[i] }) as CSSProperties;

/** Vrai dès que l'élément est arrivé à l'écran, puis pour toujours. */
function useVu<T extends Element>() {
  const ref = useRef<T>(null);
  const [vu, setVu] = useState(false);
  useEffect(() => {
    if (!ref.current) return;
    const o = new IntersectionObserver(([e]) => {
      if (e && (e.isIntersecting || e.boundingClientRect.top < 0)) {
        setVu(true);
        o.disconnect();
      }
    }, { rootMargin: '0px 0px -12% 0px' });
    o.observe(ref.current);
    return () => o.disconnect();
  }, []);
  return [ref, vu] as const;
}

function Etapes() {
  const { t } = useTranslation();
  const liste = useRef<HTMLOListElement>(null);
  const [active, setActive] = useState(0);
  // Seule une classe change au défilement : rien n'est déplacé ni recréé
  useEffect(() => {
    const o = new IntersectionObserver((es) => es.forEach((e) => e.isIntersecting && setActive(Number((e.target as HTMLElement).dataset.s))), { rootMargin: '-50% 0px -50% 0px' });
    liste.current?.querySelectorAll('li').forEach((li) => o.observe(li));
    return () => o.disconnect();
  }, []);
  const vues: [string, string, ReactNode][] = [
    [t('accueil.e1'), t('accueil.e1t'), <><h4>{t('accueil.e1q')}</h4><div className="fake"><small>{t('accueil.prenoms')}</small>Amina Rose</div><div className="fake"><small>{t('accueil.nom')}</small>Atangana</div></>],
    [t('accueil.e2'), t('accueil.e2t'), <><h4>{t('accueil.e2q')}</h4>{[t('accueil.e2a'), t('accueil.e2b'), t('accueil.e2c'), t('accueil.e2d')].map((x, i) => <div className="tick" style={n(i)} key={x}><Oui />{x}</div>)}</>],
    [t('accueil.e3'), t('accueil.e3t'), <><h4>{t('accueil.e3q')}</h4>{([t('accueil.e3a'), t('accueil.e3b')] as const).map((x, i) => <div className="fake draw" style={{ color: '#1a279f' }} key={x}><Signature n={i as 0 | 1} /><small>{x}</small></div>)}</>],
    [t('accueil.e4'), t('accueil.e4t'), <><h4>{t('accueil.e4q')}</h4><div style={{ width: 150, margin: 'auto' }}><FauxQr /></div><div className="fake"><small>{t('accueil.e4a')}</small>{t('accueil.e4b')}</div></>],
  ];
  return (
    <div className="story">
      <ol ref={liste}>
        {vues.map(([titre, texte, vue], i) => (
          <li key={i} data-s={i} className={i === active ? 'on' : undefined}>
            <h3>{titre}</h3><p>{texte}</p>
            <div className="view in" style={couleur(i)} aria-hidden="true"><div className="pane">{vue}</div></div>
          </li>
        ))}
      </ol>
      <div>
        <div className="view fix" aria-hidden="true">
          {vues.map(([, , vue], i) => <div key={i} className={`layer${i === active ? ' on' : ''}`} style={couleur(i)}><Ndop colonnes={6} lignes={7} className="bg" /><div className="pane">{vue}</div></div>)}
        </div>
      </div>
    </div>
  );
}

function Delai() {
  const { t } = useTranslation();
  const [date, setDate] = useState(() => ilYA(12));
  const reste = date ? Math.min(DELAI_JOURS, Math.max(0, DELAI_JOURS - joursEntre(date, aujourdhui()))) : 0;
  const depasse = !!date && joursEntre(date, aujourdhui()) > DELAI_JOURS;
  return (
    <div className="b2">
      <h3>{t('accueil.jours')}</h3>
      <label htmlFor="quand">{t('accueil.date')}</label>
      <input type="date" id="quand" max={aujourdhui()} value={date} onChange={(e) => setDate(e.target.value)} />
      <p className="left">{reste}</p>
      <div className="meter"><i style={{ width: `${(reste / DELAI_JOURS) * 100}%` }} /></div>
      <p role="status">{depasse ? t('accueil.depasse') : t('accueil.reste')}</p>
    </div>
  );
}

export function Accueil() {
  const { t } = useTranslation();
  const { data: moi } = useMoi();
  const [feuille, signe] = useVu<HTMLDivElement>();
  const [eventail, ouvert] = useVu<HTMLDivElement>();
  const papiers = [[t('accueil.p1'), '#b93620'], [t('accueil.p2'), '#2a35c9'], [t('accueil.p3'), '#0a7a55']] as const;
  return (
    <main>
      <title>{`${t('accueil.titre')}, ${t('commun.mairie')}`}</title>
      <section className="hero">
        <Ndop colonnes={16} lignes={14} className="bg" />
        <Entete />
        <div className="say">
          <Drapeau className="pays" />
          <h1>{t('accueil.titre')}</h1>
          <p>{t('accueil.texte')}</p>
          <div className="cta">
            {moi && moi.role !== 'PARENT' ? <Link className="btn sun" to="/mairie">{t('mairie.espace')}</Link> : <Link className="btn sun" to="/declarer">{t('commun.declarer')}</Link>}
            {moi?.role === 'PARENT' ? <Link className="btn ghost" to="/declarations">{t('commun.espace')}</Link> : <Link className="btn ghost" to="/verification">{t('accueil.verifier')}</Link>}
          </div>
        </div>
        <div className="stage" aria-hidden="true">
          <div className="sheet"><Acte f={EXEMPLE} numero={NUMERO} dresse={ETABLI} exemple className={`write${signe ? ' draw' : ''}`} /><div ref={feuille} /></div>
          <div className="float f1"><span style={{ color: '#0a7a55', gridRow: 'span 2' }}><Oui /></span><b>{t('accueil.b1')}</b><span>{t('accueil.b1s')}</span></div>
          <div className="float f2"><span style={{ color: '#2a35c9', gridRow: 'span 2' }}><Signature n={1} /></span><b>{t('accueil.b2')}</b><span>{t('accueil.b2s')}</span></div>
          <div className="float f3"><span style={{ gridRow: 'span 2' }}><FauxQr /></span><b>{t('accueil.b3')}</b><span>{t('accueil.b3s')}</span></div>
        </div>
      </section>

      <section className="sect"><div className="wrap"><h2 className="big">{t('accueil.etapes')}</h2><Etapes /></div></section>

      <section className="wrap">
        <h2 className="big">{t('accueil.preparer')}</h2>
        <div className="bento">
          <div className="b1">
            <h3>{t('accueil.photos')}</h3><p>{t('accueil.photosT')}</p>
            <div className={`fan${ouvert ? ' go' : ''}`} ref={eventail}>
              {papiers.map(([texte, fond], i) => (
                <div key={fond}>
                  <svg viewBox="0 0 44 44" aria-hidden="true"><rect width="44" height="44" rx="12" fill={fond} />{i ? <><circle cx="22" cy="17" r="6" fill="#fff" /><path d="M10 35q12-18 24 0Z" fill="#fff" /></> : <path d="M22 12V32M12 22H32" stroke="#fff" strokeWidth="6" strokeLinecap="round" />}</svg>
                  {texte}
                </div>
              ))}
            </div>
          </div>
          <Delai />
          <div className="b3"><h3>{t('accueil.langues')}</h3><p>{t('accueil.languesT')}</p></div>
          <div className="b4"><h3>{t('accueil.parents')}</h3><p>{t('accueil.parentsT')}</p></div>
          <div className="b5"><h3>{t('accueil.guichet')}</h3><p>{t('accueil.guichetT')}</p></div>
        </div>
      </section>

      <div className="sect">
        <section className="verif sect">
          <div className="wrap">
            <div><h2 className="big">{t('accueil.verif')}</h2><FormulaireCode /></div>
            <div className="scan" aria-hidden="true"><div className="crop"><Acte f={{ ...VIDE, mnat: '', pnat: '' }} numero={NUMERO} dresse={ETABLI} /></div></div>
          </div>
        </section>
      </div>

      <section className="wrap faq">
        <h2 className="big">{t('accueil.faq')}</h2>
        <div>
          {([1, 2, 3, 4] as const).map((i) => <details name="faq" key={i} open={i === 1}><summary>{t(`accueil.q${i}`)}</summary><p>{t(`accueil.r${i}`)}</p></details>)}
        </div>
      </section>
      <div className="sect" style={{ paddingBottom: 0 }} />
      <footer className="foot">
        <div><p><b>{t('commun.mairie')}</b><br />{t('accueil.pied')}</p><Link className="btn sun" to="/declarer">{t('commun.declarer')}</Link></div>
        <Ndop colonnes={18} lignes={1} />
      </footer>
    </main>
  );
}
