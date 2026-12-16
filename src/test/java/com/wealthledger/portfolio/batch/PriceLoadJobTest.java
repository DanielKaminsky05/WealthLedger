package com.wealthledger.portfolio.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wealthledger.portfolio.domain.AssetClass;
import com.wealthledger.portfolio.domain.Security;
import com.wealthledger.portfolio.repository.SecurityRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

@ExtendWith(MockitoExtension.class)
class PriceLoadJobTest {

    @Mock
    private SecurityRepository securityRepository;

    private Security security(String symbol) {
        return new Security(symbol, symbol + " name", AssetClass.EQUITY,
                new BigDecimal("1.0000"), LocalDate.parse("2026-01-01"));
    }

    private ResourceLoader loaderReturning(Resource resource) {
        return new ResourceLoader() {
            @Override
            public Resource getResource(String location) {
                return resource;
            }

            @Override
            public ClassLoader getClassLoader() {
                return getClass().getClassLoader();
            }
        };
    }

    private ResourceLoader loaderReturning(String csv) {
        return loaderReturning(new ByteArrayResource(csv.getBytes(StandardCharsets.UTF_8)));
    }

    private PriceLoadJob job(ResourceLoader loader) {
        return new PriceLoadJob(securityRepository, loader, "classpath:data/prices.csv", true);
    }

    @Test
    void updatesPriceAndDateForAValidRow() {
        when(securityRepository.findById("AAPL")).thenReturn(Optional.of(security("AAPL")));
        String csv = "symbol,price,priceDate\nAAPL,250.25,2026-12-16\n";

        PriceLoadResult result = job(loaderReturning(csv)).runOnce();

        assertThat(result.processed()).isEqualTo(1);
        assertThat(result.updated()).isEqualTo(1);
        assertThat(result.rejected()).isZero();

        ArgumentCaptor<Security> saved = ArgumentCaptor.forClass(Security.class);
        verify(securityRepository).save(saved.capture());
        assertThat(saved.getValue().getLastPrice()).isEqualByComparingTo("250.25");
        assertThat(saved.getValue().getPriceDate()).isEqualTo(LocalDate.parse("2026-12-16"));
    }

    @Test
    void rejectsUnknownSymbolWithoutCrashing() {
        when(securityRepository.findById("ZZZZ")).thenReturn(Optional.empty());
        String csv = "symbol,price,priceDate\nZZZZ,10.00,2026-12-16\n";

        PriceLoadResult result = job(loaderReturning(csv)).runOnce();

        assertThat(result.processed()).isEqualTo(1);
        assertThat(result.updated()).isZero();
        assertThat(result.rejected()).isEqualTo(1);
        assertThat(result.rejectReasons()).hasSize(1);
        verify(securityRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsNegativePrice() {
        String csv = "symbol,price,priceDate\nAAPL,-5.00,2026-12-16\n";

        PriceLoadResult result = job(loaderReturning(csv)).runOnce();

        assertThat(result.rejected()).isEqualTo(1);
        assertThat(result.updated()).isZero();
        verify(securityRepository, never()).save(org.mockito.ArgumentMatchers.any());
        // findById is never reached for a negative price.
        verify(securityRepository, never()).findById(anyString());
    }

    @Test
    void rejectsBlankSymbolAndWrongColumnCountAndBadDate() {
        String csv = "symbol,price,priceDate\n"
                + ",10.00,2026-12-16\n"          // blank symbol
                + "AAPL,10.00\n"                  // only 2 columns
                + "MSFT,10.00,not-a-date\n";      // bad date (rejected before any repo lookup)

        PriceLoadResult result = job(loaderReturning(csv)).runOnce();

        assertThat(result.processed()).isEqualTo(3);
        assertThat(result.updated()).isZero();
        assertThat(result.rejected()).isEqualTo(3);
    }

    @Test
    void oneBadRowDoesNotStopTheGoodRows() {
        when(securityRepository.findById("AAPL")).thenReturn(Optional.of(security("AAPL")));
        when(securityRepository.findById("MSFT")).thenReturn(Optional.of(security("MSFT")));
        String csv = "symbol,price,priceDate\n"
                + "AAPL,250.00,2026-12-16\n"
                + "ZZZZ,bad,2026-12-16\n"     // unparseable price, skipped
                + "MSFT,430.00,2026-12-16\n";

        PriceLoadResult result = job(loaderReturning(csv)).runOnce();

        assertThat(result.processed()).isEqualTo(3);
        assertThat(result.updated()).isEqualTo(2);
        assertThat(result.rejected()).isEqualTo(1);
    }

    @Test
    void missingResourceReturnsZeroResult() {
        Resource missing = new ByteArrayResource(new byte[0]) {
            @Override
            public boolean exists() {
                return false;
            }
        };

        PriceLoadResult result = job(loaderReturning(missing)).runOnce();

        assertThat(result.processed()).isZero();
        assertThat(result.updated()).isZero();
        assertThat(result.rejected()).isZero();
    }

    @Test
    void scheduledRunSkipsWhenDisabled() {
        PriceLoadJob disabled = new PriceLoadJob(securityRepository,
                loaderReturning("symbol,price,priceDate\n"), "classpath:data/prices.csv", false);

        disabled.scheduledRun();

        verify(securityRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verify(securityRepository, never()).findById(anyString());
    }

    @Test
    void shippedCsvYields20UpdatedAnd3Rejected() {
        // Mirrors the documented batch numbers: 23 rows processed -> 20 updated, 3 rejected
        // (blank symbol, unknown symbol ZZZZ, negative price BNS).
        Set<String> known = Set.of("AAPL", "MSFT", "GOOGL", "AMZN", "TSLA", "NVDA", "RY", "TD",
                "SHOP", "BNS", "ENB", "CNR", "XBB", "ZAG", "VAB", "LQD", "GOVT", "ZMMK", "HISA", "CMR");
        when(securityRepository.findById(anyString())).thenAnswer(inv -> {
            String s = inv.getArgument(0);
            return known.contains(s) ? Optional.of(security(s)) : Optional.empty();
        });

        PriceLoadJob realCsvJob = job(new DefaultResourceLoader());
        PriceLoadResult result = realCsvJob.runOnce();

        assertThat(result.processed()).isEqualTo(23);
        assertThat(result.updated()).isEqualTo(20);
        assertThat(result.rejected()).isEqualTo(3);
    }
}
