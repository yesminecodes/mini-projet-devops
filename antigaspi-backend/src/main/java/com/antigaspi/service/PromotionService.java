package com.antigaspi.service;

import com.antigaspi.domain.Promotion;
import com.antigaspi.domain.Reservation;
import com.antigaspi.repository.PromotionRepository;
import com.antigaspi.web.ApiException;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PromotionService {
    private final PromotionRepository promotions;
    private final Clock clock;

    public PromotionService(PromotionRepository promotions, Clock clock) {
        this.promotions = promotions;
        this.clock = clock;
    }

    static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase();
    }

    @Transactional(readOnly = true)
    public Promotion check(String code) {
        return verify(promotions.findByCode(normalize(code)).orElse(null));
    }

    @Transactional
    public Promotion use(String code) {
        Promotion p = verify(promotions.findByCodeForUpdate(normalize(code)).orElse(null));
        p.setUtilisations(p.getUtilisations() + 1);
        return p;
    }

    @Transactional
    public void release(Reservation r) {
        if (r.getCodePromo() == null) return;
        promotions.findByCodeForUpdate(r.getCodePromo()).ifPresent(p -> {
            if (p.getUtilisations() > 0) p.setUtilisations(p.getUtilisations() - 1);
        });
    }

    private Promotion verify(Promotion p) {
        if (p == null) throw ApiException.notFound("Ce code promo n'est pas valide.");
        if (!p.isActif()) throw ApiException.conflict("Ce code promo n'est plus actif.");
        if (p.getDateFin() != null && p.getDateFin().isBefore(LocalDate.now(clock))) throw ApiException.conflict("Ce code promo a expiré.");
        if (p.getMaxUtilisations() != null && p.getUtilisations() >= p.getMaxUtilisations()) {
            throw ApiException.conflict("Ce code promo a atteint sa limite d'utilisation.");
        }
        return p;
    }
}
