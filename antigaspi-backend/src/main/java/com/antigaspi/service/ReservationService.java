package com.antigaspi.service;

import com.antigaspi.config.AppProperties;
import com.antigaspi.domain.*;
import com.antigaspi.repository.OffreRepository;
import com.antigaspi.repository.ReservationRepository;
import com.antigaspi.repository.UserRepository;
import com.antigaspi.web.ApiException;
import com.antigaspi.web.Dtos.ReservationView;
import com.antigaspi.web.Dtos.ReserveRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {
    private static final String CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ReservationRepository reservations;
    private final OffreRepository offres;
    private final UserRepository users;
    private final CancellationPolicy policy;
    private final ViewMapper mapper;
    private final Clock clock;
    private final PromotionService promotions;
    private final ParametreService parametres;

    public ReservationService(ReservationRepository reservations, OffreRepository offres, UserRepository users,
                              CancellationPolicy policy, ViewMapper mapper, Clock clock,
                              PromotionService promotions, ParametreService parametres) {
        this.promotions = promotions;
        this.parametres = parametres;
        this.reservations = reservations;
        this.offres = offres;
        this.users = users;
        this.policy = policy;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public ReservationView reserver(Long clientId, ReserveRequest req) {
        if (req.offreId() == null) throw ApiException.notFound("Cette offre n'existe pas.");
        Offre o = offres.findByIdForUpdate(req.offreId())
                .orElseThrow(() -> ApiException.notFound("Cette offre n'existe pas."));
        Integer q = req.quantite();
        if (q == null || q < 1) throw ApiException.badRequest("Choisissez une quantité valide.");
        ModePaiement mode = parseMode(req.modePaiement());
        if (o.getStatut() != OffreStatut.DISPONIBLE || o.getRestant() < 1 || o.getCommerce().getStatut() != CommerceStatut.VALIDE) {
            throw ApiException.conflict("Cette offre est épuisée.");
        }
        Promotion promo = req.codePromo() == null || req.codePromo().isBlank() ? null : promotions.use(req.codePromo());
        if (q > o.getRestant()) {
            throw ApiException.conflict("Il ne reste que " + o.getRestant() + " panier" + (o.getRestant() > 1 ? "s" : "") + " pour cette offre.");
        }
        o.setRestant(o.getRestant() - q);
        if (o.getRestant() == 0) o.setStatut(OffreStatut.EPUISEE);

        Reservation r = new Reservation();
        r.setOffre(o);
        r.setClient(users.getReferenceById(clientId));
        r.setQuantite(q);
        r.setPrixUnitaire(o.getPrixReduit());
        r.setPrixInitialUnitaire(o.getPrixInitial());
        BigDecimal sousTotal = o.getPrixReduit().multiply(BigDecimal.valueOf(q)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal reduction = promo == null ? BigDecimal.ZERO.setScale(2)
                : sousTotal.multiply(BigDecimal.valueOf(promo.getPourcentage())).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        r.setCodePromo(promo == null ? null : promo.getCode());
        r.setReduction(reduction);
        r.setTotal(sousTotal.subtract(reduction));
        r.setCommissionPct(parametres.commissionPct());
        r.setDateReservation(Instant.now(clock));
        r.setModePaiement(mode);
        r.setStatutPaiement(mode == ModePaiement.EN_LIGNE ? StatutPaiement.PAYE : StatutPaiement.EN_ATTENTE);
        r.setCodeRetrait(newCode());
        reservations.save(r);
        return mapper.reservation(reservations.findByIdAndClientId(r.getId(), clientId).orElseThrow(), false);
    }

    @Transactional(readOnly = true)
    public List<ReservationView> mesReservations(Long clientId) {
        return reservations.findByClientIdOrderByIdDesc(clientId).stream().map(r -> mapper.reservation(r, false)).toList();
    }

    @Transactional(readOnly = true)
    public ReservationView get(Long id, Long clientId) {
        return mapper.reservation(find(id, clientId), false);
    }

    @Transactional
    public ReservationView annuler(Long id, Long clientId) {
        Reservation r = find(id, clientId);
        Offre o = offres.findByIdForUpdate(r.getOffre().getId()).orElseThrow();
        if (r.getStatut() != StatutReservation.RESERVEE) throw ApiException.conflict("Cette réservation ne peut plus être annulée.");
        if (!policy.canCancel(r, o)) {
            throw ApiException.conflict("Le délai d'annulation est dépassé. " + policy.message());
        }
        cancel(r, o);
        promotions.release(r);
        return mapper.reservation(r, false);
    }

    @Transactional
    public ReservationView demanderRemboursement(Long id, Long clientId, String motifBrut) {
        Reservation r = find(id, clientId);
        String motif = motifBrut == null ? "" : motifBrut.trim();
        if (motif.length() < 5) throw ApiException.badRequest("Expliquez le motif de votre demande (5 caractères minimum).");
        if (motif.length() > 500) throw ApiException.badRequest("Le motif est trop long (500 caractères maximum).");
        if (r.getStatut() != StatutReservation.RETIREE) throw ApiException.conflict("Seule une commande retirée peut faire l'objet d'une demande de remboursement.");
        if (r.getStatutPaiement() != StatutPaiement.PAYE) throw ApiException.conflict("Cette commande n'a pas été payée ou a déjà été remboursée.");
        if (r.getDemandeRemboursement() != DemandeRemboursement.AUCUNE) throw ApiException.conflict("Une demande de remboursement existe déjà pour cette commande.");
        if (r.getReversement() != null) throw ApiException.conflict("Cette commande a déjà été reversée au commerçant : contactez le support.");
        r.setDemandeRemboursement(DemandeRemboursement.EN_ATTENTE);
        r.setMotifRemboursement(motif);
        return mapper.reservation(r, false);
    }

    static void cancel(Reservation r, Offre o) {
        r.setStatut(StatutReservation.ANNULEE);
        if (r.getStatutPaiement() == StatutPaiement.PAYE) r.setStatutPaiement(StatutPaiement.REMBOURSE);
        o.setRestant(Math.min(o.getQuantite(), o.getRestant() + r.getQuantite()));
        if (o.getStatut() == OffreStatut.EPUISEE && o.getRestant() > 0) o.setStatut(OffreStatut.DISPONIBLE);
    }

    private Reservation find(Long id, Long clientId) {
        return reservations.findByIdAndClientId(id, clientId)
                .orElseThrow(() -> ApiException.notFound("Cette commande n'existe pas."));
    }

    private static ModePaiement parseMode(String s) {
        try {
            return ModePaiement.valueOf(s);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw ApiException.badRequest("Choisissez un mode de paiement.");
        }
    }

    private String newCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder("AG-");
            for (int i = 0; i < 6; i++) sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            code = sb.toString();
        } while (reservations.existsByCodeRetrait(code));
        return code;
    }
}
