package com.antigaspi.repository;

import com.antigaspi.domain.Offre;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OffreRepository extends JpaRepository<Offre, Long> {

    @Query("""
            select o from Offre o join fetch o.commerce c
            where o.statut = com.antigaspi.domain.OffreStatut.DISPONIBLE and o.restant > 0
              and c.statut = com.antigaspi.domain.CommerceStatut.VALIDE
            order by o.id
            """)
    List<Offre> findPubliques();

    @Query("select o from Offre o join fetch o.commerce where o.id = :id")
    Optional<Offre> findWithCommerce(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Offre o join fetch o.commerce where o.id = :id")
    Optional<Offre> findByIdForUpdate(@Param("id") Long id);

    @Query("select o from Offre o join fetch o.commerce where o.commerce.id = :commerceId order by o.id desc")
    List<Offre> findByCommerce(@Param("commerceId") Long commerceId);

    @Query("""
            select o from Offre o join fetch o.commerce
            where o.commerce.id = :commerceId
              and o.statut = com.antigaspi.domain.OffreStatut.DISPONIBLE and o.restant > 0
            order by o.id
            """)
    List<Offre> findDisponiblesByCommerce(@Param("commerceId") Long commerceId);
}
