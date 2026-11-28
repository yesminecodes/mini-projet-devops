import { useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth/AuthContext.jsx';
import Page, { ErrorBox, Loading } from '../components/Page.jsx';
import Stars from '../components/Stars.jsx';
import { fmtCreneau, fmtDate, fmtPrix, reduction } from '../lib/format.js';
import { useAsync } from '../lib/useAsync.js';
import { MESSAGE_ANNULATION } from '../lib/rules.js';

const CARD_RE = /^\d{16}$/;
const EXP_RE = /^(0[1-9]|1[0-2])\/\d{2}$/;
const CVC_RE = /^\d{3}$/;

export default function OfferDetail() {
  const { id } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const isClient = user?.role === 'CLIENT';

  const offer = useAsync(() => api.get(`/api/offres/${id}`), [id]);
  const commerceId = offer.data?.commerce.id;
  const avis = useAsync(() => (commerceId ? api.get(`/api/commerces/${commerceId}/avis`) : Promise.resolve([])), [commerceId]);
  const favs = useAsync(() => (isClient ? api.get('/api/favoris') : Promise.resolve([])), [isClient]);
  const isFav = (favs.data || []).some((c) => c.id === commerceId);

  const [quantite, setQuantite] = useState(1);
  const [mode, setMode] = useState('SUR_PLACE');
  const [card, setCard] = useState({ numero: '', exp: '', cvc: '' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);
  const [promoCode, setPromoCode] = useState('');
  const [promo, setPromo] = useState(null); // { code, pourcentage } une fois le code vérifié
  const [promoMsg, setPromoMsg] = useState('');

  if (offer.loading) return <Page title="Offre"><Loading /></Page>;
  if (offer.error) return <Page title="Offre"><ErrorBox message={offer.error} onRetry={offer.reload} /><p><Link to="/offres">Retour aux offres</Link></p></Page>;

  const o = offer.data;
  const available = o.statut === 'DISPONIBLE' && o.restant > 0;
  const sousTotal = o.prixReduit * quantite;
  const remise = promo ? Math.round(sousTotal * promo.pourcentage) / 100 : 0;
  const total = sousTotal - remise;

  const applyPromo = async () => {
    setPromoMsg('');
    try {
      setPromo(await api.get(`/api/promotions/${encodeURIComponent(promoCode.trim())}`));
    } catch (err) {
      setPromo(null);
      setPromoMsg(err.message);
    }
  };

  const toggleFav = async () => {
    try {
      if (isFav) await api.del(`/api/favoris/${o.commerce.id}`);
      else await api.post(`/api/favoris/${o.commerce.id}`);
      favs.reload(true);
    } catch (e) {
      setFormError(e.message);
    }
  };

  const reserve = async (e) => {
    e.preventDefault();
    if (!user) {
      navigate('/connexion', { state: { from: location.pathname, message: 'Connectez-vous pour réserver une offre.' } });
      return;
    }
    const found = {};
    if (mode === 'EN_LIGNE') {
      if (!CARD_RE.test(card.numero.replace(/\s/g, ''))) found.numero = 'Saisissez les 16 chiffres de la carte.';
      if (!EXP_RE.test(card.exp)) found.exp = 'Format MM/AA, par exemple 08/28.';
      if (!CVC_RE.test(card.cvc)) found.cvc = '3 chiffres au dos de la carte.';
    }
    setErrors(found);
    setFormError('');
    if (Object.keys(found).length) return;
    setBusy(true);
    try {
      // Les données de carte ne sont jamais envoyées : le paiement en ligne est simulé dans cette version.
      const r = await api.post('/api/reservations', { offreId: o.id, quantite, modePaiement: mode, ...(promo ? { codePromo: promo.code } : {}) });
      navigate(`/commandes/${r.id}`, { state: { created: true } });
    } catch (err) {
      setFormError(err.message);
      setBusy(false);
      offer.reload(true);
    }
  };

  return (
    <Page title={o.titre} intro={`${o.commerce.nom} · ${o.categorie}`}>
      <p className="crumbs"><Link to="/offres">← Toutes les offres</Link></p>
      <div className="detail">
        <section className="detail__main" aria-label="Description de l'offre">
          {o.photo && <img className="detail__photo" src={o.photo} alt="" />}
          <p className="detail__desc">{o.description || 'Aucune description.'}</p>
          <dl className="facts">
            <div><dt>Retrait</dt><dd>Aujourd'hui, {fmtCreneau(o)}</dd></div>
            <div><dt>Adresse</dt><dd>{o.commerce.adresse}</dd></div>
            <div><dt>Régime</dt><dd>{o.regime.length ? o.regime.join(', ') : 'Non précisé'}</dd></div>
            <div><dt>Disponibilité</dt><dd>{available ? (o.restant > 1 ? `Plus que ${o.restant} paniers` : 'Dernier panier') : 'Épuisée'}</dd></div>
          </dl>

          <div className="shop">
            <div className="shop__head">
              <div>
                <h2>{o.commerce.nom}</h2>
                {o.commerce.noteMoyenne != null ? (
                  <p><Stars value={o.commerce.noteMoyenne} /> {o.commerce.noteMoyenne.toLocaleString('fr-FR')} / 5 · {o.commerce.nbAvis} avis</p>
                ) : (
                  <p className="section__note">Pas encore d'avis</p>
                )}
              </div>
              {isClient && (
                <button type="button" className={'btn btn--sm ' + (isFav ? 'btn--solid' : 'btn--ghost')} aria-pressed={isFav} onClick={toggleFav}>
                  {isFav ? '♥ Dans mes favoris' : '♡ Ajouter aux favoris'}
                </button>
              )}
            </div>
            <Reviews commerceId={o.commerce.id} avis={avis} canReview={isClient} onPosted={() => { avis.reload(true); offer.reload(true); }} />
          </div>
        </section>

        <aside className="detail__buy">
          <form onSubmit={reserve} noValidate className="buy">
            <div className="buy__price">
              <s>{fmtPrix(o.prixInitial)}</s>
              <strong>{fmtPrix(o.prixReduit)}</strong>
              <span className="buy__pct">-{reduction(o)} %</span>
            </div>

            {available ? (
              <>
                <div className="field">
                  <label htmlFor="quantite">Quantité</label>
                  <div className="stepper">
                    <button type="button" aria-label="Diminuer la quantité" onClick={() => setQuantite((q) => Math.max(1, q - 1))} disabled={quantite <= 1}>−</button>
                    <output id="quantite" aria-live="polite">{quantite}</output>
                    <button type="button" aria-label="Augmenter la quantité" onClick={() => setQuantite((q) => Math.min(o.restant, q + 1))} disabled={quantite >= o.restant}>+</button>
                  </div>
                </div>

                <fieldset className="radios">
                  <legend>Mode de paiement</legend>
                  <label><input type="radio" name="mode" checked={mode === 'SUR_PLACE'} onChange={() => setMode('SUR_PLACE')} /> Payer sur place, au retrait</label>
                  <label><input type="radio" name="mode" checked={mode === 'EN_LIGNE'} onChange={() => setMode('EN_LIGNE')} /> Payer en ligne maintenant</label>
                </fieldset>

                {mode === 'EN_LIGNE' && (
                  <div className="card">
                    <p className="section__note">Paiement simulé : aucune donnée de carte n'est enregistrée.</p>
                    <Mini id="numero" label="Numéro de carte" inputMode="numeric" autoComplete="off" placeholder="1234 5678 9012 3456" value={card.numero} error={errors.numero} onChange={(v) => setCard((c) => ({ ...c, numero: v }))} />
                    <div className="row">
                      <Mini id="exp" label="Expiration" placeholder="MM/AA" autoComplete="off" value={card.exp} error={errors.exp} onChange={(v) => setCard((c) => ({ ...c, exp: v }))} />
                      <Mini id="cvc" label="Code CVC" inputMode="numeric" autoComplete="off" value={card.cvc} error={errors.cvc} onChange={(v) => setCard((c) => ({ ...c, cvc: v }))} />
                    </div>
                  </div>
                )}

                {user?.role === 'CLIENT' && (
                  <div className="field">
                    <label htmlFor="codePromo">Code promo</label>
                    <div className="row">
                      <input id="codePromo" value={promoCode} onChange={(e) => { setPromoCode(e.target.value); setPromo(null); }} autoComplete="off" />
                      <button type="button" className="btn btn--ghost btn--sm" onClick={applyPromo} disabled={!promoCode.trim()}>Appliquer</button>
                    </div>
                    {promo && <p className="section__note" role="status">Code {promo.code} : −{promo.pourcentage} % ({fmtPrix(remise)} de réduction).</p>}
                    {promoMsg && <p className="field__error" role="alert">{promoMsg}</p>}
                  </div>
                )}
                <p className="buy__total">Total <strong>{fmtPrix(total)}</strong></p>
                {formError && <p className="alert" role="alert">{formError}</p>}
                <button type="submit" className="btn btn--solid btn--block" disabled={busy || (user && user.role !== 'CLIENT')}>
                  {busy ? 'Réservation…' : mode === 'EN_LIGNE' ? `Payer ${fmtPrix(total)} et réserver` : 'Réserver'}
                </button>
                {!user && <p className="section__note">Vous devrez vous connecter pour finaliser.</p>}
                {user && user.role !== 'CLIENT' && <p className="section__note">Seuls les comptes clients peuvent réserver.</p>}
                <p className="section__note">{MESSAGE_ANNULATION}</p>
              </>
            ) : (
              <p className="alert" role="status">Cette offre n'est plus disponible.</p>
            )}
          </form>
        </aside>
      </div>
    </Page>
  );
}

function Mini({ id, label, error, onChange, ...props }) {
  return (
    <div className={'field' + (error ? ' field--error' : '')}>
      <label htmlFor={id}>{label}</label>
      <div className="field__control">
        <input id={id} aria-invalid={error ? 'true' : undefined} aria-describedby={error ? `${id}-err` : undefined} onChange={(e) => onChange(e.target.value)} {...props} />
      </div>
      {error && <p id={`${id}-err`} className="field__error">{error}</p>}
    </div>
  );
}

function Reviews({ commerceId, avis, canReview, onPosted }) {
  const [note, setNote] = useState(5);
  const [commentaire, setCommentaire] = useState('');
  const [msg, setMsg] = useState({ type: '', text: '' });

  const submit = async (e) => {
    e.preventDefault();
    setMsg({ type: '', text: '' });
    try {
      await api.post(`/api/commerces/${commerceId}/avis`, { note, commentaire });
      setCommentaire('');
      setMsg({ type: 'ok', text: 'Merci, votre avis est publié.' });
      onPosted();
    } catch (err) {
      setMsg({ type: 'err', text: err.message });
    }
  };

  return (
    <div className="reviews">
      <h3>Avis des clients</h3>
      {avis.loading ? <Loading /> : avis.data?.length ? (
        <ul className="reviews__list">
          {avis.data.map((a) => (
            <li key={a.id}>
              <p><Stars value={a.note} /> <strong>{a.auteur}</strong> <span className="section__note">· {fmtDate(a.date)}</span></p>
              {a.commentaire && <p>{a.commentaire}</p>}
            </li>
          ))}
        </ul>
      ) : <p className="section__note">Soyez le premier à donner votre avis.</p>}

      {canReview && (
        <form onSubmit={submit} className="reviews__form">
          <h4>Donner mon avis</h4>
          <div className="row">
            <label className="select">
              <span>Note</span>
              <select value={note} onChange={(e) => setNote(Number(e.target.value))}>
                {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{n} sur 5</option>)}
              </select>
            </label>
          </div>
          <label className="select">
            <span>Commentaire (facultatif)</span>
            <textarea rows="3" value={commentaire} onChange={(e) => setCommentaire(e.target.value)} maxLength={400} />
          </label>
          {msg.text && <p className={msg.type === 'ok' ? 'info' : 'alert'} role={msg.type === 'ok' ? 'status' : 'alert'}>{msg.text}</p>}
          <button type="submit" className="btn btn--ghost btn--sm">Publier mon avis</button>
          <p className="section__note">Disponible après le retrait d'une commande chez ce commerçant.</p>
        </form>
      )}
    </div>
  );
}
