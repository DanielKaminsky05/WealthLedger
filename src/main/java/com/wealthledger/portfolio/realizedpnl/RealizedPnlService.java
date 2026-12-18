package com.wealthledger.portfolio.realizedpnl;

import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.RealizedPnl;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.realizedpnl.RealizedPnlDtos.AccountRealizedPnlResponse;
import com.wealthledger.portfolio.realizedpnl.RealizedPnlDtos.RealizedPnlResponse;
import com.wealthledger.portfolio.repository.AccountRepository;
import com.wealthledger.portfolio.repository.RealizedPnlRepository;
import com.wealthledger.portfolio.security.AccessGuard;
import com.wealthledger.portfolio.security.CurrentUser;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RealizedPnlService {

    private final AccountRepository accountRepository;
    private final RealizedPnlRepository realizedPnlRepository;
    private final AccessGuard accessGuard;
    private final CurrentUser currentUser;

    public RealizedPnlService(AccountRepository accountRepository,
                              RealizedPnlRepository realizedPnlRepository,
                              AccessGuard accessGuard,
                              CurrentUser currentUser) {
        this.accountRepository = accountRepository;
        this.realizedPnlRepository = realizedPnlRepository;
        this.accessGuard = accessGuard;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public AccountRealizedPnlResponse getForAccount(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> NotFoundException.of("Account", accountId));
        accessGuard.checkAccountAccess(account, currentUser.require());

        List<RealizedPnl> ledger = realizedPnlRepository.findByAccountIdOrderBySettledAtDesc(accountId);
        BigDecimal total = ledger.stream()
                .map(RealizedPnl::getRealizedPnl)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<RealizedPnlResponse> entries = ledger.stream().map(RealizedPnlResponse::from).toList();
        return new AccountRealizedPnlResponse(accountId, total, entries);
    }
}
