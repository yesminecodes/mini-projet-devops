import { useState } from 'react';
import { api } from '../../api.js';
import Stars from '../../components/Stars.jsx';
import { fmtDate } from '../../lib/format.js';
import { useAsync } from '../../lib/useAsync.js';
import AdminPage, { useAction } from './AdminPage.jsx';

export default function Reviews() {
  const [all, setAll] = useState(false);
  const st = useAsync(() => api.get(`/api/admin/avis${all ? '' : '?signale=true'}`), [all]);
  const [msg, setMsg] = useState('');
  const act = useAction(setMsg, st.reload);
  return (
    <AdminPage
      title="Avis"
      intro="Conservez ou supprimez les avis signalés."
      state={st}
      actions={<button type="button" className="btn btn--ghost btn--sm" aria-pressed={all} onClick={() => setAll((a) => !a)}>{all ? 'Voir les signalés' : 'Voir tous les avis'}</button>}
    >
      {msg && <p className="info" role="status">{msg}</p>}
      {!st.data?.length && <p className="section__note">Aucun avis à modérer.</p>}
      <ul className="list">
        {(st.data || []).map((a) => (
          <li key={a.id} className="list__item">
            <div>
              <p className="list__title">{a.commerce.nom} · <Stars value={a.note} /> {a.signale && <span className="badge">Signalé</span>}</p>
              <p>{a.commentaire || <em>Sans commentaire</em>}</p>
              <p className="section__note">{a.auteur} · {fmtDate(a.date)}</p>
            </div>
            <div className="list__side">
              {a.signale && <button type="button" className="btn btn--ghost btn--sm" onClick={() => act(() => api.put(`/api/admin/avis/${a.id}/ignorer`), 'Avis conservé.')}>Conserver</button>}
              <button type="button" className="btn btn--ghost btn--sm" onClick={() => window.confirm('Supprimer définitivement cet avis ?') && act(() => api.del(`/api/admin/avis/${a.id}`), 'Avis supprimé.')}>Supprimer</button>
            </div>
          </li>
        ))}
      </ul>
    </AdminPage>
  );
}
