import { lazy, Suspense, useMemo, useState } from 'react';
import { api } from '../api.js';
import { REGIMES } from '../data/offers.js';
import { CENTER, distanceKm } from '../lib/format.js';
import { useAsync } from '../lib/useAsync.js';
import { useCategories } from '../lib/useCategories.js';
import OfferTag from './OfferTag.jsx';
import { ErrorBox, Loading } from './Page.jsx';

const OffersMap = lazy(() => import('./OffersMap.jsx'));
/*lazy et Suspense permettent de charger la carte seulement quand on en a besoin : la bibliothèque Leaflet, assez lourde, n'est téléchargée que si on clique sur « Carte »*/

const HORAIRES = [
  { value: 'tous', label: 'Tous les horaires', test: () => true },
  { value: 'avant18', label: 'Avant 18 h', test: (o) => o.debut < '18:00' },
  { value: '18-20', label: 'Entre 18 h et 20 h', test: (o) => o.debut >= '18:00' && o.debut < '20:00' },
  { value: 'apres20', label: 'Après 20 h', test: (o) => o.debut >= '20:00' },
];
const TRIS = {
  distance: (a, b) => a.km - b.km,
  prix: (a, b) => a.offer.prixReduit - b.offer.prixReduit,
  reduction: (a, b) => b.offer.prixReduit / b.offer.prixInitial - a.offer.prixReduit / a.offer.prixInitial,
};
const DEFAULTS = { query: '', category: 'Tous', regime: 'Tous', horaire: 'tous', prixMax: 30, distMax: 10, tri: 'distance' };

export default function OffersExplorer() {
  const { data, error, loading, reload } = useAsync(() => api.get('/api/offres'), []);
  const categories = useCategories();
  const [f, setF] = useState(DEFAULTS);
  const [view, setView] = useState('liste');
  const [position, setPosition] = useState(null);
  const [geoMsg, setGeoMsg] = useState('');
  const [selectedId, setSelectedId] = useState(null);

  const set = (name) => (e) => setF((s) => ({ ...s, [name]: e.target.value }));
  /*copie les filtres actuels (...s)*/
  const origin = position || CENTER;
  /*Les distances sont calculées depuis la position de l'utilisateur s'il l'a donnée, sinon depuis le centre de Nabeul.*/
  const results = useMemo(() => {
    const q = f.query.trim().toLowerCase();
    const horaire = HORAIRES.find((h) => h.value === f.horaire);
    return (data || [])
      .map((offer) => ({ offer, km: distanceKm(origin, offer.commerce) }))
      .filter(({ offer, km }) =>
        (f.category === 'Tous' || offer.categorie === f.category) &&
        (f.regime === 'Tous' || offer.regime.includes(f.regime)) &&
        offer.prixReduit <= Number(f.prixMax) &&
        km <= Number(f.distMax) &&
        horaire.test(offer) &&
        (!q || `${offer.titre} ${offer.commerce.nom} ${offer.categorie}`.toLowerCase().includes(q)))
      .sort(TRIS[f.tri]);
  }, [data, f, origin.lat, origin.lng]); 

  const locate = () => {
    if (!navigator.geolocation) return setGeoMsg("La localisation n'est pas disponible sur cet appareil.");
    setGeoMsg('Recherche de votre position…');
    navigator.geolocation.getCurrentPosition(
      (p) => {
        setPosition({ lat: p.coords.latitude, lng: p.coords.longitude });
        setGeoMsg('Distances calculées depuis votre position.');
      },
      () => setGeoMsg('Position refusée : les distances sont calculées depuis le centre de Nabeul.'),
      { timeout: 8000 }
    );
  };

  const reset = () => setF(DEFAULTS);
  const filtered = JSON.stringify(f) !== JSON.stringify(DEFAULTS);
  const selected = results.find((r) => r.offer.id === selectedId);

  return (
    <>
      <div className="filters">
        <div className="filters__row">
          <label className="filters__search">
            <span className="sr-only">Rechercher une offre</span>
            <input type="search" placeholder="Rechercher un commerce ou un produit" value={f.query} onChange={set('query')} />
          </label>
          <div className="seg" role="group" aria-label="Mode d'affichage">
            {[['liste', 'Liste'], ['carte', 'Carte']].map(([v, label]) => (
              <button key={v} type="button" className={view === v ? 'is-active' : ''} aria-pressed={view === v} onClick={() => setView(v)}>
                {label}
              </button>
            ))}
          </div>
        </div>

        <div className="chips" role="group" aria-label="Filtrer par type de commerce">
          {['Tous', ...categories].map((c) => (
            <button key={c} type="button" className={'chip' + (f.category === c ? ' is-active' : '')} aria-pressed={f.category === c} onClick={() => setF((s) => ({ ...s, category: c }))}>
              {c}
            </button>
          ))}
        </div>

        <div className="filters__grid">
          <label className="select">
            <span>Régime</span>
            <select value={f.regime} onChange={set('regime')}>
              {['Tous', ...REGIMES].map((r) => <option key={r}>{r}</option>)}
            </select>
          </label>
          <label className="select">
            <span>Horaire de retrait</span>
            <select value={f.horaire} onChange={set('horaire')}>
              {HORAIRES.map((h) => <option key={h.value} value={h.value}>{h.label}</option>)}
            </select>
          </label>
          <label className="range">
            <span>Prix maximum : <strong>{f.prixMax} DT</strong></span>
            <input type="range" min="2" max="30" step="1" value={f.prixMax} onChange={set('prixMax')} />
          </label>
          <label className="range">
            <span>Distance maximum : <strong>{f.distMax} km</strong></span>
            <input type="range" min="1" max="10" step="1" value={f.distMax} onChange={set('distMax')} />
          </label>
          <label className="select">
            <span>Trier par</span>
            <select value={f.tri} onChange={set('tri')}>
              <option value="distance">Distance</option>
              <option value="prix">Prix</option>
              <option value="reduction">Plus grosse réduction</option>
            </select>
          </label>
        </div>

        <div className="filters__foot">
          <button type="button" className="btn btn--ghost btn--sm" onClick={locate}>Utiliser ma position</button>
          {filtered && <button type="button" className="btn btn--ghost btn--sm" onClick={reset}>Effacer les filtres</button>}
          <span className="section__note" role="status">
            {geoMsg || (loading ? '' : `${results.length} offre${results.length > 1 ? 's' : ''} · distances depuis le centre de Nabeul`)}
          </span>
        </div>
      </div>

      {loading && <Loading label="Chargement des offres…" />}
      {error && <ErrorBox message={error} onRetry={reload} />}

      {!loading && !error && (results.length ? (
        view === 'liste' ? (
          <div className="offers">
            {results.map(({ offer, km }) => <OfferTag key={offer.id} offer={offer} distance={km} linked />)}
          </div>
        ) : (
          <div className="mapview">
            <Suspense fallback={<Loading label="Chargement de la carte…" />}>
              <OffersMap offers={results.map((r) => r.offer)} position={position} selectedId={selectedId} onSelect={setSelectedId} />
            </Suspense>
            <div className="mapview__side">
              {selected ? (
                <OfferTag offer={selected.offer} distance={selected.km} linked selected />
              ) : (
                <p className="section__note">Touchez un repère pour voir l'offre.</p>
              )}
            </div>
          </div>
        )
      ) : (
        <div className="empty">
          <p>Aucune offre ne correspond à votre recherche.</p>
          <button type="button" className="btn btn--ghost" onClick={reset}>Effacer les filtres</button>
        </div>
      ))}
    </>
  );
}
