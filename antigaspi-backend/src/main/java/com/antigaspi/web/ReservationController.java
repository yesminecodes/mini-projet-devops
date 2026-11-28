package com.antigaspi.web;

import com.antigaspi.config.AuthUser;
import com.antigaspi.service.ReservationService;
import com.antigaspi.web.Dtos.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationView reserver(@AuthenticationPrincipal AuthUser user, @RequestBody ReserveRequest req) {
        return service.reserver(user.id(), req);
    }

    @GetMapping("/me")
    public List<ReservationView> mes(@AuthenticationPrincipal AuthUser user) {
        return service.mesReservations(user.id());
    }

    @GetMapping("/{id}")
    public ReservationView get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.get(id, user.id());
    }

    @PostMapping("/{id}/remboursement")
    public ReservationView remboursement(@AuthenticationPrincipal AuthUser user, @PathVariable Long id, @RequestBody MotifRequest req) {
        return service.demanderRemboursement(id, user.id(), req.motif());
    }

    @PutMapping("/{id}/annulation")
    public ReservationView annuler(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.annuler(id, user.id());
    }
}
