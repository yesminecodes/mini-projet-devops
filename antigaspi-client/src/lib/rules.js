export const DELAI_GRACE_MIN = 15;
export const DELAI_AVANT_RETRAIT_MIN = 60;

export function debutRetrait(offre, now = new Date()) {
  const [h, m] = offre.debut.split(':').map(Number);
  const d = new Date(now);
  d.setHours(h, m, 0, 0);
  return d;
}

export function canCancel(reservation, offre, now = new Date()) {
  if (reservation.statut !== 'RESERVEE') return false;
  const minutesSinceBooking = (now - new Date(reservation.dateReservation)) / 60000;
  if (minutesSinceBooking <= DELAI_GRACE_MIN) return true;
  const minutesBeforePickup = (debutRetrait(offre, now) - now) / 60000;
  return minutesBeforePickup >= DELAI_AVANT_RETRAIT_MIN;
}

export const MESSAGE_ANNULATION = `L'annulation est possible dans les ${DELAI_GRACE_MIN} minutes qui suivent la réservation, ou jusqu'à ${DELAI_AVANT_RETRAIT_MIN} minutes avant le début du retrait.`;
