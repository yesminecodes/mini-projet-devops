package com.antigaspi.service;

import com.antigaspi.config.AppProperties;
import com.antigaspi.domain.Offre;
import com.antigaspi.domain.Reservation;
import com.antigaspi.domain.StatutReservation;
import java.time.Clock;
import java.time.Duration;
import java.time.ZonedDateTime;
import org.springframework.stereotype.Component;

@Component
public class CancellationPolicy {
    private final AppProperties.Cancellation conf;
    private final Clock clock;

    public CancellationPolicy(AppProperties props, Clock clock) {
        this.conf = props.cancellation();
        this.clock = clock;
    }

    public boolean canCancel(Reservation r, Offre o) {
        if (r.getStatut() != StatutReservation.RESERVEE) return false;
        ZonedDateTime now = ZonedDateTime.now(clock);
        double minutesSinceBooking = Duration.between(r.getDateReservation(), now.toInstant()).toSeconds() / 60.0;
        if (minutesSinceBooking <= conf.graceMinutes()) return true;
        ZonedDateTime pickupStart = now.toLocalDate().atTime(o.getDebut()).atZone(clock.getZone());
        double minutesBeforePickup = Duration.between(now, pickupStart).toSeconds() / 60.0;
        return minutesBeforePickup >= conf.beforePickupMinutes();
    }

    public String message() {
        return "L'annulation est possible dans les " + conf.graceMinutes() + " minutes qui suivent la réservation, ou jusqu'à "
                + conf.beforePickupMinutes() + " minutes avant le début du retrait.";
    }
}
