package com.antigaspi.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record CommerceInput(String nom, String adresse, String horaires, Double lat, Double lng) {}

    public record RegisterRequest(String nom, String prenom, String telephone, String email, String motDePasse,
                                  String role, CommerceInput commerce) {}

    public record LoginRequest(String email, String motDePasse) {}

    public record ReserveRequest(Long offreId, Integer quantite, String modePaiement, String codePromo) {}

    public record AvisRequest(Integer note, String commentaire) {}

    public record OffreRequest(String titre, String description, String photo, String categorie, List<String> regime,
                               BigDecimal prixInitial, BigDecimal prixReduit, Integer quantite, String debut, String fin) {}

    public record RetraitRequest(String code) {}

    public record StatutRequest(String statut) {}

    public record ActifRequest(Boolean actif) {}

    public record DecisionRequest(String decision) {}

    public record NomRequest(String nom) {}

    public record MotifRequest(String motif) {}

    public record ParametresRequest(BigDecimal commissionPct) {}

    public record PromotionRequest(String code, BigDecimal pourcentage, String dateFin, String maxUtilisations) {}

    public record ReversementRequest(Long commerceId) {}

    public record MessageView(String message) {}

    public record UrlView(String url) {}

    public record UtilisateurView(Long id, String nom, String prenom, String email, String role) {}

    public record LoginResponse(String token, UtilisateurView utilisateur) {}

    public record CommerceView(Long id, String nom, String adresse, String horaires, double lat, double lng,
                               String statut, Double noteMoyenne, long nbAvis, List<OffreView> offres) {}

    public record OffreView(Long id, String titre, String description, String photo, String categorie,
                            List<String> regime, BigDecimal prixInitial, BigDecimal prixReduit, int quantite,
                            int restant, String debut, String fin, String statut, CommerceView commerce,
                            Integer reservationsAnnulees) {}

    public record OffreRef(Long id, String titre, String debut, String fin, List<String> regime) {}

    public record CommerceRef(Long id, String nom, String adresse) {}

    public record ClientRef(String prenom, String nom, String telephone) {}

    public record ReservationView(Long id, Long offreId, Long commerceId, Long clientId, int quantite,
                                  BigDecimal prixUnitaire, BigDecimal prixInitialUnitaire, BigDecimal total,
                                  Instant dateReservation, String modePaiement, String statutPaiement,
                                  String codeRetrait, String statut, OffreRef offre, CommerceRef commerce,
                                  ClientRef client, String codePromo, BigDecimal reduction,
                                  String demandeRemboursement, String motifRemboursement, boolean reversee) {}

    public record AvisView(Long id, String auteur, int note, String commentaire, Instant date) {}

    public record AvisCommercantView(Long id, String auteur, int note, String commentaire, Instant date, boolean signale) {}

    public record SoldeView(int nbCommandes, BigDecimal brut, BigDecimal commission, BigDecimal net) {}

    public record ReversementCommercantView(Long id, Instant date, int nbCommandes, BigDecimal montant) {}

    public record ReversementsCommercantView(BigDecimal commissionPct, SoldeView aReverser, List<ReversementCommercantView> historique) {}

    public record SoldeCommerceView(Long commerceId, String nom, int nbCommandes, BigDecimal brut, BigDecimal commission, BigDecimal net) {}

    public record ReversementAdminView(Long id, String commerce, Instant date, int nbCommandes, BigDecimal montant) {}

    public record ReversementsAdminView(BigDecimal commissionPct, List<SoldeCommerceView> commerces, List<ReversementAdminView> historique) {}

    public record CategorieView(Long id, String nom, boolean actif) {}

    public record PromotionView(Long id, String code, int pourcentage, String dateFin, Integer maxUtilisations, int utilisations, boolean actif) {}

    public record PromoCheckView(String code, int pourcentage) {}

    public record ParametresView(BigDecimal commissionPct) {}

    public record AdminUtilisateurView(Long id, String nom, String prenom, String email, String telephone, String role,
                                       boolean actif, Instant dateInscription, String commerce) {}

    public record AdminCommerceView(Long id, String nom, String adresse, String horaires, double lat, double lng,
                                    String statut, Double noteMoyenne, long nbAvis, String proprietaire, String email) {}

    public record CommerceNomView(Long id, String nom) {}

    public record AdminAvisView(Long id, String auteur, int note, String commentaire, Instant date, boolean signale, CommerceNomView commerce) {}

    public record StatsCommercantView(int paniersVendus, BigDecimal revenus, int enAttente, BigDecimal montantEnAttente,
                                      long annulees, long offresActives) {}

    public record StatsAdminView(long utilisateurs, long clients, long commercants, long commercesEnAttente,
                                 long commercesValides, long reservations, long repasSauves, BigDecimal chiffreAffaires,
                                 BigDecimal economiesClients, BigDecimal kgSauves, BigDecimal co2Evite, BigDecimal commissions,
                                 long remboursementsEnAttente, long avisSignales) {}
}
