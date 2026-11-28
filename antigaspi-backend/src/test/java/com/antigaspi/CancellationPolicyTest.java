package com.antigaspi;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.antigaspi.config.AppProperties;
import com.antigaspi.domain.Offre;
import com.antigaspi.domain.Reservation;
import com.antigaspi.domain.StatutReservation;
import com.antigaspi.service.CancellationPolicy;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class CancellationPolicyTest {
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");
    // 15h00 à Tunis (UTC+1)
    private static final Instant NOW = Instant.parse("2026-11-08T14:00:00Z");

    private final CancellationPolicy policy = new CancellationPolicy(
            new AppProperties(null, null, null, new AppProperties.Cancellation(15, 60), "Africa/Tunis", false, true),
            Clock.fixed(NOW, TUNIS));

    private static Offre offre(String debut) {
        Offre o = new Offre();
        o.setDebut(LocalTime.parse(debut));
        return o;
    }

    private static Reservation reservation(long minutesAgo, StatutReservation statut) {
        Reservation r = new Reservation();
        r.setDateReservation(NOW.minusSeconds(minutesAgo * 60));
        r.setStatut(statut);
        return r;
    }

    @Test
    void annulableDansLeDelaiDeGrace() {
        assertTrue(policy.canCancel(reservation(10, StatutReservation.RESERVEE), offre("15:10")));
    }

    @Test
    void annulableJusqua1hAvantLeRetrait() {
        assertTrue(policy.canCancel(reservation(120, StatutReservation.RESERVEE), offre("18:00")));
        assertTrue(policy.canCancel(reservation(120, StatutReservation.RESERVEE), offre("16:00"))); // exactement 60 min avant
    }

    @Test
    void nonAnnulableTropPresDuRetrait() {
        assertFalse(policy.canCancel(reservation(120, StatutReservation.RESERVEE), offre("15:30")));
        assertFalse(policy.canCancel(reservation(120, StatutReservation.RESERVEE), offre("14:00"))); // retrait déjà commencé
    }

    @Test
    void nonAnnulableSiDejaAnnuleeOuRetiree() {
        assertFalse(policy.canCancel(reservation(1, StatutReservation.ANNULEE), offre("18:00")));
        assertFalse(policy.canCancel(reservation(1, StatutReservation.RETIREE), offre("18:00")));
    }
}
