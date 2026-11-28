package com.antigaspi.service;

import com.antigaspi.domain.*;
import com.antigaspi.repository.AvisRepository;
import com.antigaspi.repository.CategorieRepository;
import com.antigaspi.repository.CommerceRepository;
import com.antigaspi.repository.ReversementRepository;
import com.antigaspi.repository.OffreRepository;
import com.antigaspi.repository.ReservationRepository;
import com.antigaspi.web.ApiException;
import com.antigaspi.web.Dtos.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommercantService {
    public static final List<String> REGIMES = List.of("Végétarien", "Halal", "Sans gluten");
    private static final Pattern HEURE = Pattern.compile("^\\d{2}:\\d{2}$");

    private final CommerceRepository commerces;
    private final OffreRepository offres;
    private final ReservationRepository reservations;
    private final ViewMapper mapper;
    private final CategorieRepository categories;
    private final AvisRepository avis;
    private final ReversementRepository reversements;
    private final PromotionService promotions;
    private final ParametreService parametres;

    public CommercantService(CommerceRepository commerces, OffreRepository offres, ReservationRepository reservations,
                             ViewMapper mapper, CategorieRepository categories, AvisRepository avis,
                             ReversementRepository reversements, PromotionService promotions, ParametreService parametres) {
        this.categories = categories;
        this.avis = avis;
        this.reversements = reversements;
        this.promotions = promotions;
        this.parametres = parametres;
        this.commerces = commerces;
        this.offres = offres;
        this.reservations = reservations;
        this.mapper = mapper;
    }

    private Commerce monCommerce(Long userId) {
        return commerces.findByCommercantId(userId)
                .orElseThrow(() -> ApiException.notFound("Aucun commerce n'est associé à votre compte."));
    }

    @Transactional(readOnly = true)
    public CommerceView commerce(Long userId) {
        Commerce c = monCommerce(userId);
        return mapper.commerce(c, mapper.ratingOf(c.getId()), null);
    }

    @Transactional(readOnly = true)
    public List<OffreView> offres(Long userId) {
        Commerce c = monCommerce(userId);
        var ratings = mapper.ratingOf(c.getId());
        return offres.findByCommerce(c.getId()).stream().map(o -> mapper.offre(o, ratings)).toList();
    }

    @Transactional
    public OffreView creer(Long userId, OffreRequest req) {
        Commerce c = monCommerce(userId);
        if (c.getStatut() != CommerceStatut.VALIDE) throw ApiException.forbidden("Votre commerce n'est pas encore validé.");
        Offre o = new Offre();
        o.setCommerce(c);
        apply(o, req);
        o.setRestant(o.getQuantite());
        o.setStatut(OffreStatut.DISPONIBLE);
        offres.save(o);
        return mapper.offre(o, mapper.ratingOf(c.getId()));
    }

    @Transactional
    public OffreView modifier(Long userId, Long offreId, OffreRequest req) {
        Commerce c = monCommerce(userId);
        Offre o = maOffre(c, offreId);
        if (o.getStatut() == OffreStatut.ANNULEE) throw ApiException.conflict("Une offre annulée ne peut plus être modifiée.");
        int reservees = o.getQuantite() - o.getRestant();
        apply(o, req);
        if (o.getQuantite() < reservees) {
            throw ApiException.conflict(reservees + (reservees > 1 ? " paniers sont déjà réservés" : " panier est déjà réservé")
                    + " : la quantité ne peut pas être inférieure.");
        }
        o.setRestant(o.getQuantite() - reservees);
        o.setStatut(o.getRestant() > 0 ? OffreStatut.DISPONIBLE : OffreStatut.EPUISEE);
        return mapper.offre(o, mapper.ratingOf(c.getId()));
    }

    @Transactional
    public OffreView annuler(Long userId, Long offreId) {
        Commerce c = monCommerce(userId);
        Offre o = offres.findByIdForUpdate(maOffre(c, offreId).getId()).orElseThrow();
        o.setStatut(OffreStatut.ANNULEE);
        var enCours = reservations.findByOffreIdAndStatut(o.getId(), StatutReservation.RESERVEE);
        enCours.forEach(r -> {
            r.setStatut(StatutReservation.ANNULEE);
            if (r.getStatutPaiement() == StatutPaiement.PAYE) r.setStatutPaiement(StatutPaiement.REMBOURSE);
            promotions.release(r);
        });
        return mapper.offre(o, mapper.ratingOf(c.getId()), enCours.size());
    }

    @Transactional(readOnly = true)
    public List<ReservationView> reservations(Long userId) {
        Commerce c = monCommerce(userId);
        return reservations.findByOffreCommerceIdOrderByIdDesc(c.getId()).stream().map(r -> mapper.reservation(r, true)).toList();
    }

    @Transactional
    public ReservationView retrait(Long userId, String code) {
        Commerce c = monCommerce(userId);
        String clean = code == null ? "" : code.trim().toUpperCase();
        if (clean.isEmpty()) throw ApiException.badRequest("Saisissez le code de retrait.");
        Reservation r = reservations.findByCodeRetraitAndOffreCommerceId(clean, c.getId())
                .orElseThrow(() -> ApiException.notFound("Code inconnu pour votre commerce."));
        if (r.getStatut() == StatutReservation.RETIREE) throw ApiException.conflict("Ce code a déjà été utilisé.");
        if (r.getStatut() == StatutReservation.ANNULEE) throw ApiException.conflict("Cette réservation a été annulée.");
        r.setStatut(StatutReservation.RETIREE);
        if (r.getStatutPaiement() == StatutPaiement.EN_ATTENTE) r.setStatutPaiement(StatutPaiement.PAYE); // encaissé sur place
        return mapper.reservation(r, true);
    }

    @Transactional(readOnly = true)
    public StatsCommercantView stats(Long userId) {
        Commerce c = monCommerce(userId);
        var all = reservations.findByOffreCommerceIdOrderByIdDesc(c.getId());
        int vendus = 0, attente = 0;
        long annulees = 0;
        BigDecimal revenus = BigDecimal.ZERO, montantAttente = BigDecimal.ZERO;
        for (Reservation r : all) {
            switch (r.getStatut()) {
                case RETIREE -> {
                    if (r.getStatutPaiement() == StatutPaiement.PAYE) { vendus += r.getQuantite(); revenus = revenus.add(r.brut()); }
                }
                case RESERVEE -> { attente += r.getQuantite(); montantAttente = montantAttente.add(r.brut()); }
                case ANNULEE -> annulees++;
            }
        }
        long actives = offres.findByCommerce(c.getId()).stream().filter(o -> o.getStatut() == OffreStatut.DISPONIBLE).count();
        return new StatsCommercantView(vendus, revenus, attente, montantAttente, annulees, actives);
    }

    @Transactional(readOnly = true)
    public List<AvisCommercantView> avis(Long userId) {
        Commerce c = monCommerce(userId);
        return avis.findByCommerceIdOrderByIdDesc(c.getId()).stream().map(mapper::avisCommercant).toList();
    }

    @Transactional
    public AvisCommercantView signaler(Long userId, Long avisId) {
        Commerce c = monCommerce(userId);
        Avis a = avis.findById(avisId).filter(x -> x.getCommerce().getId().equals(c.getId()))
                .orElseThrow(() -> ApiException.notFound("Cet avis n'existe pas."));
        a.setSignale(true);
        return mapper.avisCommercant(a);
    }

    @Transactional(readOnly = true)
    public ReversementsCommercantView reversements(Long userId) {
        Commerce c = monCommerce(userId);
        var rows = reservations.findByOffreCommerceIdOrderByIdDesc(c.getId());
        var histo = reversements.findByCommerceIdOrderByIdDesc(c.getId()).stream()
                .map(v -> new ReversementCommercantView(v.getId(), v.getDate(), v.getNbCommandes(), v.getMontant())).toList();
        return new ReversementsCommercantView(parametres.commissionPct(), solde(rows), histo);
    }

    static SoldeView solde(List<Reservation> rows) {
        var payables = rows.stream().filter(Reservation::aReverser).toList();
        BigDecimal brut = payables.stream().map(Reservation::brut).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal commission = payables.stream().map(Reservation::commission).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal net = payables.stream().map(Reservation::net).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SoldeView(payables.size(), brut.setScale(2), commission.setScale(2), net.setScale(2));
    }

    private Offre maOffre(Commerce c, Long offreId) {
        return offres.findWithCommerce(offreId).filter(o -> o.getCommerce().getId().equals(c.getId()))
                .orElseThrow(() -> ApiException.notFound("Cette offre n'existe pas."));
    }

    private void apply(Offre o, OffreRequest b) {
        String titre = b.titre() == null ? "" : b.titre().trim();
        if (titre.isEmpty()) throw ApiException.badRequest("Saisissez le titre de l'offre.");
        if (titre.length() > 120) throw ApiException.badRequest("Le titre est trop long (120 caractères maximum).");
        if (b.categorie() == null || !categories.existsByNomAndActifTrue(b.categorie())) throw ApiException.badRequest("Choisissez une catégorie valide.");
        List<String> regime = new ArrayList<>();
        if (b.regime() != null) {
            for (String r : b.regime()) {
                if (!REGIMES.contains(r)) throw ApiException.badRequest("Régime inconnu : " + r + ".");
                if (!regime.contains(r)) regime.add(r);
            }
        }
        BigDecimal reduit = b.prixReduit();
        BigDecimal initial = b.prixInitial();
        if (reduit == null || reduit.signum() <= 0) throw ApiException.badRequest("Le prix réduit doit être supérieur à 0.");
        if (initial == null || initial.compareTo(reduit) <= 0) throw ApiException.badRequest("Le prix initial doit être supérieur au prix réduit.");
        if (initial.compareTo(new BigDecimal("100000")) > 0) throw ApiException.badRequest("Le prix initial est trop élevé.");
        if (b.quantite() == null || b.quantite() < 1) throw ApiException.badRequest("La quantité doit être un entier positif.");
        if (b.quantite() > 10000) throw ApiException.badRequest("La quantité est trop élevée.");
        LocalTime debut = heure(b.debut());
        LocalTime fin = heure(b.fin());
        if (!debut.isBefore(fin)) throw ApiException.badRequest("L'heure de fin doit être après l'heure de début.");
        String desc = b.description() == null ? "" : b.description().trim();
        if (desc.length() > 1000) throw ApiException.badRequest("La description est trop longue (1000 caractères maximum).");
        String photo = b.photo() == null ? "" : b.photo().trim();
        if (!photo.isEmpty() && (photo.length() > 500 || !photo.matches("^https?://.+"))) {
            throw ApiException.badRequest("Adresse de photo invalide.");
        }

        o.setTitre(titre);
        o.setDescription(desc);
        o.setPhoto(photo);
        o.setCategorie(b.categorie());
        o.getRegime().clear();
        o.getRegime().addAll(regime);
        o.setPrixInitial(initial.setScale(2, RoundingMode.HALF_UP));
        o.setPrixReduit(reduit.setScale(2, RoundingMode.HALF_UP));
        o.setQuantite(b.quantite());
        o.setDebut(debut);
        o.setFin(fin);
    }

    private static LocalTime heure(String s) {
        if (s == null || !HEURE.matcher(s).matches()) throw ApiException.badRequest("Indiquez le créneau de retrait.");
        try {
            return LocalTime.parse(s);
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("Indiquez le créneau de retrait.");
        }
    }
}
