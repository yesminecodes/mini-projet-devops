import { Link } from 'react-router-dom';
import { api } from '../api.js';
import OfferTag from '../components/OfferTag.jsx';
import Page, { ErrorBox, Loading } from '../components/Page.jsx';
import Stars from '../components/Stars.jsx';
import { useAsync } from '../lib/useAsync.js';

export default function Favorites() {
  const { data, loading, error, reload } = useAsync(() => api.get('/api/favoris'), []);

  const remove = async (id) => {
    await api.del(`/api/favoris/${id}`);
    reload(true);
  };

  return (
    <Page title="Mes commerces favoris" intro="Retrouvez vite leurs offres du soir.">
      {loading && <Loading />}
      {error && <ErrorBox message={error} onRetry={reload} />}
      {data && (data.length ? (
        <div className="favs">
          {data.map((c) => (
            <section key={c.id} className="fav">
              <div className="fav__head">
                <div>
                  <h2>{c.nom}</h2>
                  <p className="section__note">
                    {c.adresse}{c.noteMoyenne != null && <> · <Stars value={c.noteMoyenne} /> {c.noteMoyenne.toLocaleString('fr-FR')}</>}
                  </p>
                </div>
                <button type="button" className="btn btn--ghost btn--sm" onClick={() => remove(c.id)}>Retirer des favoris</button>
              </div>
              {c.offres.length ? (
                <div className="offers">{c.offres.map((o) => <OfferTag key={o.id} offer={o} linked />)}</div>
              ) : (
                <p className="section__note">Pas d'offre disponible pour le moment.</p>
              )}
            </section>
          ))}
        </div>
      ) : (
        <div className="empty">
          <p>Vous n'avez pas encore de favori. Ouvrez une offre et touchez « Ajouter aux favoris ».</p>
          <Link to="/offres" className="btn btn--solid">Voir les offres du soir</Link>
        </div>
      ))}
    </Page>
  );
}
