import { useEffect, useRef, useState } from 'react';
import { Outlet } from 'react-router-dom';
import { api } from '../../api.js';
import Footer from '../../components/Footer.jsx';
import Header from '../../components/Header.jsx';
import { useAsync } from '../../lib/useAsync.js';

const POLL_MS = 5000;
const SEEN_KEY = 'antigaspi.merchant.seen';

export default function MerchantLayout() {
  const res = useAsync(() => api.get('/api/commercant/reservations'), []);
  const [alerts, setAlerts] = useState([]);
  const seen = useRef(null);

  useEffect(() => {
    const t = setInterval(() => res.reload(true), POLL_MS);
    return () => clearInterval(t);
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    if (!res.data) return;
    if (seen.current === null) {
      try {
        seen.current = new Set(JSON.parse(localStorage.getItem(SEEN_KEY)) || res.data.map((r) => r.id));
      } catch {
        seen.current = new Set(res.data.map((r) => r.id));
      }
    }
    const fresh = res.data.filter((r) => !seen.current.has(r.id) && r.statut === 'RESERVEE');
    if (fresh.length) setAlerts((a) => [...a, ...fresh]);
    res.data.forEach((r) => seen.current.add(r.id));
    try {
      localStorage.setItem(SEEN_KEY, JSON.stringify([...seen.current]));
    } catch {  }
  }, [res.data]);

  return (
    <>
      <Header />
      <main className="page">
        <div className="container">
          {alerts.length > 0 && (
            <div className="toasts" role="status">
              {alerts.map((r) => (
                <p key={r.id} className="info">
                  Nouvelle réservation : {r.client?.prenom} {r.client?.nom?.charAt(0)}. — {r.quantite} × {r.offre.titre}
                  <button type="button" className="link-btn" onClick={() => setAlerts((a) => a.filter((x) => x.id !== r.id))}>Fermer</button>
                </p>
              ))}
            </div>
          )}
          <Outlet context={{ reservations: res }} />
        </div>
      </main>
      <Footer />
    </>
  );
}
