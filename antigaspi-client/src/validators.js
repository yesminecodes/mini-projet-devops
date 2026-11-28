export const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
export const PHONE_RE = /^(\+216\s?)?\d{2}\s?\d{3}\s?\d{3}$/;

export function validatePassword(pw) {
  if (pw.length < 8) return 'Utilisez au moins 8 caractères.';
  if (!/[A-Za-z]/.test(pw) || !/\d/.test(pw)) return 'Ajoutez au moins une lettre et un chiffre.';
  return '';
}
