package com.antigaspi.repository;

import com.antigaspi.domain.Avis;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AvisRepository extends JpaRepository<Avis, Long> {

    interface RatingRow {
        Long getCommerceId();

        Double getMoyenne();

        Long getNb();
    }

    @Query("select a.commerce.id as commerceId, avg(a.note) as moyenne, count(a) as nb from Avis a group by a.commerce.id")
    List<RatingRow> ratings();

    @EntityGraph(attributePaths = "client")
    List<Avis> findByCommerceIdOrderByIdDesc(Long commerceId);

    @EntityGraph(attributePaths = {"client", "commerce"})
    List<Avis> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"client", "commerce"})
    List<Avis> findBySignaleTrueOrderByIdDesc();

    long countBySignaleTrue();

    Optional<Avis> findByClientIdAndCommerceId(Long clientId, Long commerceId);

    @Query("select a.commerce.id as commerceId, avg(a.note) as moyenne, count(a) as nb from Avis a where a.commerce.id = :id group by a.commerce.id")
    Optional<RatingRow> ratingFor(@Param("id") Long id);
}
