package com.antigaspi.repository;

import com.antigaspi.domain.Role;
import com.antigaspi.domain.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    java.util.List<User> findAllByOrderByIdDesc();

    long countByRole(Role role);
}
