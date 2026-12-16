package com.wealthledger.portfolio.repository;

import com.wealthledger.portfolio.domain.Advisor;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdvisorRepository extends JpaRepository<Advisor, Long> {
    Optional<Advisor> findByEmail(String email);

    boolean existsByEmail(String email);
}
