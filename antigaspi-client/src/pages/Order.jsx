import { useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { api } from '../api.js';
import Page, { ErrorBox, Loading } from '../components/Page.jsx';
import { DEMANDE_REMBOURSEMENT, fmtDate, fmtPrix, fmtCreneau, MODE_PAIEMENT, STATUT_PAIEMENT, STATUT_RESERVATION } from '../lib/format.js';
import { canCancel, MESSAGE_ANNULATION } from '../lib/rules.js';
import { useAsync } from '../lib/useAsync.js';

export default function Order() {
  const { id } = useParams();
  const { state } = useLocation();
  const { data: r, loading, error, reload } = useAsync(() => api.get(`/api/reservations/${id}`), [id]);
  const [msg, setMsg] = useState('');
  const [busy, setBusy] = useState(false);
  const [motif, setMotif] = useState('');
  const [askRefund, setAskRefund] = useState(false);

  if (loading) return <Page title="Commande"><Loading /></Page>;
  if (error) return <Page title="Commande"><ErrorBox message={error} onRetry={reload} /></Page>;

  const active = r.statut === 'RESERVEE';
  const cancellable = canCancel(r, r.offre);

  const cancel = async () => {
    if (!window.confirm('Annuler cette réservation ?')) return;
    setBusy(true);
    setMsg('');
    try {
      await api.put(`/api/reservations/${r.id}/annulation`);
      await reload(true);
    } catch (e) {
      setMsg(e.message);
    }
    setBusy(false);
  };

  const requestRefund = async (e) => {
    e.preventDefault();
    setBusy(true);
    setMsg('');
    try {
      await api.post(`/api/reservations/${r.id}/remboursement`, { motif });
      setAskRefund(false);
      await reload(true);
    } catch (err) {
      setMsg(err.message);
    }
    setBusy(false);
  };

  return (
    <Page title={`Commande n° ${r.id}`} intro={r.commerce.nom} narrow>
      <p className="crumbs"><Link to="/commandes">← Mes commandes</Link></p>
      {state?.created && <p className="info" role="status">Votre panier est réservé. Présentez le code ci-dessous au commerçant.</p>}

      <section className={'ticket-card' + (active ? '' : ' is-off')} aria-label="Code de retrait">
        {active ? (
          <>
            <p className="ticket__label">Code de retrait</p>
            <p className="ticket__code" data-testid="code">{r.codeRetrait}</p>
          </>
        ) : (
          <>
            <p className="ticket__label">Statut</p>
            <p className="ticket__code">{STATUT_RESERVATION[r.statut]}</p>
          </>
        )}
      </section>

      <dl className="facts">
        <div><dt>Offre</dt><dd>{r.quantite} × {r.offre.titre}</dd></div>
        <div><dt>Retrait</dt><dd>Aujourd'hui, {fmtCreneau(r.offre)}</dd></div>
        <div><dt>Adresse</dt><dd>{r.commerce.adresse}</dd></div>
        <div><dt>Total</dt><dd>{fmtPrix(r.total)} · {MODE_PAIEMENT[r.modePaiement]} · {STATUT_PAIEMENT[r.statutPaiement]}</dd></div>
        {r.reduction > 0 && <div><dt>Code promo</dt><dd>{r.codePromo} : −{fmtPrix(r.reduction)}</dd></div>}
        {r.demandeRemboursement && r.demandeRemboursement !== 'AUCUNE' && <div><dt>Remboursement</dt><dd>{DEMANDE_REMBOURSEMENT[r.demandeRemboursement]}</dd></div>}
        <div><dt>Réservée le</dt><dd>{fmtDate(r.dateReservation)}</dd></div>
        <div><dt>Statut</dt><dd>{STATUT_RESERVATION[r.statut]}</dd></div>
      </dl>

      {r.statut === 'RETIREE' && r.demandeRemboursement === 'AUCUNE' && (
        <div className="cancel">
          {msg && <p className="alert" role="alert">{msg}</p>}
          {askRefund ? (
            <form onSubmit={requestRefund}>
              <div className="field">
                <label htmlFor="motif">Quel est le problème avec cette commande ?</label>
                <textarea id="motif" rows="3" value={motif} onChange={(e) => setMotif(e.target.value)} />
              </div>
              <button type="submit" className="btn btn--solid btn--sm" disabled={busy}>Envoyer la demande</button>{' '}
              <button type="button" className="btn btn--ghost btn--sm" onClick={() => setAskRefund(false)}>Annuler</button>
            </form>
          ) : (
            <button type="button" className="btn btn--ghost" onClick={() => setAskRefund(true)}>Demander un remboursement</button>
          )}
        </div>
      )}

      {active && (
        <div className="cancel">
          {msg && <p className="alert" role="alert">{msg}</p>}
          <button type="button" className="btn btn--ghost" onClick={cancel} disabled={busy || !cancellable}>Annuler la réservation</button>
          <p className="section__note">
            {cancellable ? MESSAGE_ANNULATION : `Le délai d'annulation est dépassé. ${MESSAGE_ANNULATION}`}
          </p>
        </div>
      )}
    </Page>
  );
}
