import { useEffect, useRef, useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { api } from '../../api.js';
import { fmtPrix, STATUT_PAIEMENT } from '../../lib/format.js';

export default function Pickup() {
  const { reservations } = useOutletContext();
  const [code, setCode] = useState('');
  const [result, setResult] = useState(null); // { ok, text, reservation? }
  const [busy, setBusy] = useState(false);
  const [scanning, setScanning] = useState(false);
  const video = useRef(null);
  const stream = useRef(null);

  const validate = async (value) => {
    setBusy(true);
    setResult(null);
    try {
      const r = await api.post('/api/commercant/retrait', { code: value });
      setResult({ ok: true, text: 'Retrait validé.', reservation: r });
      setCode('');
      reservations.reload(true);
    } catch (e) {
      setResult({ ok: false, text: e.message });
    }
    setBusy(false);
  };

  const submit = (e) => {
    e.preventDefault();
    validate(code);
  };

  const stopScan = () => {
    stream.current?.getTracks().forEach((t) => t.stop());
    stream.current = null;
    setScanning(false);
  };
  useEffect(() => stopScan, []);

  const startScan = async () => {
    if (!('BarcodeDetector' in window) || !navigator.mediaDevices?.getUserMedia) {
      setResult({ ok: false, text: "Le scan n'est pas disponible sur ce navigateur : saisissez le code à la main." });
      return;
    }
    try {
      stream.current = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } });
      setScanning(true);
      await new Promise((r) => setTimeout(r, 50));
      video.current.srcObject = stream.current;
      await video.current.play();
      const detector = new window.BarcodeDetector({ formats: ['qr_code'] });
      const tick = async () => {
        if (!stream.current) return;
        try {
          const found = await detector.detect(video.current);
          if (found.length) {
            stopScan();
            validate(found[0].rawValue);
            return;
          }
        } catch { /* image pas encore prête */ }
        setTimeout(tick, 300);
      };
      tick();
    } catch {
      stopScan();
      setResult({ ok: false, text: "Impossible d'utiliser la caméra. Autorisez l'accès ou saisissez le code." });
    }
  };

  const r = result?.reservation;

  return (
    <>
      <div className="page__head">
        <div>
          <h1 className="page__title">Valider un retrait</h1>
          <p className="page__intro">Saisissez le code présenté par le client.</p>
        </div>
      </div>
      <form className="panel pickup" onSubmit={submit} noValidate>
        <div className="field">
          <label htmlFor="code">Code de retrait</label>
          <div className="field__control">
            <input id="code" value={code} onChange={(e) => setCode(e.target.value.toUpperCase())} placeholder="AG-XXXXXX" autoComplete="off" autoCapitalize="characters" spellCheck="false" />
          </div>
        </div>
        <div className="panel__actions">
          <button type="submit" className="btn btn--solid" disabled={busy || !code.trim()}>{busy ? 'Vérification…' : 'Valider le retrait'}</button>
        </div>
      </form>

      {result && (
        <div className={result.ok ? 'info' : 'alert'} role={result.ok ? 'status' : 'alert'}>
          <p><strong>{result.text}</strong></p>
          {r && (
            <p>
              {r.quantite} × {r.offre.titre} pour {r.client?.prenom} {r.client?.nom} · {fmtPrix(r.total)} · {STATUT_PAIEMENT[r.statutPaiement]}
            </p>
          )}
        </div>
      )}
    </>
  );
}
