package com.antigaspi.web;

import com.antigaspi.service.AdminService;
import com.antigaspi.web.Dtos.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @GetMapping("/stats")
    public StatsAdminView stats() {
        return service.stats();
    }

    @GetMapping("/commerces")
    public List<AdminCommerceView> commerces(@RequestParam(required = false) String statut) {
        return service.commerces(statut);
    }

    @PutMapping("/commerces/{id}/statut")
    public AdminCommerceView statut(@PathVariable Long id, @RequestBody StatutRequest req) {
        return service.changerStatut(id, req.statut());
    }

    @GetMapping("/utilisateurs")
    public List<AdminUtilisateurView> utilisateurs() {
        return service.utilisateurs();
    }

    @PutMapping("/utilisateurs/{id}/statut")
    public AdminUtilisateurView utilisateur(@PathVariable Long id, @RequestBody ActifRequest req) {
        return service.changerActif(id, req.actif());
    }

    @GetMapping("/avis")
    public List<AdminAvisView> avis(@RequestParam(required = false) Boolean signale) {
        return service.avis(Boolean.TRUE.equals(signale));
    }

    @PutMapping("/avis/{id}/ignorer")
    public AdminAvisView ignorer(@PathVariable Long id) {
        return service.ignorer(id);
    }

    @DeleteMapping("/avis/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimerAvis(id);
    }

    @GetMapping("/remboursements")
    public List<ReservationView> remboursements(@RequestParam(required = false) String statut) {
        return service.remboursements(statut);
    }

    @PutMapping("/remboursements/{id}")
    public ReservationView decider(@PathVariable Long id, @RequestBody DecisionRequest req) {
        return service.decider(id, req.decision());
    }

    @GetMapping("/parametres")
    public ParametresView parametres() {
        return service.parametres();
    }

    @PutMapping("/parametres")
    public ParametresView parametres(@RequestBody ParametresRequest req) {
        return service.changerCommission(req.commissionPct());
    }

    @GetMapping("/categories")
    public List<CategorieView> categories() {
        return service.categories();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategorieView creerCategorie(@RequestBody NomRequest req) {
        return service.creerCategorie(req.nom());
    }

    @PutMapping("/categories/{id}")
    public CategorieView categorie(@PathVariable Long id, @RequestBody ActifRequest req) {
        return service.changerCategorie(id, req.actif());
    }

    @GetMapping("/promotions")
    public List<PromotionView> promotions() {
        return service.promotions();
    }

    @PostMapping("/promotions")
    @ResponseStatus(HttpStatus.CREATED)
    public PromotionView creerPromotion(@RequestBody PromotionRequest req) {
        return service.creerPromotion(req);
    }

    @PutMapping("/promotions/{id}")
    public PromotionView promotion(@PathVariable Long id, @RequestBody ActifRequest req) {
        return service.changerPromotion(id, req.actif());
    }

    @GetMapping("/reversements")
    public ReversementsAdminView reversements() {
        return service.reversements();
    }

    @PostMapping("/reversements")
    @ResponseStatus(HttpStatus.CREATED)
    public ReversementAdminView reverser(@RequestBody ReversementRequest req) {
        return service.reverser(req.commerceId());
    }
}
