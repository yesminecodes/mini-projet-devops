import { useState } from 'react';
import { api } from '../../api.js';
import { fmtDate, fmtPrix } from '../../lib/format.js';
import { useAsync } from '../../lib/useAsync.js';
import AdminPage, { useAction } from './AdminPage.jsx';

export default function Payouts() {
  const st = useAsync(() => api.get('/api/admin/reversements'), []);
  const [msg, setMsg] = useState('');
  const act = useAction(setMsg, st.reload);
  const d = st.data;
  return (
    <AdminPage title="Reversements" intro={d ? `Commission de la plateforme : ${d.commissionPct} %.` : ''} state={st}>
      {msg && <p className="info" role="status">{msg}</p>}
      <h2 className="h3">À reverser</h2>
      {!d?.commerces.length && <p className="section__note">Rien à reverser pour le moment.</p>}
      <ul className="list">
        {(d?.commerces || []).map((c) => (
          <li key={c.commerceId} className="list__item">
            <div>
              <p className="list__title">{c.nom} · {fmtPrix(c.net)}</p>
              <p className="section__note">{c.nbCommandes} commande(s) · ventes {fmtPrix(c.brut)} − commission {fmtPrix(c.commission)}</p>
            </div>
            <button type="button" className="btn btn--solid btn--sm" onClick={() => act(() => api.post('/api/admin/reversements', { commerceId: c.commerceId }), `Reversement enregistré pour ${c.nom}.`)}>Enregistrer le reversement</button>
          </li>
        ))}
      </ul>
      <h2 className="h3" style={{ marginTop: '2rem' }}>Historique</h2>
      {!d?.historique.length && <p className="section__note">Aucun reversement.</p>}
      <ul className="list">
        {(d?.historique || []).map((v) => (
          <li key={v.id} className="list__item"><span>{v.commerce} · {fmtDate(v.date)} · {v.nbCommandes} commande(s)</span><strong>{fmtPrix(v.montant)}</strong></li>
        ))}
      </ul>
    </AdminPage>
  );
}
