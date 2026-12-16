package com.wealthledger.portfolio.repository;

import com.wealthledger.portfolio.domain.Position;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PositionRepository extends JpaRepository<Position, Long> {

    List<Position> findByAccountId(Long accountId);

    Optional<Position> findByAccountIdAndSymbol(Long accountId, String symbol);
}
