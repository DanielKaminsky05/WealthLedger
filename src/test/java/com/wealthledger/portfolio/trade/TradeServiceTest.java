package com.wealthledger.portfolio.trade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wealthledger.portfolio.TestEntities;
import com.wealthledger.portfolio.audit.AuditService;
import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.Advisor;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.Position;
import com.wealthledger.portfolio.domain.RiskProfile;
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
import com.wealthledger.portfolio.security.UserPrincipal;
import com.wealthledger.portfolio.trade.TradeDtos.TradeRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TradeServiceTest {

    private static final Long ACCOUNT_ID = 100L;
    private static final String SYMBOL = "ABC";
    private static final LocalDate TRADE_DATE = LocalDate.of(2026, 12, 16);

    @Mock private AccountRepository accountRepository;
    @Mock private TradeRepository tradeRepository;
    @Mock private PositionRepository positionRepository;
    @Mock private SecurityRepository securityRepository;
    @Mock private RealizedPnlRepository realizedPnlRepository;
    @Mock private AccessGuard accessGuard;
    @Mock private CurrentUser currentUser;
    @Mock private AuditService auditService;

    @InjectMocks private TradeService tradeService;

    private Account account;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        Advisor advisor = TestEntities.advisor(1L, "Adv");
        Client client = TestEntities.client(10L, advisor, RiskProfile.BALANCED);
        account = TestEntities.account(ACCOUNT_ID, client, new BigDecimal("10000.0000"));
        principal = TestEntities.admin();
    }

    private TradeRequest request(TradeSide side, String qty, String price) {
        return new TradeRequest(SYMBOL, side, new BigDecimal(qty), new BigDecimal(price), TRADE_DATE);
    }

    // --- placeTrade -----------------------------------------------------------------------

    @Test
    void placeTradeBuySucceedsWhenCashSufficient() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        when(securityRepository.existsById(SYMBOL)).thenReturn(true);
        when(tradeRepository.save(any(Trade.class))).thenAnswer(inv -> inv.getArgument(0));

        Trade result = tradeService.placeTrade(ACCOUNT_ID, request(TradeSide.BUY, "10", "50"));

        assertThat(result.getStatus()).isEqualTo(TradeStatus.PENDING);
        assertThat(result.getSide()).isEqualTo(TradeSide.BUY);
        assertThat(result.getSymbol()).isEqualTo(SYMBOL);
        assertThat(result.getQuantity()).isEqualByComparingTo("10");
        assertThat(result.getPrice()).isEqualByComparingTo("50");

        ArgumentCaptor<Trade> captor = ArgumentCaptor.forClass(Trade.class);
        verify(tradeRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(TradeStatus.PENDING);
    }

    @Test
    void placeTradeBuyThrowsInsufficientCash() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        when(securityRepository.existsById(SYMBOL)).thenReturn(true);

        // 500 * 50 = 25000 > 10000 cash
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> tradeService.placeTrade(ACCOUNT_ID, request(TradeSide.BUY, "500", "50")));

        assertThat(ex.getCode()).isEqualTo("INSUFFICIENT_CASH");
        verify(tradeRepository, never()).save(any());
        verify(auditService, never()).record(any(), any(), any());
    }

    @Test
    void placeTradeSellSucceedsWhenPositionSufficient() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        when(securityRepository.existsById(SYMBOL)).thenReturn(true);
        Position position = TestEntities.position(5L, account, SYMBOL,
                new BigDecimal("40"), new BigDecimal("30"));
        when(positionRepository.findByAccountIdAndSymbol(ACCOUNT_ID, SYMBOL))
                .thenReturn(Optional.of(position));
        when(tradeRepository.save(any(Trade.class))).thenAnswer(inv -> inv.getArgument(0));

        Trade result = tradeService.placeTrade(ACCOUNT_ID, request(TradeSide.SELL, "10", "55"));

        assertThat(result.getStatus()).isEqualTo(TradeStatus.PENDING);
        assertThat(result.getSide()).isEqualTo(TradeSide.SELL);
        verify(tradeRepository).save(any(Trade.class));
    }

    @Test
    void placeTradeSellThrowsInsufficientPositionWhenNoPosition() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        when(securityRepository.existsById(SYMBOL)).thenReturn(true);
        when(positionRepository.findByAccountIdAndSymbol(ACCOUNT_ID, SYMBOL))
                .thenReturn(Optional.empty());

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> tradeService.placeTrade(ACCOUNT_ID, request(TradeSide.SELL, "10", "55")));

        assertThat(ex.getCode()).isEqualTo("INSUFFICIENT_POSITION");
        verify(tradeRepository, never()).save(any());
    }

    @Test
    void placeTradeSellThrowsInsufficientPositionWhenQuantityTooLow() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        when(securityRepository.existsById(SYMBOL)).thenReturn(true);
        Position position = TestEntities.position(5L, account, SYMBOL,
                new BigDecimal("5"), new BigDecimal("30"));
        when(positionRepository.findByAccountIdAndSymbol(ACCOUNT_ID, SYMBOL))
                .thenReturn(Optional.of(position));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> tradeService.placeTrade(ACCOUNT_ID, request(TradeSide.SELL, "10", "55")));

        assertThat(ex.getCode()).isEqualTo("INSUFFICIENT_POSITION");
    }

    @Test
    void placeTradeThrowsNotFoundWhenAccountMissing() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> tradeService.placeTrade(ACCOUNT_ID, request(TradeSide.BUY, "1", "1")));

        verify(accessGuard, never()).checkAccountAccess(any(), any());
    }

    @Test
    void placeTradeThrowsNotFoundWhenSecurityMissing() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        when(securityRepository.existsById(SYMBOL)).thenReturn(false);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> tradeService.placeTrade(ACCOUNT_ID, request(TradeSide.BUY, "1", "1")));

        assertThat(ex.getMessage()).contains("Security");
        verify(tradeRepository, never()).save(any());
    }

    @Test
    void placeTradeChecksAccessAndAudits() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        when(securityRepository.existsById(SYMBOL)).thenReturn(true);
        Trade saved = TestEntities.trade(77L, account, SYMBOL, TradeSide.BUY,
                new BigDecimal("10"), new BigDecimal("50"));
        when(tradeRepository.save(any(Trade.class))).thenReturn(saved);

        tradeService.placeTrade(ACCOUNT_ID, request(TradeSide.BUY, "10", "50"));

        verify(accessGuard).checkAccountAccess(account, principal);
        verify(auditService).record("PLACE", "Trade", 77L);
    }

    // --- settle ---------------------------------------------------------------------------

    @Test
    void settleBuyDecrementsCashAndUpsertsPositionWithWeightedAvgCost() {
        Trade trade = TestEntities.trade(77L, account, SYMBOL, TradeSide.BUY,
                new BigDecimal("10"), new BigDecimal("50")); // gross = 500
        when(tradeRepository.findById(77L)).thenReturn(Optional.of(trade));
        when(currentUser.require()).thenReturn(principal);
        // existing position: qty 10 @ avg 40 -> costBasis 400
        Position existing = TestEntities.position(5L, account, SYMBOL,
                new BigDecimal("10"), new BigDecimal("40"));
        when(positionRepository.findByAccountIdAndSymbol(ACCOUNT_ID, SYMBOL))
                .thenReturn(Optional.of(existing));
        when(tradeRepository.save(any(Trade.class))).thenAnswer(inv -> inv.getArgument(0));

        tradeService.settle(77L);

        // cash: 10000 - 500 = 9500
        ArgumentCaptor<Account> accCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(accCaptor.capture());
        assertThat(accCaptor.getValue().getCashBalance()).isEqualByComparingTo("9500");

        // new qty = 20, new avg = (400 + 500) / 20 = 45
        ArgumentCaptor<Position> posCaptor = ArgumentCaptor.forClass(Position.class);
        verify(positionRepository).save(posCaptor.capture());
        assertThat(posCaptor.getValue().getQuantity()).isEqualByComparingTo("20");
        assertThat(posCaptor.getValue().getAvgCost()).isEqualByComparingTo("45");
    }

    @Test
    void settleBuyCreatesNewPositionWhenNoneExists() {
        Trade trade = TestEntities.trade(78L, account, SYMBOL, TradeSide.BUY,
                new BigDecimal("4"), new BigDecimal("25")); // gross = 100
        when(tradeRepository.findById(78L)).thenReturn(Optional.of(trade));
        when(currentUser.require()).thenReturn(principal);
        when(positionRepository.findByAccountIdAndSymbol(ACCOUNT_ID, SYMBOL))
                .thenReturn(Optional.empty());
        when(tradeRepository.save(any(Trade.class))).thenAnswer(inv -> inv.getArgument(0));

        tradeService.settle(78L);

        ArgumentCaptor<Position> posCaptor = ArgumentCaptor.forClass(Position.class);
        verify(positionRepository).save(posCaptor.capture());
        assertThat(posCaptor.getValue().getQuantity()).isEqualByComparingTo("4");
        assertThat(posCaptor.getValue().getAvgCost()).isEqualByComparingTo("25");
        assertThat(account.getCashBalance()).isEqualByComparingTo("9900");
    }

    @Test
    void settleSellIncrementsCashAndDecrementsPositionQuantity() {
        Trade trade = TestEntities.trade(79L, account, SYMBOL, TradeSide.SELL,
                new BigDecimal("10"), new BigDecimal("60")); // gross = 600
        when(tradeRepository.findById(79L)).thenReturn(Optional.of(trade));
        when(currentUser.require()).thenReturn(principal);
        Position existing = TestEntities.position(5L, account, SYMBOL,
                new BigDecimal("40"), new BigDecimal("30"));
        when(positionRepository.findByAccountIdAndSymbol(ACCOUNT_ID, SYMBOL))
                .thenReturn(Optional.of(existing));
        when(tradeRepository.save(any(Trade.class))).thenAnswer(inv -> inv.getArgument(0));

        tradeService.settle(79L);

        ArgumentCaptor<Account> accCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(accCaptor.capture());
        assertThat(accCaptor.getValue().getCashBalance()).isEqualByComparingTo("10600");

        ArgumentCaptor<Position> posCaptor = ArgumentCaptor.forClass(Position.class);
        verify(positionRepository).save(posCaptor.capture());
        assertThat(posCaptor.getValue().getQuantity()).isEqualByComparingTo("30");
        verify(positionRepository, never()).delete(any());
    }

    @Test
    void settleSellDeletesPositionWhenQuantityReachesZero() {
        Trade trade = TestEntities.trade(80L, account, SYMBOL, TradeSide.SELL,
                new BigDecimal("40"), new BigDecimal("60"));
        when(tradeRepository.findById(80L)).thenReturn(Optional.of(trade));
        when(currentUser.require()).thenReturn(principal);
        Position existing = TestEntities.position(5L, account, SYMBOL,
                new BigDecimal("40"), new BigDecimal("30"));
        when(positionRepository.findByAccountIdAndSymbol(ACCOUNT_ID, SYMBOL))
                .thenReturn(Optional.of(existing));
        when(tradeRepository.save(any(Trade.class))).thenAnswer(inv -> inv.getArgument(0));

        tradeService.settle(80L);

        verify(positionRepository).delete(existing);
        verify(positionRepository, never()).save(any());
    }

    @Test
    void settleThrowsConflictWhenTradeNotPending() {
        Trade trade = TestEntities.trade(81L, account, SYMBOL, TradeSide.BUY,
                new BigDecimal("10"), new BigDecimal("50"));
        trade.setStatus(TradeStatus.SETTLED);
        when(tradeRepository.findById(81L)).thenReturn(Optional.of(trade));
        when(currentUser.require()).thenReturn(principal);

        assertThrows(ConflictException.class, () -> tradeService.settle(81L));

        verify(accountRepository, never()).save(any());
        verify(tradeRepository, never()).save(any());
    }

    @Test
    void settleThrowsNotFoundWhenTradeMissing() {
        when(tradeRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> tradeService.settle(999L));

        verify(accessGuard, never()).checkAccountAccess(any(), any());
    }

    @Test
    void settleSetsStatusSettledAndAudits() {
        Trade trade = TestEntities.trade(82L, account, SYMBOL, TradeSide.BUY,
                new BigDecimal("2"), new BigDecimal("10")); // gross = 20
        when(tradeRepository.findById(82L)).thenReturn(Optional.of(trade));
        when(currentUser.require()).thenReturn(principal);
        when(positionRepository.findByAccountIdAndSymbol(ACCOUNT_ID, SYMBOL))
                .thenReturn(Optional.empty());
        when(tradeRepository.save(any(Trade.class))).thenAnswer(inv -> inv.getArgument(0));

        Trade result = tradeService.settle(82L);

        assertThat(result.getStatus()).isEqualTo(TradeStatus.SETTLED);
        verify(accessGuard).checkAccountAccess(account, principal);
        verify(auditService).record(eq("SETTLE"), eq("Trade"), eq(82L));
    }
}
