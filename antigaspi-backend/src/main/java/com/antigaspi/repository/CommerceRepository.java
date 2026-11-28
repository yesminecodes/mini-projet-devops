package com.antigaspi.repository;

import com.antigaspi.domain.Commerce;
import com.antigaspi.domain.CommerceStatut;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CommerceRepository extends JpaRepository<Commerce, Long> {
    Optional<Commerce> findByCommercantId(Long commercantId);

    List<Commerce> findByStatutOrderByIdDesc(CommerceStatut statut);

    List<Commerce> findAllByOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commerce c where c.id = :id")
    java.util.Optional<Commerce> findByIdForUpdate(@Param("id") Long id);

    long countByStatut(CommerceStatut statut);
}
