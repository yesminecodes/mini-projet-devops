import { useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { ErrorBox, Loading } from '../../components/Page.jsx';
import { fmtDate, fmtPrix, MODE_PAIEMENT, STATUT_PAIEMENT, STATUT_RESERVATION } from '../../lib/format.js';

const FILTRES = [['TOUTES', 'Toutes'], ['RESERVEE', 'À remettre'], ['RETIREE', 'Retirées'], ['ANNULEE', 'Annulées']];

export default function Reservations() {
  const { reservations } = useOutletContext();
  const [filtre, setFiltre] = useState('RESERVEE');

  const list = (reservations.data || []).filter((r) => filtre === 'TOUTES' || r.statut === filtre);

  return (
    <>
      <div className="page__head">
        <div>
          <h1 className="page__title">Réservations</h1>
          <p className="page__intro">La liste se met à jour toute seule.</p>
        </div>
      </div>
      <div className="chips" role="group" aria-label="Filtrer les réservations">
        {FILTRES.map(([v, label]) => (
          <button key={v} type="button" className={'chip' + (filtre === v ? ' is-active' : '')} aria-pressed={filtre === v} onClick={() => setFiltre(v)}>{label}</button>
        ))}
      </div>
      {reservations.loading && <Loading />}
      {reservations.error && <ErrorBox message={reservations.error} onRetry={reservations.reload} />}
      {reservations.data && (list.length ? (
        <ul className="list">
          {list.map((r) => (
            <li key={r.id} className="list__item">
              <div>
                <p className="list__title">{r.quantite} × {r.offre.titre}</p>
                <p className="section__note">
                  {r.client?.prenom} {r.client?.nom}{r.client?.telephone && ` · ${r.client.telephone}`} · {fmtDate(r.dateReservation)}
                </p>
                <p className="section__note">{fmtPrix(r.total)} · {MODE_PAIEMENT[r.modePaiement]} · {STATUT_PAIEMENT[r.statutPaiement]} · code {r.codeRetrait}</p>
              </div>
              <span className={'badge badge--' + r.statut.toLowerCase()}>{STATUT_RESERVATION[r.statut]}</span>
            </li>
          ))}
        </ul>
      ) : <div className="empty"><p>Aucune réservation dans cette catégorie.</p></div>)}
    </>
  );
}
