import { useState } from 'react';
import { api } from '../../api.js';
import Field from '../../components/Field.jsx';
import { useAsync } from '../../lib/useAsync.js';
import AdminPage, { useAction } from './AdminPage.jsx';

export default function Settings() {
  const params = useAsync(() => api.get('/api/admin/parametres'), []);
  const cats = useAsync(() => api.get('/api/admin/categories'), []);
  const promos = useAsync(() => api.get('/api/admin/promotions'), []);
  const [msg, setMsg] = useState('');
  const [pct, setPct] = useState(null);
  const [cat, setCat] = useState('');
  const [promo, setPromo] = useState({ code: '', pourcentage: '10', dateFin: '', maxUtilisations: '' });
  const reloadAll = (s) => { params.reload(s); cats.reload(s); promos.reload(s); };
  const act = useAction(setMsg, reloadAll);
  const state = { loading: params.loading || cats.loading || promos.loading, error: params.error || cats.error || promos.error, reload: reloadAll };
  const setP = (e) => setPromo((p) => ({ ...p, [e.target.name]: e.target.value }));

  return (
    <AdminPage title="Paramètres" intro="Commission, catégories de commerces et codes promotionnels." state={state}>
      {msg && <p className="info" role="status">{msg}</p>}
      <div className="two">
        <section>
          <h2 className="h3">Commission</h2>
          <form onSubmit={(e) => { e.preventDefault(); act(() => api.put('/api/admin/parametres', { commissionPct: Number(pct ?? params.data?.commissionPct) }), 'Commission enregistrée (appliquée aux nouvelles réservations).'); }}>
            <Field id="commissionPct" label="Commission (%)" type="number" min="0" max="50" step="0.5" value={pct ?? params.data?.commissionPct ?? ''} onChange={(e) => setPct(e.target.value)} />
            <button className="btn btn--solid btn--sm" type="submit">Enregistrer</button>
          </form>

          <h2 className="h3" style={{ marginTop: '2rem' }}>Catégories</h2>
          <form onSubmit={(e) => { e.preventDefault(); act(() => api.post('/api/admin/categories', { nom: cat }), 'Catégorie ajoutée.').then(() => setCat('')); }}>
            <Field id="nomCategorie" label="Nouvelle catégorie" value={cat} onChange={(e) => setCat(e.target.value)} />
            <button className="btn btn--solid btn--sm" type="submit">Ajouter</button>
          </form>
          <ul className="list">
            {(cats.data || []).map((c) => (
              <li key={c.id} className="list__item">
                <span>{c.nom} {!c.actif && <span className="badge badge--annulee">Désactivée</span>}</span>
                <button type="button" className="btn btn--ghost btn--sm" onClick={() => act(() => api.put(`/api/admin/categories/${c.id}`, { actif: !c.actif }), c.actif ? 'Catégorie désactivée.' : 'Catégorie réactivée.')}>{c.actif ? 'Désactiver' : 'Réactiver'}</button>
              </li>
            ))}
          </ul>
        </section>

        <section>
          <h2 className="h3">Codes promotionnels</h2>
          <form onSubmit={(e) => { e.preventDefault(); act(() => api.post('/api/admin/promotions', { ...promo, pourcentage: Number(promo.pourcentage) }), 'Code créé.'); }}>
            <Field id="code" label="Code" value={promo.code} onChange={setP} />
            <Field id="pourcentage" label="Réduction (%)" type="number" min="1" max="70" value={promo.pourcentage} onChange={setP} />
            <Field id="dateFin" label="Valable jusqu'au (facultatif)" type="date" value={promo.dateFin} onChange={setP} />
            <Field id="maxUtilisations" label="Utilisations maximum (facultatif)" type="number" min="1" value={promo.maxUtilisations} onChange={setP} />
            <button className="btn btn--solid btn--sm" type="submit">Créer le code</button>
          </form>
          <ul className="list">
            {(promos.data || []).map((p) => (
              <li key={p.id} className="list__item">
                <div>
                  <p className="list__title">{p.code} · −{p.pourcentage} % {!p.actif && <span className="badge badge--annulee">Inactif</span>}</p>
                  <p className="section__note">{p.utilisations}{p.maxUtilisations != null ? ` / ${p.maxUtilisations}` : ''} utilisation(s){p.dateFin ? ` · jusqu'au ${p.dateFin}` : ''}</p>
                </div>
                <button type="button" className="btn btn--ghost btn--sm" onClick={() => act(() => api.put(`/api/admin/promotions/${p.id}`, { actif: !p.actif }), p.actif ? 'Code désactivé.' : 'Code réactivé.')}>{p.actif ? 'Désactiver' : 'Réactiver'}</button>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </AdminPage>
  );
}
