package com.antigaspi.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Reversement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Commerce commerce;

    @Column(nullable = false)
    private Instant date = Instant.now();

    private int nbCommandes;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal montant;
}
