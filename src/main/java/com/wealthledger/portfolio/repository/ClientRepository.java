package com.wealthledger.portfolio.repository;

import com.wealthledger.portfolio.domain.Client;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Page<Client> findByAdvisorId(Long advisorId, Pageable pageable);

    Optional<Client> findByIdAndAdvisorId(Long id, Long advisorId);
}
