package com.wealthledger.portfolio.repository;

import com.wealthledger.portfolio.domain.Account;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Page<Account> findByClientId(Long clientId, Pageable pageable);

    Page<Account> findByClientAdvisorId(Long advisorId, Pageable pageable);
}
