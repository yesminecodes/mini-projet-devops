import { Link } from 'react-router-dom';
import { api } from '../api.js';
import Page, { ErrorBox, Loading } from '../components/Page.jsx';
import { DEMANDE_REMBOURSEMENT, CO2_PAR_REPAS_KG, fmtDate, fmtNombre, fmtPrix, STATUT_RESERVATION } from '../lib/format.js';
import { useAsync } from '../lib/useAsync.js';

export default function Orders() {
  const { data, loading, error, reload } = useAsync(() => api.get('/api/reservations/me'), []);

  const retirees = (data || []).filter((r) => r.statut === 'RETIREE');
  const repas = retirees.reduce((s, r) => s + r.quantite, 0);
  const economie = retirees.reduce((s, r) => s + (r.prixInitialUnitaire - r.prixUnitaire) * r.quantite, 0);
  const enCours = (data || []).filter((r) => r.statut === 'RESERVEE').reduce((s, r) => s + r.quantite, 0);

  return (
    <Page title="Mes commandes" intro="Retrouvez vos réservations et l'impact de vos repas sauvés.">
      {loading && <Loading />}
      {error && <ErrorBox message={error} onRetry={reload} />}
      {data && (
        <>
          <section className="stats" aria-label="Mon impact">
            <div className="stat"><strong>{repas}</strong><span>repas sauvés</span></div>
            <div className="stat"><strong>{fmtPrix(economie)}</strong><span>économisés</span></div>
            <div className="stat"><strong>{fmtNombre(repas * CO2_PAR_REPAS_KG)} kg</strong><span>de CO₂ évités*</span></div>
            <div className="stat"><strong>{enCours}</strong><span>à retirer</span></div>
          </section>
          <p className="section__note">* Estimation : {fmtNombre(CO2_PAR_REPAS_KG)} kg de CO₂ par repas sauvé. Seules les commandes retirées sont comptées.</p>

          {data.length ? (
            <ul className="list">
              {data.map((r) => (
                <li key={r.id} className="list__item">
                  <div>
                    <p className="list__title">{r.quantite} × {r.offre.titre}</p>
                    <p className="section__note">{r.commerce.nom} · {fmtDate(r.dateReservation)} · {fmtPrix(r.total)}</p>
                  </div>
                  <div className="list__side">
                    <span className={'badge badge--' + r.statut.toLowerCase()}>{STATUT_RESERVATION[r.statut]}</span>
                    {r.demandeRemboursement && r.demandeRemboursement !== 'AUCUNE' && <span className="badge">{DEMANDE_REMBOURSEMENT[r.demandeRemboursement]}</span>}
                    <Link to={`/commandes/${r.id}`} className="btn btn--ghost btn--sm">{r.statut === 'RESERVEE' ? 'Voir le code' : 'Détails'}</Link>
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            <div className="empty">
              <p>Vous n'avez pas encore de commande.</p>
              <Link to="/offres" className="btn btn--solid">Voir les offres du soir</Link>
            </div>
          )}
        </>
      )}
    </Page>
  );
}
