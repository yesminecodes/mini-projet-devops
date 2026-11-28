export const homeFor = (role) => (role === 'COMMERCANT' ? '/commercant' : role === 'ADMIN' ? '/admin' : '/');

// À appeler une seule fois au démarrage pour nettoyer les anciennes sessions
export function clearLegacySession() {
  try {
    localStorage.removeItem('antigaspi.session');
  } catch {}
}