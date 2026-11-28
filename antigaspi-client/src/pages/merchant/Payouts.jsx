import { api } from '../../api.js';
import { ErrorBox, Loading } from '../../components/Page.jsx';
import { fmtDate, fmtPrix } from '../../lib/format.js';
import { useAsync } from '../../lib/useAsync.js';

export default function Payouts() {
  const st = useAsync(() => api.get('/api/commercant/reversements'), []);
  if (st.loading) return <Loading />;
  if (st.error) return <ErrorBox message={st.error} onRetry={st.reload} />;
  const d = st.data;
  const a = d.aReverser;
  const n = a.nbCommandes;
  return (
    <>
      <div className="page__head">
        <div>
          <h1 className="page__title">Reversements</h1>
          <p className="page__intro">
            La plateforme prélève une commission de {d.commissionPct} % sur le prix des paniers retirés et payés.
            Votre revenu net = ventes − commission.
          </p>
        </div>
      </div>
      <section className="stats" aria-label="Revenus">
        <div className="stat">
          <strong>{fmtPrix(a.brut)}</strong>
          <span>Ventes ({n} commande{n > 1 ? 's' : ''})</span>
        </div>
        <div className="stat">
          <strong>− {fmtPrix(a.commission)}</strong>
          <span>Commission de la plateforme ({d.commissionPct} %)</span>
        </div>
        <div className="stat">
          <strong>{fmtPrix(a.net)}</strong>
          <span>Votre revenu net</span>
        </div>
      </section>
      <p className="section__note">
        Les paiements en ligne sont reversés après validation par l'administrateur.
      </p>
      <h2 className="h3" style={{ marginTop: '2rem' }}>Historique</h2>
      {d.historique.length ? (
        <ul className="list">
          {d.historique.map((v) => (
            <li key={v.id} className="list__item">
              <span>{fmtDate(v.date)} · {v.nbCommandes} commande(s)</span>
              <strong>{fmtPrix(v.montant)}</strong>
            </li>
          ))}
        </ul>
      ) : <p className="section__note">Aucun reversement pour le moment.</p>}
    </>
  );
}