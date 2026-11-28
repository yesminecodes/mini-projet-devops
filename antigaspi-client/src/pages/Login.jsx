import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import AuthLayout from '../components/AuthLayout.jsx';
import Field from '../components/Field.jsx';
import { EMAIL_RE } from '../validators.js';
import { useAuth } from '../auth/AuthContext.jsx';
import { homeFor } from '../auth/session.js';

export default function Login() {
  const navigate = useNavigate();
  const { state } = useLocation();
  const { login } = useAuth();
  const [form, setForm] = useState({ email: '', motDePasse: '' });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [busy, setBusy] = useState(false);

  const set = (e) => setForm((f) => ({ ...f, [e.target.name]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    const found = {};
    if (!form.email.trim()) found.email = 'Saisissez votre adresse email.';
    else if (!EMAIL_RE.test(form.email.trim())) found.email = 'Cette adresse email semble incomplète, par exemple nom@exemple.com.';
    if (!form.motDePasse) found.motDePasse = 'Saisissez votre mot de passe.';
    setErrors(found);
    setFormError('');
    if (Object.keys(found).length) {
      document.getElementById(Object.keys(found)[0])?.focus();
      return;
    }
    setBusy(true);
    try {
      const user = await login(form.email, form.motDePasse);
      navigate(user.role === 'CLIENT' ? state?.from || '/' : homeFor(user.role), { replace: true });
    } catch (err) {
      setFormError(err.message);
      setBusy(false);
    }
  };

  return (
    <AuthLayout
      title="Se connecter"
      footer={<>Pas encore de compte ? <Link to="/inscription">Créer un compte</Link></>}
    >
      <form onSubmit={submit} noValidate>
        {state?.message && <p className="info" role="status">{state.message}</p>}
        {formError && <p className="alert" role="alert">{formError}</p>}
        <Field id="email" label="Adresse email" type="email" autoComplete="email" value={form.email} onChange={set} error={errors.email} />
        <Field id="motDePasse" label="Mot de passe" type="password" autoComplete="current-password" value={form.motDePasse} onChange={set} error={errors.motDePasse} />
        <button type="submit" className="btn btn--solid btn--block" disabled={busy}>{busy ? 'Connexion…' : 'Se connecter'}</button>
      </form>
    </AuthLayout>
  );
}
