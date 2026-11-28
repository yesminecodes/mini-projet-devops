package com.antigaspi.repository;

import com.antigaspi.domain.Reversement;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReversementRepository extends JpaRepository<Reversement, Long> {
    @EntityGraph(attributePaths = "commerce")
    List<Reversement> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = "commerce")
    List<Reversement> findByCommerceIdOrderByIdDesc(Long commerceId);
}
