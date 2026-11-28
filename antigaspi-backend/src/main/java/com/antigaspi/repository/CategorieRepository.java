package com.antigaspi.repository;

import com.antigaspi.domain.Categorie;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategorieRepository extends JpaRepository<Categorie, Long> {
    List<Categorie> findAllByOrderByIdAsc();

    List<Categorie> findByActifTrueOrderByIdAsc();

    boolean existsByNomIgnoreCase(String nom);

    boolean existsByNomAndActifTrue(String nom);
}
