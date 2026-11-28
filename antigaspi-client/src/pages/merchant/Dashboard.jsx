import { useState } from 'react';
import { Link, useOutletContext } from 'react-router-dom';
import { api } from '../../api.js';
import { ErrorBox, Loading } from '../../components/Page.jsx';
import Stars from '../../components/Stars.jsx';
import { fmtDate, fmtNombre, fmtPrix, KG_PAR_PANIER, STATUT_RESERVATION } from '../../lib/format.js';
import { useAsync } from '../../lib/useAsync.js';

export default function Dashboard() {
  const { reservations } = useOutletContext();
  const commerce = useAsync(() => api.get('/api/commercant/commerce'), []);
  const stats = useAsync(() => api.get('/api/commercant/stats'), [reservations.data]);
  const avis = useAsync(() => api.get('/api/commercant/avis'), []);
  const [avisMsg, setAvisMsg] = useState('');
  const report = async (a) => {
    try {
      await api.post(`/api/commercant/avis/${a.id}/signalement`);
      setAvisMsg('Avis signalé : un administrateur va l\'examiner.');
      avis.reload(true);
    } catch (e) {
      setAvisMsg(e.message);
    }
  };

  if (commerce.loading || stats.loading) return <Loading />;
  if (commerce.error || stats.error) return <ErrorBox message={commerce.error || stats.error} onRetry={() => { commerce.reload(); stats.reload(); }} />;
  const s = stats.data;
  const recent = (reservations.data || []).slice(0, 5);

  return (
    <>
      <div className="page__head">
        <div>
          <h1 className="page__title">{commerce.data.nom}</h1>
          <p className="page__intro">{commerce.data.adresse}</p>
        </div>
        <Link to="/commercant/offres" className="btn btn--solid">Publier une offre</Link>
      </div>

      <section className="stats" aria-label="Statistiques">
        <div className="stat"><strong>{s.paniersVendus}</strong><span>paniers vendus</span></div>
        <div className="stat"><strong>{fmtPrix(s.revenus)}</strong><span>de revenus encaissés</span></div>
        <div className="stat"><strong>{fmtNombre(s.paniersVendus * KG_PAR_PANIER)} kg</strong><span>sauvés du gaspillage*</span></div>
        <div className="stat"><strong>{s.enAttente}</strong><span>à remettre ({fmtPrix(s.montantEnAttente)})</span></div>
      </section>
      <p className="section__note">* Estimation de {fmtNombre(KG_PAR_PANIER)} kg par panier retiré. {s.offresActives} offre{s.offresActives > 1 ? 's' : ''} en ligne · {s.annulees} réservation{s.annulees > 1 ? 's' : ''} annulée{s.annulees > 1 ? 's' : ''}.</p>

      <div className="two">
        <section>
          <h2 className="h3">Dernières réservations</h2>
          {recent.length ? (
            <ul className="list">
              {recent.map((r) => (
                <li key={r.id} className="list__item">
                  <div>
                    <p className="list__title">{r.quantite} × {r.offre.titre}</p>
                    <p className="section__note">{r.client?.prenom} {r.client?.nom} · {fmtDate(r.dateReservation)}</p>
                  </div>
                  <span className={'badge badge--' + r.statut.toLowerCase()}>{STATUT_RESERVATION[r.statut]}</span>
                </li>
              ))}
            </ul>
          ) : <p className="section__note">Aucune réservation pour le moment.</p>}
          <Link to="/commercant/reservations" className="btn btn--ghost btn--sm">Toutes les réservations</Link>
        </section>

        <section>
          <h2 className="h3">Avis clients {commerce.data.noteMoyenne != null && <span className="section__note">· {commerce.data.noteMoyenne.toLocaleString('fr-FR')} / 5 ({commerce.data.nbAvis})</span>}</h2>
          {avis.data?.length ? (
            <ul className="reviews__list">
              {avis.data.slice(0, 5).map((a) => (
                <li key={a.id}>
                  <p><Stars value={a.note} /> <strong>{a.auteur}</strong></p>
                  {a.commentaire && <p>{a.commentaire}</p>}
                  {a.signale ? <p className="section__note">Signalé, en cours d'examen</p> : <button type="button" className="link-btn" onClick={() => report(a)}>Signaler cet avis</button>}
                </li>
              ))}
            </ul>
          ) : <p className="section__note">Pas encore d'avis.</p>}
          {avisMsg && <p className="info" role="status">{avisMsg}</p>}
        </section>
      </div>
    </>
  );
}
