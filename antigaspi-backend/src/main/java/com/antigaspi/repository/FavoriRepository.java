package com.antigaspi.repository;

import com.antigaspi.domain.Favori;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriRepository extends JpaRepository<Favori, Long> {
    @EntityGraph(attributePaths = "commerce")
    List<Favori> findByClientIdOrderByIdDesc(Long clientId);

    boolean existsByClientIdAndCommerceId(Long clientId, Long commerceId);

    void deleteByClientIdAndCommerceId(Long clientId, Long commerceId);
}
