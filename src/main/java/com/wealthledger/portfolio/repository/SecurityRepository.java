package com.wealthledger.portfolio.repository;

import com.wealthledger.portfolio.domain.Security;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecurityRepository extends JpaRepository<Security, String> {
}
