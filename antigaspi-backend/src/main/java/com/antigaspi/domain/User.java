package com.antigaspi.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "utilisateur")
@Getter
@Setter
@NoArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String prenom;

    private String telephone;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private Instant dateInscription = Instant.now();

    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private Boolean actif = Boolean.TRUE;

    public boolean isActif() {
        return actif == null || actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public String auteurPublic() {
        return prenom + " " + nom.charAt(0) + ".";
    }
}
