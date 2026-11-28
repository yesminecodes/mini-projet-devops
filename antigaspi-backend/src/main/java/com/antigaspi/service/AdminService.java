package com.antigaspi.service;

import com.antigaspi.domain.*;
import com.antigaspi.repository.*;
import com.antigaspi.web.ApiException;
import com.antigaspi.web.Dtos.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {
    private static final Pattern CODE = Pattern.compile("^[A-Z0-9]{3,20}$");
    private static final BigDecimal KG_PAR_REPAS = new BigDecimal("0.4");
    private static final BigDecimal CO2_PAR_REPAS = new BigDecimal("2.5");

    private final CommerceRepository commerces;
    private final UserRepository users;
    private final ReservationRepository reservations;
    private final AvisRepository avis;
    private final CategorieRepository categories;
    private final PromotionRepository promotions;
    private final ReversementRepository reversements;
    private final ParametreService parametres;
    private final ViewMapper mapper;
    private final Clock clock;

    public AdminService(CommerceRepository commerces, UserRepository users, ReservationRepository reservations,
                        AvisRepository avis, CategorieRepository categories, PromotionRepository promotions,
                        ReversementRepository reversements, ParametreService parametres, ViewMapper mapper, Clock clock) {
        this.commerces = commerces;
        this.users = users;
        this.reservations = reservations;
        this.avis = avis;
        this.categories = categories;
        this.promotions = promotions;
        this.reversements = reversements;
        this.parametres = parametres;
        this.mapper = mapper;
        this.clock = clock;
    }


    @Transactional(readOnly = true)
    public List<AdminCommerceView> commerces(String statut) {
        var ratings = mapper.ratings();
        List<Commerce> list = statut == null || statut.isBlank()
                ? commerces.findAllByOrderByIdDesc()
                : commerces.findByStatutOrderByIdDesc(parseStatut(statut));
        return list.stream().map(c -> commerceView(c, ratings)).toList();
    }

    @Transactional
    public AdminCommerceView changerStatut(Long id, String statut) {
        Commerce c = commerces.findById(id).orElseThrow(() -> ApiException.notFound("Ce commerce n'existe pas."));
        c.setStatut(parseStatut(statut));
        return commerceView(c, mapper.ratingOf(id));
    }

    private AdminCommerceView commerceView(Commerce c, Map<Long, ViewMapper.Rating> ratings) {
        ViewMapper.Rating r = ratings.getOrDefault(c.getId(), new ViewMapper.Rating(null, 0));
        User u = c.getCommercant();
        return new AdminCommerceView(c.getId(), c.getNom(), c.getAdresse(), c.getHoraires(), c.getLat(), c.getLng(),
                c.getStatut().name(), r.moyenne(), r.nb(), u.getPrenom() + " " + u.getNom(), u.getEmail());
    }

    private static CommerceStatut parseStatut(String s) {
        try {
            return CommerceStatut.valueOf(s);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw ApiException.badRequest("Statut inconnu (EN_ATTENTE, VALIDE ou SUSPENDU).");
        }
    }


    @Transactional(readOnly = true)
    public List<AdminUtilisateurView> utilisateurs() {
        Map<Long, String> nomCommerce = new LinkedHashMap<>();
        commerces.findAll().forEach(c -> nomCommerce.put(c.getCommercant().getId(), c.getNom()));
        return users.findAllByOrderByIdDesc().stream().map(u -> utilisateurView(u, nomCommerce.get(u.getId()))).toList();
    }

    @Transactional
    public AdminUtilisateurView changerActif(Long id, Boolean actif) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("Cet utilisateur n'existe pas."));
        if (actif == null) throw ApiException.badRequest("Indiquez si le compte est actif.");
        if (u.getRole() == Role.ADMIN) throw ApiException.conflict("Un compte administrateur ne peut pas être suspendu.");
        u.setActif(actif);
        String nom = null;
        var c = commerces.findByCommercantId(id).orElse(null);
        if (c != null) {
            nom = c.getNom();
            if (!actif) c.setStatut(CommerceStatut.SUSPENDU);
            else if (c.getStatut() == CommerceStatut.SUSPENDU) c.setStatut(CommerceStatut.VALIDE);
        }
        return utilisateurView(u, nom);
    }

    private static AdminUtilisateurView utilisateurView(User u, String commerce) {
        return new AdminUtilisateurView(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getTelephone(),
                u.getRole().name(), u.isActif(), u.getDateInscription(), commerce);
    }


    @Transactional(readOnly = true)
    public List<AdminAvisView> avis(boolean seulementSignales) {
        var list = seulementSignales ? avis.findBySignaleTrueOrderByIdDesc() : avis.findAllByOrderByIdDesc();
        return list.stream().map(AdminService::avisView).toList();
    }

    @Transactional
    public AdminAvisView ignorer(Long id) {
        Avis a = avis.findById(id).orElseThrow(() -> ApiException.notFound("Cet avis n'existe pas."));
        a.setSignale(false);
        return avisView(a);
    }

    @Transactional
    public void supprimerAvis(Long id) {
        if (!avis.existsById(id)) throw ApiException.notFound("Cet avis n'existe pas.");
        avis.deleteById(id);
    }

    private static AdminAvisView avisView(Avis a) {
        return new AdminAvisView(a.getId(), a.getClient().auteurPublic(), a.getNote(), a.getCommentaire(), a.getDateAvis(),
                a.isSignale(), new CommerceNomView(a.getCommerce().getId(), a.getCommerce().getNom()));
    }


    @Transactional(readOnly = true)
    public List<ReservationView> remboursements(String statut) {
        List<DemandeRemboursement> etats = List.of(DemandeRemboursement.EN_ATTENTE, DemandeRemboursement.ACCEPTEE, DemandeRemboursement.REFUSEE);
        if (statut != null && !statut.isBlank()) {
            try {
                DemandeRemboursement d = DemandeRemboursement.valueOf(statut);
                etats = d == DemandeRemboursement.AUCUNE ? List.of() : List.of(d);
            } catch (IllegalArgumentException e) {
                etats = List.of();
            }
        }
        return reservations.findByDemandeRemboursementInOrderByIdDesc(etats).stream().map(r -> mapper.reservation(r, true)).toList();
    }

    @Transactional
    public ReservationView decider(Long id, String decision) {
        Reservation r = reservations.findById(id).filter(x -> x.getDemandeRemboursement() != DemandeRemboursement.AUCUNE)
                .orElseThrow(() -> ApiException.notFound("Cette demande n'existe pas."));
        if (!"ACCEPTEE".equals(decision) && !"REFUSEE".equals(decision)) throw ApiException.badRequest("La décision doit être ACCEPTEE ou REFUSEE.");
        if (r.getDemandeRemboursement() != DemandeRemboursement.EN_ATTENTE) throw ApiException.conflict("Cette demande a déjà été traitée.");
        if ("ACCEPTEE".equals(decision) && r.getReversement() != null) throw ApiException.conflict("Cette commande a déjà été reversée au commerçant.");
        r.setDemandeRemboursement(DemandeRemboursement.valueOf(decision));
        if ("ACCEPTEE".equals(decision)) r.setStatutPaiement(StatutPaiement.REMBOURSE);
        return mapper.reservation(r, true);
    }


    @Transactional(readOnly = true)
    public StatsAdminView stats() {
        var retirees = reservations.findByStatut(StatutReservation.RETIREE).stream()
                .filter(r -> r.getStatutPaiement() == StatutPaiement.PAYE).toList();
        long repas = retirees.stream().mapToLong(Reservation::getQuantite).sum();
        BigDecimal ca = sum(retirees, Reservation::getTotal);
        BigDecimal economies = sum(retirees, r -> r.getPrixInitialUnitaire().subtract(r.getPrixUnitaire())
                .multiply(BigDecimal.valueOf(r.getQuantite())).add(r.getReduction()));
        return new StatsAdminView(users.count(), users.countByRole(Role.CLIENT), users.countByRole(Role.COMMERCANT),
                commerces.countByStatut(CommerceStatut.EN_ATTENTE), commerces.countByStatut(CommerceStatut.VALIDE),
                reservations.count(), repas, ca, economies,
                KG_PAR_REPAS.multiply(BigDecimal.valueOf(repas)).setScale(2, RoundingMode.HALF_UP),
                CO2_PAR_REPAS.multiply(BigDecimal.valueOf(repas)).setScale(2, RoundingMode.HALF_UP),
                sum(retirees, Reservation::commission),
                reservations.countByDemandeRemboursement(DemandeRemboursement.EN_ATTENTE), avis.countBySignaleTrue());
    }

    private static <T> BigDecimal sum(List<T> list, java.util.function.Function<T, BigDecimal> f) {
        return list.stream().map(f).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public ParametresView parametres() {
        return new ParametresView(parametres.commissionPct());
    }

    @Transactional
    public ParametresView changerCommission(BigDecimal pct) {
        if (pct == null || pct.signum() < 0 || pct.compareTo(new BigDecimal("50")) > 0) {
            throw ApiException.badRequest("La commission doit être comprise entre 0 et 50 %.");
        }
        parametres.setCommissionPct(pct);
        return new ParametresView(parametres.commissionPct());
    }


    @Transactional(readOnly = true)
    public List<CategorieView> categories() {
        return categories.findAllByOrderByIdAsc().stream().map(c -> new CategorieView(c.getId(), c.getNom(), c.isActif())).toList();
    }

    @Transactional
    public CategorieView creerCategorie(String nomBrut) {
        String nom = nomBrut == null ? "" : nomBrut.trim();
        if (nom.length() < 2 || nom.length() > 40) throw ApiException.badRequest("Le nom de la catégorie doit contenir de 2 à 40 caractères.");
        if (categories.existsByNomIgnoreCase(nom)) throw ApiException.conflict("Cette catégorie existe déjà.");
        Categorie c = categories.save(new Categorie(nom));
        return new CategorieView(c.getId(), c.getNom(), c.isActif());
    }

    @Transactional
    public CategorieView changerCategorie(Long id, Boolean actif) {
        Categorie c = categories.findById(id).orElseThrow(() -> ApiException.notFound("Cette catégorie n'existe pas."));
        if (actif == null) throw ApiException.badRequest("Indiquez si la catégorie est active.");
        c.setActif(actif);
        return new CategorieView(c.getId(), c.getNom(), c.isActif());
    }

    @Transactional(readOnly = true)
    public List<PromotionView> promotions() {
        return promotions.findAllByOrderByIdDesc().stream().map(AdminService::promoView).toList();
    }

    @Transactional
    public PromotionView creerPromotion(PromotionRequest req) {
        String code = PromotionService.normalize(req.code());
        if (!CODE.matcher(code).matches()) throw ApiException.badRequest("Le code doit contenir de 3 à 20 lettres ou chiffres, sans espace.");
        BigDecimal p = req.pourcentage();
        if (p == null || p.stripTrailingZeros().scale() > 0 || p.intValue() < 1 || p.intValue() > 70) {
            throw ApiException.badRequest("La réduction doit être un entier entre 1 et 70 %.");
        }
        LocalDate fin = null;
        if (req.dateFin() != null && !req.dateFin().isBlank()) {
            try {
                fin = LocalDate.parse(req.dateFin().trim());
            } catch (DateTimeParseException e) {
                throw ApiException.badRequest("Date de fin invalide.");
            }
        }
        Integer max = null;
        if (req.maxUtilisations() != null && !req.maxUtilisations().isBlank()) {
            try {
                max = Integer.valueOf(req.maxUtilisations().trim());
            } catch (NumberFormatException e) {
                throw ApiException.badRequest("Le nombre maximum d'utilisations doit être un entier positif.");
            }
            if (max < 1) throw ApiException.badRequest("Le nombre maximum d'utilisations doit être un entier positif.");
        }
        if (promotions.existsByCode(code)) throw ApiException.conflict("Ce code existe déjà.");
        Promotion promo = new Promotion();
        promo.setCode(code);
        promo.setPourcentage(p.intValue());
        promo.setDateFin(fin);
        promo.setMaxUtilisations(max);
        return promoView(promotions.save(promo));
    }

    @Transactional
    public PromotionView changerPromotion(Long id, Boolean actif) {
        Promotion p = promotions.findById(id).orElseThrow(() -> ApiException.notFound("Cette promotion n'existe pas."));
        if (actif == null) throw ApiException.badRequest("Indiquez si la promotion est active.");
        p.setActif(actif);
        return promoView(p);
    }

    private static PromotionView promoView(Promotion p) {
        return new PromotionView(p.getId(), p.getCode(), p.getPourcentage(), p.getDateFin() == null ? null : p.getDateFin().toString(),
                p.getMaxUtilisations(), p.getUtilisations(), p.isActif());
    }


    @Transactional(readOnly = true)
    public ReversementsAdminView reversements() {
        Map<Long, List<Reservation>> parCommerce = new LinkedHashMap<>();
        reservations.findByStatut(StatutReservation.RETIREE).stream()
                .filter(Reservation::enLigne)
                .forEach(r -> parCommerce.computeIfAbsent(r.getOffre().getCommerce().getId(), k -> new java.util.ArrayList<>()).add(r));
        List<SoldeCommerceView> soldes = commerces.findAll().stream().sorted(java.util.Comparator.comparing(Commerce::getId))
                .map(c -> {
                    SoldeView s = CommercantService.solde(parCommerce.getOrDefault(c.getId(), List.of()));
                    return new SoldeCommerceView(c.getId(), c.getNom(), s.nbCommandes(), s.brut(), s.commission(), s.net());
                }).filter(s -> s.nbCommandes() > 0).toList();
        var histo = reversements.findAllByOrderByIdDesc().stream()
                .map(v -> new ReversementAdminView(v.getId(), v.getCommerce().getNom(), v.getDate(), v.getNbCommandes(), v.getMontant())).toList();
        return new ReversementsAdminView(parametres.commissionPct(), soldes, histo);
    }

    @Transactional
    public ReversementAdminView reverser(Long commerceId) {
        if (commerceId == null) throw ApiException.notFound("Ce commerce n'existe pas.");
        Commerce c = commerces.findByIdForUpdate(commerceId).orElseThrow(() -> ApiException.notFound("Ce commerce n'existe pas."));
        var rows = reservations.findByOffreCommerceIdOrderByIdDesc(c.getId()).stream()
                .filter(Reservation::aReverser)
                .filter(Reservation::enLigne)
                .toList();
        if (rows.isEmpty()) throw ApiException.conflict("Rien à reverser : seules les commandes payées en ligne sont reversées.");
        Reversement v = new Reversement();
        v.setCommerce(c);
        v.setDate(Instant.now(clock));
        v.setNbCommandes(rows.size());
        v.setMontant(sum(rows, Reservation::net));
        reversements.save(v);
        rows.forEach(r -> r.setReversement(v));
        return new ReversementAdminView(v.getId(), c.getNom(), v.getDate(), v.getNbCommandes(), v.getMontant());
    }
}
