import { Link } from 'react-router-dom';
import { fmtCreneau, fmtKm, reduction } from '../lib/format.js';

export default function OfferTag({ offer, distance, tilt = 0, delay = 0, large = false, linked = false, selected = false }) {
  const pct = reduction(offer);

  return (
    <article
      className={'tag' + (large ? ' tag--lg' : '') + (selected ? ' is-selected' : '')}
      style={{ '--tilt': `${tilt}deg`, '--delay': `${delay}ms` }}
    >
      <div className="tag__strip">
        <span>Retrait {fmtCreneau(offer)}</span>
        {distance != null && <span>{fmtKm(distance)}</span>}
      </div>
      {offer.photo && <img className="tag__photo" src={offer.photo} alt="" loading="lazy" />}
      <div className="tag__body">
        <p className="tag__shop">
          {offer.commerce.nom}
          {offer.commerce.noteMoyenne != null && <span className="tag__rating"> · ★ {offer.commerce.noteMoyenne.toLocaleString('fr-FR')}</span>}
        </p>
        <h3 className="tag__title">{offer.titre}</h3>
        <p className="tag__meta">{offer.regime.join(', ')}</p>
        <div className="tag__price">
          <s>
            <span className="sr-only">Prix initial </span>
            {offer.prixInitial} DT
          </s>
          <strong>
            <span className="sr-only">Prix réduit </span>
            {offer.prixReduit} DT
          </strong>
        </div>
        <span className="tag__sticker" aria-label={`${pct} pour cent de réduction`}>
          -{pct} %
        </span>
      </div>
      <div className="tag__foot">
        <span className="tag__left">{offer.restant > 1 ? `Plus que ${offer.restant}` : 'Dernier disponible'}</span>
        {linked && (
          <Link to={`/offres/${offer.id}`} className="btn btn--solid btn--sm">
            Voir l'offre
          </Link>
        )}
      </div>
    </article>
  );
}
