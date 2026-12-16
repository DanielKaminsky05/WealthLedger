package com.wealthledger.portfolio;

import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.AccountType;
import com.wealthledger.portfolio.domain.Advisor;
import com.wealthledger.portfolio.domain.AppUser;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.Position;
import com.wealthledger.portfolio.domain.RiskProfile;
import com.wealthledger.portfolio.domain.Role;
import com.wealthledger.portfolio.domain.Security;
import com.wealthledger.portfolio.domain.Trade;
import com.wealthledger.portfolio.domain.TradeSide;
import com.wealthledger.portfolio.security.UserPrincipal;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Builders for domain entities used by the unit tests. Entity ids are generated and have no
 * setter, so {@link #setId(Object, Object)} assigns the {@code id} field via reflection when a
 * test needs a concrete identifier.
 */
public final class TestEntities {

    private TestEntities() {
    }

    public static void setId(Object entity, Object id) {
        try {
            Field field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not set id on " + entity, e);
        }
    }

    public static Advisor advisor(Long id, String name) {
        Advisor advisor = new Advisor(name, name.toLowerCase() + "@example.com");
        setId(advisor, id);
        return advisor;
    }

    public static Client client(Long id, Advisor advisor, RiskProfile riskProfile) {
        Client client = new Client("Client-" + id, advisor, riskProfile);
        setId(client, id);
        return client;
    }

    public static Account account(Long id, Client client, BigDecimal cash) {
        Account account = new Account(client, AccountType.NON_REG, cash);
        setId(account, id);
        return account;
    }

    public static Position position(Long id, Account account, String symbol,
                                    BigDecimal quantity, BigDecimal avgCost) {
        Position position = new Position(account, symbol, quantity, avgCost);
        setId(position, id);
        return position;
    }

    public static Trade trade(Long id, Account account, String symbol, TradeSide side,
                              BigDecimal quantity, BigDecimal price) {
        Trade trade = new Trade(account, symbol, side, quantity, price, LocalDate.of(2026, 12, 16));
        setId(trade, id);
        return trade;
    }

    public static Security security(String symbol, com.wealthledger.portfolio.domain.AssetClass assetClass,
                                    BigDecimal lastPrice) {
        return new Security(symbol, "Name-" + symbol, assetClass, lastPrice, LocalDate.of(2026, 12, 16));
    }

    public static UserPrincipal admin() {
        return new UserPrincipal(new AppUser("admin", "pw", Role.ADMIN, null, null));
    }

    public static UserPrincipal advisorPrincipal(Long advisorId) {
        return new UserPrincipal(new AppUser("advisor", "pw", Role.ADVISOR, advisorId, null));
    }

    public static UserPrincipal clientPrincipal(Long clientId) {
        return new UserPrincipal(new AppUser("client", "pw", Role.CLIENT, null, clientId));
    }
}
