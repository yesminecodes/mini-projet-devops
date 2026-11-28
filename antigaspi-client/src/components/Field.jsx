import { useState } from 'react';

export default function Field({ id, label, error, hint, type = 'text', ...props }) {
  const [shown, setShown] = useState(false);
  const isPassword = type === 'password';
  /*Vrai si le champ est un mot de passe.*/
  const describedBy = [error ? `${id}-err` : null, hint ? `${id}-hint` : null].filter(Boolean).join(' ') || undefined;
  /*describedBy est l'id du texte d'aide ou du message d'erreur, pour les lecteurs d'écran.*/

  return (
    <div className={'field' + (error ? ' field--error' : '')}>
      <label htmlFor={id}>{label}</label>
      <div className="field__control">
        <input
          id={id}
          name={id}
          type={isPassword && shown ? 'text' : type}
          aria-invalid={error ? 'true' : undefined}
          aria-describedby={describedBy}
          {...props}
          /*on peut passer d'autres props à l'input, comme value, onChange, placeholder, etc.*/
        />
        {isPassword && (
          <button type="button" className="field__toggle" onClick={() => setShown((s) => !s)} aria-pressed={shown}>
            {shown ? 'Masquer' : 'Afficher'}
          </button>
        )}
      </div>
      {hint && !error && <p id={`${id}-hint`} className="field__hint">{hint}</p>}
      {error && <p id={`${id}-err`} className="field__error">{error}</p>}
    </div>
  );
}
