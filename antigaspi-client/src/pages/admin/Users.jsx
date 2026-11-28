import { useState } from 'react';
import { api } from '../../api.js';
import { fmtDate, ROLES } from '../../lib/format.js';
import { useAsync } from '../../lib/useAsync.js';
import AdminPage, { useAction } from './AdminPage.jsx';

export default function Users() {
  const st = useAsync(() => api.get('/api/admin/utilisateurs'), []);
  const [msg, setMsg] = useState('');
  const act = useAction(setMsg, st.reload);
  const toggle = (u) => act(() => api.put(`/api/admin/utilisateurs/${u.id}/statut`, { actif: !u.actif }), u.actif ? `${u.prenom} ${u.nom} est suspendu.` : `${u.prenom} ${u.nom} est réactivé.`);
  return (
    <AdminPage title="Utilisateurs" intro="Un compte suspendu ne peut plus se connecter." state={st}>
      {msg && <p className="info" role="status">{msg}</p>}
      <ul className="list">
        {(st.data || []).map((u) => (
          <li key={u.id} className="list__item">
            <div>
              <p className="list__title">{u.prenom} {u.nom} <span className="badge">{ROLES[u.role]}</span> {!u.actif && <span className="badge badge--annulee">Suspendu</span>}</p>
              <p className="section__note">{u.email}{u.commerce ? ` · ${u.commerce}` : ''}{u.dateInscription ? ` · inscrit le ${fmtDate(u.dateInscription)}` : ''}</p>
            </div>
            {u.role !== 'ADMIN' && (
              <button type="button" className="btn btn--ghost btn--sm" onClick={() => toggle(u)}>{u.actif ? 'Suspendre' : 'Réactiver'}</button>
            )}
          </li>
        ))}
      </ul>
    </AdminPage>
  );
}
