import { useState } from 'react';
import { api } from '../../api.js';
import { DEMANDE_REMBOURSEMENT, fmtDate, fmtPrix } from '../../lib/format.js';
import { useAsync } from '../../lib/useAsync.js';
import AdminPage, { useAction } from './AdminPage.jsx';

export default function Refunds() {
  const st = useAsync(() => api.get('/api/admin/remboursements'), []);
  const [msg, setMsg] = useState('');
  const act = useAction(setMsg, st.reload);
  /*useAction (défini dans AdminPage.jsx) renvoie une fonction act(fonction, messageDeSucces). Elle fait toujours la même chose :*/
  const decide = (r, decision) => act(() => api.put(`/api/admin/remboursements/${r.id}`, { decision }), decision === 'ACCEPTEE' ? 'Remboursement accepté.' : 'Demande refusée.');
  return (
    <AdminPage title="Remboursements" intro="Une commande remboursée n'est pas reversée au commerçant." state={st}>
      {msg && <p className="info" role="status">{msg}</p>}
      {!st.data?.length && <p className="section__note">Aucune demande.</p>}
      <ul className="list">
        {(st.data || []).map((r) => (
          <li key={r.id} className="list__item">
            <div>
              <p className="list__title">{r.quantite} × {r.offre.titre} · {fmtPrix(r.total)} <span className="badge">{DEMANDE_REMBOURSEMENT[r.demandeRemboursement]}</span></p>
              <p className="section__note">{r.commerce.nom} · {r.client?.prenom} {r.client?.nom} · {fmtDate(r.dateReservation)}</p>
              {r.motifRemboursement && <p>« {r.motifRemboursement} »</p>}
            </div>
            {r.demandeRemboursement === 'EN_ATTENTE' && (
              <div className="list__side">
                <button type="button" className="btn btn--solid btn--sm" onClick={() => decide(r, 'ACCEPTEE')}>Rembourser</button>
                <button type="button" className="btn btn--ghost btn--sm" onClick={() => decide(r, 'REFUSEE')}>Refuser</button>
              </div>
            )}
          </li>
        ))}
      </ul>
    </AdminPage>
  );
}
