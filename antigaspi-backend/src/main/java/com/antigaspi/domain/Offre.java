package com.antigaspi.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Offre {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titre;

    @Column(length = 1000)
    private String description;

    @Column(length = 500)
    private String photo;

    @Column(nullable = false, length = 40)
    private String categorie;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "offre_regime", joinColumns = @JoinColumn(name = "offre_id"))
    @Column(name = "regime", length = 40)
    private List<String> regime = new ArrayList<>();

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal prixInitial;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal prixReduit;

    @Column(nullable = false)
    private int quantite;

    @Column(nullable = false)
    private int restant;

    @Column(nullable = false)
    private LocalTime debut;

    @Column(nullable = false)
    private LocalTime fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OffreStatut statut = OffreStatut.DISPONIBLE;

    @Column(nullable = false)
    private Instant dateCreation = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Commerce commerce;
}
