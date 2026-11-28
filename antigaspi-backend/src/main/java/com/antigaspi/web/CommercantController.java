package com.antigaspi.web;

import com.antigaspi.config.AuthUser;
import com.antigaspi.service.CommercantService;
import com.antigaspi.service.PhotoStorageService;
import com.antigaspi.web.Dtos.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/commercant")
public class CommercantController {
    private final CommercantService service;
    private final PhotoStorageService photos;

    public CommercantController(CommercantService service, PhotoStorageService photos) {
        this.service = service;
        this.photos = photos;
    }

    @GetMapping("/commerce")
    public CommerceView commerce(@AuthenticationPrincipal AuthUser user) {
        return service.commerce(user.id());
    }

    @GetMapping("/offres")
    public List<OffreView> offres(@AuthenticationPrincipal AuthUser user) {
        return service.offres(user.id());
    }

    @PostMapping("/offres")
    @ResponseStatus(HttpStatus.CREATED)
    public OffreView creer(@AuthenticationPrincipal AuthUser user, @RequestBody OffreRequest req) {
        return service.creer(user.id(), req);
    }

    @PutMapping("/offres/{id}")
    public OffreView modifier(@AuthenticationPrincipal AuthUser user, @PathVariable Long id, @RequestBody OffreRequest req) {
        return service.modifier(user.id(), id, req);
    }

    @PutMapping("/offres/{id}/annulation")
    public OffreView annuler(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.annuler(user.id(), id);
    }

    @GetMapping("/reservations")
    public List<ReservationView> reservations(@AuthenticationPrincipal AuthUser user) {
        return service.reservations(user.id());
    }

    @PostMapping("/retrait")
    public ReservationView retrait(@AuthenticationPrincipal AuthUser user, @RequestBody RetraitRequest req) {
        return service.retrait(user.id(), req.code());
    }

    @GetMapping("/avis")
    public List<AvisCommercantView> avis(@AuthenticationPrincipal AuthUser user) {
        return service.avis(user.id());
    }

    @PostMapping("/avis/{id}/signalement")
    public AvisCommercantView signaler(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.signaler(user.id(), id);
    }

    @GetMapping("/reversements")
    public ReversementsCommercantView reversements(@AuthenticationPrincipal AuthUser user) {
        return service.reversements(user.id());
    }

    @GetMapping("/stats")
    public StatsCommercantView stats(@AuthenticationPrincipal AuthUser user) {
        return service.stats(user.id());
    }

    /** Envoi d'une photo d'offre (multipart, champ « fichier »). Renvoie l'adresse à mettre dans le champ photo de l'offre. */
    @PostMapping(value = "/photos", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public UrlView photo(@RequestPart("fichier") MultipartFile fichier) {
        String name = photos.save(fichier);
        String url = ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/photos/").path(name).toUriString();
        return new UrlView(url);
    }
}
