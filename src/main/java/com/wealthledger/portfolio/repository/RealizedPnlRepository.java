package com.wealthledger.portfolio.repository;

import com.wealthledger.portfolio.domain.RealizedPnl;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RealizedPnlRepository extends JpaRepository<RealizedPnl, Long> {

    List<RealizedPnl> findByAccountIdOrderBySettledAtDesc(Long accountId);
}
