import { Link } from 'react-router-dom';
import { api } from '../../api.js';
import { fmtNombre, fmtPrix } from '../../lib/format.js';
import { useAsync } from '../../lib/useAsync.js';
import AdminPage from './AdminPage.jsx';

export default function Dashboard() {
  const st = useAsync(() => api.get('/api/admin/stats'), []);
  const s = st.data;
  return (
    <AdminPage title="Administration" intro="Vue d'ensemble de la plateforme." state={st}>
      {s && (
        <>
          <section className="stats" aria-label="Activité">
            <div className="stat"><strong>{s.utilisateurs}</strong><span>comptes ({s.clients} clients, {s.commercants} commerçants)</span></div>
            <div className="stat"><strong>{s.commercesValides}</strong><span>commerces en ligne</span></div>
            <div className="stat"><strong>{s.reservations}</strong><span>réservations</span></div>
            <div className="stat"><strong>{fmtPrix(s.chiffreAffaires)}</strong><span>de ventes retirées</span></div>
            <div className="stat"><strong>{fmtPrix(s.commissions)}</strong><span>de commissions</span></div>
          </section>
          <h2 className="h3">Impact*</h2>
          <section className="stats" aria-label="Impact">
            <div className="stat"><strong>{s.repasSauves}</strong><span>repas sauvés</span></div>
            <div className="stat"><strong>{fmtNombre(s.kgSauves)} kg</strong><span>de nourriture</span></div>
            <div className="stat"><strong>{fmtNombre(s.co2Evite)} kg</strong><span>de CO₂e évités</span></div>
            <div className="stat"><strong>{fmtPrix(s.economiesClients)}</strong><span>économisés par les clients</span></div>
          </section>
          <p className="section__note">* Estimations : 0,4 kg et 2,5 kg de CO₂e par repas sauvé.</p>
          <h2 className="h3">À traiter</h2>
          <ul className="list">
            <li className="list__item"><span>{s.commercesEnAttente} commerce(s) en attente de validation</span><Link className="btn btn--ghost btn--sm" to="/admin/commerces">Ouvrir</Link></li>
            <li className="list__item"><span>{s.avisSignales} avis signalé(s)</span><Link className="btn btn--ghost btn--sm" to="/admin/avis">Ouvrir</Link></li>
            <li className="list__item"><span>{s.remboursementsEnAttente} demande(s) de remboursement</span><Link className="btn btn--ghost btn--sm" to="/admin/remboursements">Ouvrir</Link></li>
          </ul>
        </>
      )}
    </AdminPage>
  );
}
