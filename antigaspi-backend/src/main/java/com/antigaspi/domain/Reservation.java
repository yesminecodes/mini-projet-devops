package com.antigaspi.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Offre offre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User client;

    @Column(nullable = false)
    private int quantite;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal prixUnitaire;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal prixInitialUnitaire;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(nullable = false)
    private Instant dateReservation = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ModePaiement modePaiement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutPaiement statutPaiement;

    @Column(nullable = false, unique = true, length = 20)
    private String codeRetrait;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutReservation statut = StatutReservation.RESERVEE;


    @Column(length = 20)
    private String codePromo;

    @Column(precision = 10, scale = 2)
    private BigDecimal reduction;

    @Column(precision = 5, scale = 2)
    private BigDecimal commissionPct;

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private DemandeRemboursement demandeRemboursement = DemandeRemboursement.AUCUNE;

    @Column(length = 500)
    private String motifRemboursement;

    @ManyToOne(fetch = FetchType.LAZY)
    private Reversement reversement;

    public DemandeRemboursement getDemandeRemboursement() {
        return demandeRemboursement == null ? DemandeRemboursement.AUCUNE : demandeRemboursement;
    }

    public void setDemandeRemboursement(DemandeRemboursement d) {
        this.demandeRemboursement = d;
    }

    public BigDecimal getReduction() {
        return reduction == null ? BigDecimal.ZERO.setScale(2) : reduction;
    }

    public BigDecimal getCommissionPct() {
        return commissionPct == null ? BigDecimal.ZERO : commissionPct;
    }

    private static BigDecimal money(BigDecimal v) {
        return v.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public BigDecimal brut() {
        return money(prixUnitaire.multiply(BigDecimal.valueOf(quantite)));
    }

    public BigDecimal commission() {
        return money(brut().multiply(getCommissionPct()).divide(BigDecimal.valueOf(100)));
    }

    public BigDecimal net() {
        return brut().subtract(commission());
    }

    public boolean aReverser() {
        return statut == StatutReservation.RETIREE && statutPaiement == StatutPaiement.PAYE
                && getDemandeRemboursement() != DemandeRemboursement.EN_ATTENTE && reversement == null;
    }
    public boolean enLigne() {
        return modePaiement != ModePaiement.SUR_PLACE;
    }
}
