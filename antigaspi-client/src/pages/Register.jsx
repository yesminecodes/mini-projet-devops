import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthLayout from '../components/AuthLayout.jsx';
import Field from '../components/Field.jsx';
import { EMAIL_RE, PHONE_RE, validatePassword } from '../validators.js';
import { useAuth } from '../auth/AuthContext.jsx';

const EMPTY = { nom: '', prenom: '', telephone: '', email: '', motDePasse: '', confirmation: '', commerceNom: '', commerceAdresse: '' };

function validate(f, role) {
  const e = {};
  if (!f.nom.trim()) e.nom = 'Saisissez votre nom.';
  if (!f.prenom.trim()) e.prenom = 'Saisissez votre prénom.';
  if (f.telephone.trim() && !PHONE_RE.test(f.telephone.trim())) e.telephone = 'Saisissez 8 chiffres, par exemple 22 123 456.';
  if (!f.email.trim()) e.email = 'Saisissez votre adresse email.';
  else if (!EMAIL_RE.test(f.email.trim())) e.email = 'Cette adresse email semble incomplète, par exemple nom@exemple.com.';
  const pw = validatePassword(f.motDePasse);
  if (pw) e.motDePasse = pw;
  if (!e.motDePasse && f.confirmation !== f.motDePasse) e.confirmation = 'Les deux mots de passe doivent être identiques.';
  if (role === 'COMMERCANT') {
    if (!f.commerceNom.trim()) e.commerceNom = 'Saisissez le nom de votre commerce.';
    if (!f.commerceAdresse.trim()) e.commerceAdresse = "Saisissez l'adresse de votre commerce.";
  }
  return e;
}

export default function Register() {
  const navigate = useNavigate();
  const { register } = useAuth();
  const [role, setRole] = useState('CLIENT');
  const [form, setForm] = useState(EMPTY);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const set = (e) => setForm((f) => ({ ...f, [e.target.name]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    const found = validate(form, role);
    setErrors(found);
    setFormError('');
    if (Object.keys(found).length) {
      document.getElementById(Object.keys(found)[0])?.focus();
      return;
    }
    setBusy(true);
    try {
      await register({
        nom: form.nom.trim(), prenom: form.prenom.trim(), telephone: form.telephone.trim(),
        email: form.email.trim(), motDePasse: form.motDePasse, role,
        ...(role === 'COMMERCANT' ? { commerce: { nom: form.commerceNom.trim(), adresse: form.commerceAdresse.trim() } } : {}),
      });
      navigate('/connexion', { state: { message: 'Votre compte est créé. Connectez-vous pour continuer.' } });
    } catch (err) {
      setFormError(err.message);
      setBusy(false);
    }
  };

  return (
    <AuthLayout
      title="Créer un compte"
      footer={<>Vous avez déjà un compte ? <Link to="/connexion">Se connecter</Link></>}
    >
      <div className="seg seg--block" role="group" aria-label="Type de compte">
        <button type="button" className={role === 'CLIENT' ? 'is-active' : ''} aria-pressed={role === 'CLIENT'} onClick={() => setRole('CLIENT')}>Je suis client</button>
        <button type="button" className={role === 'COMMERCANT' ? 'is-active' : ''} aria-pressed={role === 'COMMERCANT'} onClick={() => setRole('COMMERCANT')}>Je suis commerçant</button>
      </div>
      <form onSubmit={submit} noValidate>
        {formError && <p className="alert" role="alert">{formError}</p>}
        <div className="row">
          <Field id="nom" label="Nom" autoComplete="family-name" value={form.nom} onChange={set} error={errors.nom} />
          <Field id="prenom" label="Prénom" autoComplete="given-name" value={form.prenom} onChange={set} error={errors.prenom} />
        </div>
        {role === 'COMMERCANT' && (
          <>
            <Field id="commerceNom" label="Nom du commerce" value={form.commerceNom} onChange={set} error={errors.commerceNom} />
            <Field id="commerceAdresse" label="Adresse du commerce" autoComplete="street-address" value={form.commerceAdresse} onChange={set} error={errors.commerceAdresse} />
          </>
        )}
        <Field id="telephone" label="Téléphone (facultatif)" type="tel" inputMode="tel" autoComplete="tel" hint="Utile pour que le commerçant vous joigne si besoin." value={form.telephone} onChange={set} error={errors.telephone} />
        <Field id="email" label="Adresse email" type="email" autoComplete="email" value={form.email} onChange={set} error={errors.email} />
        <Field id="motDePasse" label="Mot de passe" type="password" autoComplete="new-password" hint="8 caractères minimum, avec au moins une lettre et un chiffre." value={form.motDePasse} onChange={set} error={errors.motDePasse} />
        <Field id="confirmation" label="Confirmer le mot de passe" type="password" autoComplete="new-password" value={form.confirmation} onChange={set} error={errors.confirmation} />
        <button type="submit" className="btn btn--solid btn--block" disabled={busy}>{busy ? 'Création…' : 'Créer mon compte'}</button>
      </form>
    </AuthLayout>
  );
}
