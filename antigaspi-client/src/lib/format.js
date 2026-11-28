export const CENTER = { lat: 36.4513, lng: 10.7357 };

export const KG_PAR_PANIER = 0.4; 
export const CO2_PAR_REPAS_KG = 2.5; 

export const fmtHeure = (t) => (t ? t.replace(':', 'h') : '');
export const fmtCreneau = (o) => `${fmtHeure(o.debut)} à ${fmtHeure(o.fin)}`;
export const fmtPrix = (n) => `${Number(n).toLocaleString('fr-FR', { maximumFractionDigits: 2 })} DT`;
export const fmtNombre = (n, d = 1) => Number(n).toLocaleString('fr-FR', { maximumFractionDigits: d });
export const fmtKm = (km) => `${Number(km).toLocaleString('fr-FR', { minimumFractionDigits: 1, maximumFractionDigits: 1 })} km`;
export const fmtDate = (iso) =>
  new Date(iso).toLocaleString('fr-FR', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' });
export const reduction = (o) => Math.round((1 - o.prixReduit / o.prixInitial) * 100);

export function distanceKm(a, b) {
  const rad = (d) => (d * Math.PI) / 180;
  const dLat = rad(b.lat - a.lat);
  const dLng = rad(b.lng - a.lng);
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(rad(a.lat)) * Math.cos(rad(b.lat)) * Math.sin(dLng / 2) ** 2;
  return 6371 * 2 * Math.asin(Math.sqrt(h));
}

export const STATUT_RESERVATION = { RESERVEE: 'Réservée', ANNULEE: 'Annulée', RETIREE: 'Retirée' };
export const STATUT_PAIEMENT = { EN_ATTENTE: 'À payer sur place', PAYE: 'Payé', REMBOURSE: 'Remboursé' };
export const MODE_PAIEMENT = { EN_LIGNE: 'En ligne', SUR_PLACE: 'Sur place' };
export const STATUT_COMMERCE = { EN_ATTENTE: 'En attente', VALIDE: 'Validé', SUSPENDU: 'Suspendu' };
export const DEMANDE_REMBOURSEMENT = { EN_ATTENTE: 'Demande en cours', ACCEPTEE: 'Remboursement accepté', REFUSEE: 'Demande refusée' };
export const ROLES = { CLIENT: 'Client', COMMERCANT: 'Commerçant', ADMIN: 'Administrateur' };
export const STATUT_OFFRE = { DISPONIBLE: 'Disponible', EPUISEE: 'Épuisée', ANNULEE: 'Annulée', EXPIREE: 'Expirée' };
