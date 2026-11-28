package com.antigaspi.service;

import com.antigaspi.domain.Avis;
import com.antigaspi.domain.StatutReservation;
import com.antigaspi.repository.AvisRepository;
import com.antigaspi.repository.CommerceRepository;
import com.antigaspi.repository.ReservationRepository;
import com.antigaspi.repository.UserRepository;
import com.antigaspi.web.ApiException;
import com.antigaspi.web.Dtos.AvisRequest;
import com.antigaspi.web.Dtos.AvisView;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvisService {
    private final AvisRepository avis;
    private final CommerceRepository commerces;
    private final ReservationRepository reservations;
    private final UserRepository users;
    private final ViewMapper mapper;
    private final Clock clock;

    public AvisService(AvisRepository avis, CommerceRepository commerces, ReservationRepository reservations,
                       UserRepository users, ViewMapper mapper, Clock clock) {
        this.avis = avis;
        this.commerces = commerces;
        this.reservations = reservations;
        this.users = users;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AvisView> list(Long commerceId) {
        return avis.findByCommerceIdOrderByIdDesc(commerceId).stream().map(mapper::avis).toList();
    }

    @Transactional
    public AvisView publier(Long clientId, Long commerceId, AvisRequest req) {
        var commerce = commerces.findById(commerceId).orElseThrow(() -> ApiException.notFound("Ce commerce n'existe pas."));
        Integer note = req.note();
        if (note == null || note < 1 || note > 5) throw ApiException.badRequest("Choisissez une note de 1 à 5.");
        String commentaire = req.commentaire() == null ? "" : req.commentaire().trim();
        if (commentaire.length() > 1000) throw ApiException.badRequest("Le commentaire est trop long (1000 caractères maximum).");
        if (!reservations.existsByClientIdAndOffreCommerceIdAndStatut(clientId, commerceId, StatutReservation.RETIREE)) {
            throw ApiException.forbidden("Vous pouvez donner un avis après avoir retiré une commande chez ce commerçant.");
        }
        Avis a = avis.findByClientIdAndCommerceId(clientId, commerceId).orElseGet(Avis::new);
        a.setCommerce(commerce);
        a.setClient(users.getReferenceById(clientId));
        a.setNote(note);
        a.setCommentaire(commentaire);
        a.setDateAvis(Instant.now(clock));
        avis.save(a);
        return mapper.avis(avis.findByClientIdAndCommerceId(clientId, commerceId).orElseThrow());
    }
}
