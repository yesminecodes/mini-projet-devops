import { useState } from 'react';
import { api, uploadPhoto } from '../../api.js';
import { ErrorBox, Loading } from '../../components/Page.jsx';
import { REGIMES } from '../../data/offers.js';
import { useCategories } from '../../lib/useCategories.js';
import { fmtCreneau, fmtPrix, STATUT_OFFRE } from '../../lib/format.js';
import { useAsync } from '../../lib/useAsync.js';

const EMPTY = { titre: '', description: '', photo: '', categorie: '', regime: [], prixInitial: '', prixReduit: '', quantite: '', debut: '18:00', fin: '19:00' };

function validate(f) {
  const e = {};
  if (!f.titre.trim()) e.titre = "Saisissez le titre de l'offre.";
  const pi = Number(f.prixInitial);
  const pr = Number(f.prixReduit);
  if (!(pr > 0)) e.prixReduit = 'Saisissez un prix réduit supérieur à 0.';
  if (!(pi > 0)) e.prixInitial = 'Saisissez le prix initial.';
  else if (pr > 0 && pi <= pr) e.prixInitial = 'Le prix initial doit être supérieur au prix réduit.';
  const q = Number(f.quantite);
  if (!Number.isInteger(q) || q < 1) e.quantite = 'Saisissez un nombre entier de paniers (1 minimum).';
  if (!f.debut) e.debut = 'Indiquez le début du retrait.';
  if (!f.fin) e.fin = 'Indiquez la fin du retrait.';
  else if (f.debut && f.fin <= f.debut) e.fin = "L'heure de fin doit être après l'heure de début.";
  return e;
}

export default function Offers() {
  const { data, loading, error, reload } = useAsync(() => api.get('/api/commercant/offres'), []);
  const [editing, setEditing] = useState(null); // null = fermé, 'new' ou une offre
  const [msg, setMsg] = useState('');

  const cancelOffer = async (o) => {
    if (!window.confirm(`Annuler l'offre « ${o.titre} » ? Les réservations en cours seront annulées.`)) return;
    try {
      const r = await api.put(`/api/commercant/offres/${o.id}/annulation`);
      setMsg(`Offre annulée${r.reservationsAnnulees ? ` · ${r.reservationsAnnulees} réservation(s) annulée(s) et remboursée(s) si payées.` : '.'}`);
      reload(true);
    } catch (e) {
      setMsg(e.message);
    }
  };

  return (
    <>
      <div className="page__head">
        <div>
          <h1 className="page__title">Mes offres</h1>
          <p className="page__intro">Publiez vos invendus du jour en quelques secondes.</p>
        </div>
        {!editing && <button type="button" className="btn btn--solid" onClick={() => { setMsg(''); setEditing('new'); }}>Nouvelle offre</button>}
      </div>

      {msg && <p className="info" role="status">{msg}</p>}
      {editing && (
        <OfferForm
          offer={editing === 'new' ? null : editing}
          onDone={(m) => { setEditing(null); if (m) setMsg(m); reload(true); }}
          onCancel={() => setEditing(null)}
        />
      )}

      {loading && <Loading />}
      {error && <ErrorBox message={error} onRetry={reload} />}
      {data && (data.length ? (
        <ul className="list">
          {data.map((o) => (
            <li key={o.id} className="list__item">
              {o.photo && <img className="list__thumb" src={o.photo} alt="" />}
              <div className="list__grow">
                <p className="list__title">{o.titre}</p>
                <p className="section__note">
                  {fmtPrix(o.prixReduit)} <s>{fmtPrix(o.prixInitial)}</s> · retrait {fmtCreneau(o)} · {o.quantite - o.restant}/{o.quantite} réservés
                </p>
              </div>
              <div className="list__side">
                <span className={'badge badge--' + (o.statut === 'DISPONIBLE' ? 'retiree' : 'annulee')}>{STATUT_OFFRE[o.statut]}</span>
                {o.statut !== 'ANNULEE' && (
                  <>
                    <button type="button" className="btn btn--ghost btn--sm" onClick={() => { setMsg(''); setEditing(o); window.scrollTo({ top: 0, behavior: 'smooth' }); }}>Modifier</button>
                    <button type="button" className="btn btn--ghost btn--sm" onClick={() => cancelOffer(o)}>Annuler</button>
                  </>
                )}
              </div>
            </li>
          ))}
        </ul>
      ) : !editing && <div className="empty"><p>Vous n'avez pas encore publié d'offre.</p></div>)}
    </>
  );
}

function OfferForm({ offer, onDone, onCancel }) {
  const categories = useCategories();
  const [f, setF] = useState(offer ? {
    ...EMPTY, ...offer, prixInitial: String(offer.prixInitial), prixReduit: String(offer.prixReduit), quantite: String(offer.quantite),
  } : EMPTY);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);
  const [photoBusy, setPhotoBusy] = useState(false);
  const [photoError, setPhotoError] = useState('');

  const pickPhoto = async (e) => {
    const file = e.target.files[0];
    e.target.value = '';
    if (!file) return;
    setPhotoError('');
    setPhotoBusy(true);
    try {
      const url = await uploadPhoto(file);
      setF((s) => ({ ...s, photo: url }));
    } catch (err) {
      setPhotoError(err.message);
    }
    setPhotoBusy(false);
  };

  const set = (e) => setF((s) => ({ ...s, [e.target.name]: e.target.value }));
  const toggleRegime = (r) => setF((s) => ({ ...s, regime: s.regime.includes(r) ? s.regime.filter((x) => x !== r) : [...s.regime, r] }));

  const submit = async (e) => {
    e.preventDefault();
    const found = validate(f);
    setErrors(found);
    setFormError('');
    if (Object.keys(found).length) {
      document.getElementById(Object.keys(found)[0])?.focus();
      return;
    }
    setBusy(true);
    const body = {
      titre: f.titre.trim(), description: f.description, photo: f.photo, categorie: f.categorie || categories[0], regime: f.regime,
      prixInitial: Number(f.prixInitial), prixReduit: Number(f.prixReduit), quantite: Number(f.quantite), debut: f.debut, fin: f.fin,
    };
    try {
      if (offer) await api.put(`/api/commercant/offres/${offer.id}`, body);
      else await api.post('/api/commercant/offres', body);
      onDone(offer ? 'Offre modifiée.' : 'Offre publiée : elle est visible par les clients.');
    } catch (err) {
      setFormError(err.message);
      setBusy(false);
    }
  };

  const text = (id, label, extra = {}) => (
    <div className={'field' + (errors[id] ? ' field--error' : '')}>
      <label htmlFor={id}>{label}</label>
      <div className="field__control">
        <input id={id} name={id} value={f[id]} onChange={set} aria-invalid={errors[id] ? 'true' : undefined} aria-describedby={errors[id] ? `${id}-err` : undefined} {...extra} />
      </div>
      {errors[id] && <p id={`${id}-err`} className="field__error">{errors[id]}</p>}
    </div>
  );

  return (
    <form className="panel" onSubmit={submit} noValidate aria-label={offer ? "Modifier l'offre" : 'Nouvelle offre'}>
      <h2 className="h3">{offer ? "Modifier l'offre" : 'Nouvelle offre'}</h2>
      {formError && <p className="alert" role="alert">{formError}</p>}
      {text('titre', "Titre de l'offre", { placeholder: 'Sac de pains et viennoiseries' })}
      <label className="select">
        <span>Description</span>
        <textarea name="description" rows="3" value={f.description} onChange={set} maxLength={500} />
      </label>
      <div className="field">
        <label htmlFor="photo">Photo de l'offre (facultatif)</label>
        {f.photo && (
          <div className="photo-edit">
            <img src={f.photo} alt="Aperçu de la photo de l'offre" />
            <button type="button" className="btn btn--ghost btn--sm" onClick={() => setF((s) => ({ ...s, photo: '' }))}>Retirer la photo</button>
          </div>
        )}
        <input id="photo" type="file" accept="image/jpeg,image/png,image/webp" onChange={pickPhoto} disabled={photoBusy} />
        <p className="field__hint">{photoBusy ? 'Traitement de la photo…' : 'JPG, PNG ou WebP. La photo est réduite automatiquement.'}</p>
        {photoError && <p className="field__error" role="alert">{photoError}</p>}
      </div>
      <div className="row">
        <label className="select">
          <span>Catégorie</span>
          <select name="categorie" value={f.categorie || categories[0] || ''} onChange={set}>{categories.map((c) => <option key={c}>{c}</option>)}</select>
        </label>
        <fieldset className="radios">
          <legend>Régime</legend>
          <div className="checks">
            {REGIMES.map((r) => (
              <label key={r}><input type="checkbox" checked={f.regime.includes(r)} onChange={() => toggleRegime(r)} /> {r}</label>
            ))}
          </div>
        </fieldset>
      </div>
      <div className="row">
        {text('prixInitial', 'Prix initial (DT)', { type: 'number', min: '0', step: '0.5', inputMode: 'decimal' })}
        {text('prixReduit', 'Prix réduit (DT)', { type: 'number', min: '0', step: '0.5', inputMode: 'decimal' })}
        {text('quantite', 'Nombre de paniers', { type: 'number', min: '1', step: '1', inputMode: 'numeric' })}
      </div>
      <div className="row">
        {text('debut', 'Retrait à partir de', { type: 'time' })}
        {text('fin', "Jusqu'à", { type: 'time' })}
      </div>
      <div className="panel__actions">
        <button type="submit" className="btn btn--solid" disabled={busy || photoBusy}>{busy ? 'Enregistrement…' : offer ? 'Enregistrer' : "Publier l'offre"}</button>
        <button type="button" className="btn btn--ghost" onClick={onCancel}>Fermer</button>
      </div>
    </form>
  );
}
