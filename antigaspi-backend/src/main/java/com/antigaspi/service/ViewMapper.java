package com.antigaspi.service;

import com.antigaspi.domain.*;
import com.antigaspi.repository.AvisRepository;
import com.antigaspi.web.Dtos.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ViewMapper {
    public record Rating(Double moyenne, long nb) {
        static final Rating NONE = new Rating(null, 0);
    }

    private final AvisRepository avis;

    public ViewMapper(AvisRepository avis) {
        this.avis = avis;
    }

    private static Rating round(Double avg, long nb) {
        return new Rating(avg == null ? null : Math.round(avg * 10) / 10.0, nb);
    }

    public Map<Long, Rating> ratings() {
        Map<Long, Rating> map = new HashMap<>();
        avis.ratings().forEach(r -> map.put(r.getCommerceId(), round(r.getMoyenne(), r.getNb())));
        return map;
    }

    public Map<Long, Rating> ratingOf(Long commerceId) {
        Map<Long, Rating> map = new HashMap<>();
        avis.ratingFor(commerceId).ifPresent(r -> map.put(commerceId, round(r.getMoyenne(), r.getNb())));
        return map;
    }

    public CommerceView commerce(Commerce c, Map<Long, Rating> ratings, List<OffreView> offres) {
        Rating r = ratings.getOrDefault(c.getId(), Rating.NONE);
        return new CommerceView(c.getId(), c.getNom(), c.getAdresse(), c.getHoraires(), c.getLat(), c.getLng(),
                c.getStatut().name(), r.moyenne(), r.nb(), offres);
    }

    public OffreView offre(Offre o, Map<Long, Rating> ratings) {
        return offre(o, ratings, null);
    }

    public OffreView offre(Offre o, Map<Long, Rating> ratings, Integer reservationsAnnulees) {
        return new OffreView(o.getId(), o.getTitre(), o.getDescription(), emptyToNull(o.getPhoto()), o.getCategorie(),
                List.copyOf(o.getRegime()), o.getPrixInitial(), o.getPrixReduit(), o.getQuantite(), o.getRestant(),
                o.getDebut().toString(), o.getFin().toString(), o.getStatut().name(),
                commerce(o.getCommerce(), ratings, null), reservationsAnnulees);
    }

    public ReservationView reservation(Reservation r, boolean withClient) {
        Offre o = r.getOffre();
        Commerce c = o.getCommerce();
        User u = r.getClient();
        return new ReservationView(r.getId(), o.getId(), c.getId(), u.getId(), r.getQuantite(), r.getPrixUnitaire(),
                r.getPrixInitialUnitaire(), r.getTotal(), r.getDateReservation(), r.getModePaiement().name(),
                r.getStatutPaiement().name(), r.getCodeRetrait(), r.getStatut().name(),
                new OffreRef(o.getId(), o.getTitre(), o.getDebut().toString(), o.getFin().toString(), List.copyOf(o.getRegime())),
                new CommerceRef(c.getId(), c.getNom(), c.getAdresse()),
                withClient ? new ClientRef(u.getPrenom(), u.getNom(), u.getTelephone()) : null,
                r.getCodePromo(), r.getReduction(), r.getDemandeRemboursement().name(), r.getMotifRemboursement(),
                r.getReversement() != null);
    }

    public AvisView avis(Avis a) {
        return new AvisView(a.getId(), a.getClient().auteurPublic(), a.getNote(), a.getCommentaire(), a.getDateAvis());
    }

    public AvisCommercantView avisCommercant(Avis a) {
        return new AvisCommercantView(a.getId(), a.getClient().auteurPublic(), a.getNote(), a.getCommentaire(), a.getDateAvis(), a.isSignale());
    }

    public UtilisateurView utilisateur(User u) {
        return new UtilisateurView(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getRole().name());
    }

    private static String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
