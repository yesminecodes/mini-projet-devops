package com.antigaspi.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Parametre {
    public static final String COMMISSION_PCT = "commissionPct";

    @Id
    @Column(length = 50)
    private String cle;

    @Column(nullable = false, length = 100)
    private String valeur;

    public Parametre(String cle, String valeur) {
        this.cle = cle;
        this.valeur = valeur;
    }
}
