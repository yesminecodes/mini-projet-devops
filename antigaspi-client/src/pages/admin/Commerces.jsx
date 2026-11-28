import { useState } from 'react';
import { api } from '../../api.js';
import { STATUT_COMMERCE } from '../../lib/format.js';
import { useAsync } from '../../lib/useAsync.js';
import AdminPage, { useAction } from './AdminPage.jsx';

export default function Commerces() {
  const st = useAsync(() => api.get('/api/admin/commerces'), []);
  const [msg, setMsg] = useState('');
  const act = useAction(setMsg, st.reload);
  const set = (c, statut, ok) => act(() => api.put(`/api/admin/commerces/${c.id}/statut`, { statut }), ok);
  return (
    <AdminPage title="Commerces" intro="Validez les nouveaux commerces et suspendez ceux qui ne respectent pas les règles." state={st}>
      {msg && <p className="info" role="status">{msg}</p>}
      <ul className="list">
        {(st.data || []).map((c) => (
          <li key={c.id} className="list__item">
            <div>
              <p className="list__title">{c.nom} <span className="badge">{STATUT_COMMERCE[c.statut]}</span></p>
              <p className="section__note">{c.adresse} · {c.proprietaire} · {c.email}</p>
            </div>
            <div className="list__side">
              {c.statut !== 'VALIDE' && <button type="button" className="btn btn--solid btn--sm" onClick={() => set(c, 'VALIDE', `${c.nom} est validé.`)}>Valider</button>}
              {c.statut !== 'SUSPENDU' && <button type="button" className="btn btn--ghost btn--sm" onClick={() => window.confirm(`Suspendre ${c.nom} ? Ses offres ne seront plus visibles.`) && set(c, 'SUSPENDU', `${c.nom} est suspendu.`)}>Suspendre</button>}
            </div>
          </li>
        ))}
      </ul>
    </AdminPage>
  );
}
