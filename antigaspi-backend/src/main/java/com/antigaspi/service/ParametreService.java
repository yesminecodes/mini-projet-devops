package com.antigaspi.service;

import com.antigaspi.domain.Parametre;
import com.antigaspi.repository.ParametreRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParametreService {
    static final BigDecimal DEFAULT_COMMISSION = new BigDecimal("10");
    private final ParametreRepository repo;

    public ParametreService(ParametreRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public BigDecimal commissionPct() {
        return repo.findById(Parametre.COMMISSION_PCT).map(p -> new BigDecimal(p.getValeur())).orElse(DEFAULT_COMMISSION);
    }

    @Transactional
    public void setCommissionPct(BigDecimal pct) {
        repo.save(new Parametre(Parametre.COMMISSION_PCT, pct.stripTrailingZeros().toPlainString()));
    }
}
