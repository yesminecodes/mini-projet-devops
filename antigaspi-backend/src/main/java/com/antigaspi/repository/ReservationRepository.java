package com.antigaspi.repository;

import com.antigaspi.domain.Reservation;
import com.antigaspi.domain.StatutReservation;
import com.antigaspi.domain.DemandeRemboursement;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @EntityGraph(attributePaths = {"offre", "offre.commerce", "client"})
    List<Reservation> findByClientIdOrderByIdDesc(Long clientId);

    @EntityGraph(attributePaths = {"offre", "offre.commerce", "client"})
    Optional<Reservation> findByIdAndClientId(Long id, Long clientId);

    @EntityGraph(attributePaths = {"offre", "offre.commerce", "client"})
    List<Reservation> findByOffreCommerceIdOrderByIdDesc(Long commerceId);

    @EntityGraph(attributePaths = {"offre", "offre.commerce", "client"})
    Optional<Reservation> findByCodeRetraitAndOffreCommerceId(String codeRetrait, Long commerceId);

    @EntityGraph(attributePaths = {"offre", "offre.commerce", "client"})
    List<Reservation> findByOffreIdAndStatut(Long offreId, StatutReservation statut);

    @EntityGraph(attributePaths = {"offre", "offre.commerce", "client"})
    List<Reservation> findByStatut(StatutReservation statut);

    @EntityGraph(attributePaths = {"offre", "offre.commerce", "client"})
    List<Reservation> findByDemandeRemboursementInOrderByIdDesc(java.util.Collection<DemandeRemboursement> etats);

    long countByDemandeRemboursement(DemandeRemboursement etat);

    boolean existsByCodeRetrait(String codeRetrait);

    boolean existsByClientIdAndOffreCommerceIdAndStatut(Long clientId, Long commerceId, StatutReservation statut);
}