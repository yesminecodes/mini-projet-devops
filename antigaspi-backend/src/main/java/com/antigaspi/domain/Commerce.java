package com.antigaspi.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Commerce {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String adresse;

    private String horaires;

    @Column(length = 500)
    private String photos;

    private double lat;
    private double lng;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CommerceStatut statut = CommerceStatut.EN_ATTENTE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User commercant;
}
