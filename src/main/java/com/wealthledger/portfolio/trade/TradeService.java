package com.wealthledger.portfolio.trade;

import com.wealthledger.portfolio.audit.AuditService;
import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.Position;
import com.wealthledger.portfolio.domain.RealizedPnl;
import com.wealthledger.portfolio.domain.Trade;
import com.wealthledger.portfolio.domain.TradeSide;
import com.wealthledger.portfolio.domain.TradeStatus;
import com.wealthledger.portfolio.error.BusinessRuleException;
import com.wealthledger.portfolio.error.ConflictException;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.repository.AccountRepository;
import com.wealthledger.portfolio.repository.PositionRepository;
import com.wealthledger.portfolio.repository.RealizedPnlRepository;
import com.wealthledger.portfolio.repository.SecurityRepository;
import com.wealthledger.portfolio.repository.TradeRepository;
import com.wealthledger.portfolio.security.AccessGuard;
import com.wealthledger.portfolio.security.CurrentUser;
import com.wealthledger.portfolio.trade.TradeDtos.TradeRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Places and settles {@link Trade}s, enforcing cash/position rules and keeping
 * account cash balances and {@link Position}s consistent. Audit-logged on every write.
 */
@Service
public class TradeService {

    private static final int MONEY_SCALE = 4;

    private final AccountRepository accountRepository;
    private final TradeRepository tradeRepository;
    private final PositionRepository positionRepository;
    private final SecurityRepository securityRepository;
    private final RealizedPnlRepository realizedPnlRepository;
    private final AccessGuard accessGuard;
    private final CurrentUser currentUser;
    private final AuditService auditService;

    public TradeService(
            AccountRepository accountRepository,
            TradeRepository tradeRepository,
            PositionRepository positionRepository,
            SecurityRepository securityRepository,
            RealizedPnlRepository realizedPnlRepository,
            AccessGuard accessGuard,
            CurrentUser currentUser,
            AuditService auditService) {
        this.accountRepository = accountRepository;
        this.tradeRepository = tradeRepository;
        this.positionRepository = positionRepository;
        this.securityRepository = securityRepository;
        this.realizedPnlRepository = realizedPnlRepository;
        this.accessGuard = accessGuard;
        this.currentUser = currentUser;
        this.auditService = auditService;
    }

    @Transactional
    public Trade placeTrade(Long accountId, TradeRequest request) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> NotFoundException.of("Account", accountId));
        accessGuard.checkAccountAccess(account, currentUser.require());

        if (!securityRepository.existsById(request.symbol())) {
            throw NotFoundException.of("Security", request.symbol());
        }

        validateTrade(account, accountId, request.side(), request.symbol(),
                request.quantity(), request.price());

        Trade trade = new Trade(account, request.symbol(), request.side(),
                request.quantity(), request.price(), request.tradeDate());
        trade.setStatus(TradeStatus.PENDING);
        Trade saved = tradeRepository.save(trade);
        auditService.record("PLACE", "Trade", saved.getId());
        return saved;
    }

    @Transactional
    public Trade settle(Long tradeId) {
        Trade trade = tradeRepository.findById(tradeId)
                .orElseThrow(() -> NotFoundException.of("Trade", tradeId));
        accessGuard.checkAccountAccess(trade.getAccount(), currentUser.require());

        if (trade.getStatus() != TradeStatus.PENDING) {
            throw new ConflictException(
                    "Trade " + trade.getId() + " is not PENDING (status=" + trade.getStatus() + ")");
        }

        Account account = trade.getAccount();
        Long accountId = account.getId();

        // Re-validate funds/position at settlement to stay safe.
        validateTrade(account, accountId, trade.getSide(), trade.getSymbol(),
                trade.getQuantity(), trade.getPrice());

        BigDecimal gross = trade.grossAmount();

        if (trade.getSide() == TradeSide.BUY) {
            account.setCashBalance(account.getCashBalance().subtract(gross));
            Optional<Position> existing =
                    positionRepository.findByAccountIdAndSymbol(accountId, trade.getSymbol());
            if (existing.isPresent()) {
                Position position = existing.get();
                BigDecimal newQty = position.getQuantity().add(trade.getQuantity());
                BigDecimal newAvgCost = position.costBasis().add(gross)
                        .divide(newQty, MONEY_SCALE, RoundingMode.HALF_UP);
                position.setQuantity(newQty);
                position.setAvgCost(newAvgCost);
                positionRepository.save(position);
            } else {
                positionRepository.save(new Position(
                        account, trade.getSymbol(), trade.getQuantity(), trade.getPrice()));
            }
        } else {
            account.setCashBalance(account.getCashBalance().add(gross));
            Position position = positionRepository.findByAccountIdAndSymbol(accountId, trade.getSymbol())
                    .orElseThrow(() -> new BusinessRuleException("INSUFFICIENT_POSITION",
                            "No position in " + trade.getSymbol() + " for account " + accountId));

            // Realized P&L versus the average cost of the shares being sold.
            BigDecimal costBasis = position.getAvgCost().multiply(trade.getQuantity())
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            BigDecimal proceeds = gross.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            BigDecimal realized = proceeds.subtract(costBasis);
            realizedPnlRepository.save(new RealizedPnl(account, trade.getSymbol(), trade.getId(),
                    trade.getQuantity(), proceeds, costBasis, realized));

            BigDecimal newQty = position.getQuantity().subtract(trade.getQuantity());
            if (newQty.compareTo(BigDecimal.ZERO) == 0) {
                positionRepository.delete(position);
            } else {
                position.setQuantity(newQty);
                positionRepository.save(position);
            }
        }

        trade.setStatus(TradeStatus.SETTLED);
        accountRepository.save(account);
        Trade saved = tradeRepository.save(trade);
        auditService.record("SETTLE", "Trade", saved.getId());
        return saved;
    }

    @Transactional(readOnly = true)
    public Trade get(Long tradeId) {
        Trade trade = tradeRepository.findById(tradeId)
                .orElseThrow(() -> NotFoundException.of("Trade", tradeId));
        accessGuard.checkAccountAccess(trade.getAccount(), currentUser.require());
        return trade;
    }

    @Transactional(readOnly = true)
    public Page<Trade> listByAccount(Long accountId, Pageable pageable) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> NotFoundException.of("Account", accountId));
        accessGuard.checkAccountAccess(account, currentUser.require());
        return tradeRepository.findByAccountId(accountId, pageable);
    }

    private void validateTrade(Account account, Long accountId, TradeSide side, String symbol,
                               BigDecimal quantity, BigDecimal price) {
        if (side == TradeSide.BUY) {
            BigDecimal gross = quantity.multiply(price);
            if (gross.compareTo(account.getCashBalance()) > 0) {
                throw new BusinessRuleException("INSUFFICIENT_CASH",
                        "Insufficient cash: need " + gross + " but account " + accountId
                                + " has " + account.getCashBalance());
            }
        } else {
            Position position = positionRepository.findByAccountIdAndSymbol(accountId, symbol)
                    .orElse(null);
            if (position == null || position.getQuantity().compareTo(quantity) < 0) {
                BigDecimal held = position == null ? BigDecimal.ZERO : position.getQuantity();
                throw new BusinessRuleException("INSUFFICIENT_POSITION",
                        "Insufficient position in " + symbol + ": need " + quantity
                                + " but account " + accountId + " holds " + held);
            }
        }
    }
}
