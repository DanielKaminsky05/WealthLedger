package com.wealthledger.portfolio.batch;

import com.wealthledger.portfolio.domain.Security;
import com.wealthledger.portfolio.repository.SecurityRepository;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Batch job that loads end-of-day prices from a CSV resource and updates the matching
 * {@link Security} rows. Bad rows are rejected individually and never abort the run.
 */
@Component
public class PriceLoadJob {

    private static final Logger log = LoggerFactory.getLogger(PriceLoadJob.class);

    private final SecurityRepository securityRepository;
    private final ResourceLoader resourceLoader;
    private final String resourcePath;
    private final boolean enabled;

    public PriceLoadJob(
            SecurityRepository securityRepository,
            ResourceLoader resourceLoader,
            @Value("${app.batch.price-load.resource}") String resourcePath,
            @Value("${app.batch.price-load.enabled:true}") boolean enabled) {
        this.securityRepository = securityRepository;
        this.resourceLoader = resourceLoader;
        this.resourcePath = resourcePath;
        this.enabled = enabled;
    }

    @Scheduled(cron = "${app.batch.price-load.cron}")
    public void scheduledRun() {
        if (!enabled) {
            log.info("Price load job is disabled (app.batch.price-load.enabled=false); skipping scheduled run");
            return;
        }
        runOnce();
    }

    @Transactional
    public PriceLoadResult runOnce() {
        List<String> rejectReasons = new ArrayList<>();
        int processed = 0;
        int updated = 0;
        int rejected = 0;

        Resource resource = resourceLoader.getResource(resourcePath);
        if (!resource.exists()) {
            log.warn("Price load resource not found at '{}'; nothing to load", resourcePath);
            return new PriceLoadResult(0, 0, 0, rejectReasons);
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            boolean headerSeen = false;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;

                // Skip a header line (first non-blank line beginning with "symbol").
                if (!headerSeen && line.toLowerCase().startsWith("symbol")) {
                    headerSeen = true;
                    continue;
                }

                if (line.isBlank()) {
                    continue;
                }

                processed++;
                try {
                    String[] fields = line.split(",", -1);
                    if (fields.length != 3) {
                        rejected++;
                        String reason = "Line " + lineNumber + ": expected 3 columns but found "
                                + fields.length + " ('" + line + "')";
                        rejectReasons.add(reason);
                        log.warn(reason);
                        continue;
                    }

                    String symbol = fields[0].trim();
                    String priceRaw = fields[1].trim();
                    String dateRaw = fields[2].trim();

                    if (symbol.isBlank()) {
                        rejected++;
                        String reason = "Line " + lineNumber + ": blank symbol";
                        rejectReasons.add(reason);
                        log.warn(reason);
                        continue;
                    }

                    BigDecimal price;
                    try {
                        price = new BigDecimal(priceRaw);
                    } catch (NumberFormatException ex) {
                        rejected++;
                        String reason = "Line " + lineNumber + " (" + symbol + "): unparseable price '"
                                + priceRaw + "'";
                        rejectReasons.add(reason);
                        log.warn(reason);
                        continue;
                    }
                    if (price.signum() < 0) {
                        rejected++;
                        String reason = "Line " + lineNumber + " (" + symbol + "): negative price '"
                                + priceRaw + "'";
                        rejectReasons.add(reason);
                        log.warn(reason);
                        continue;
                    }

                    LocalDate priceDate;
                    try {
                        priceDate = LocalDate.parse(dateRaw);
                    } catch (DateTimeParseException ex) {
                        rejected++;
                        String reason = "Line " + lineNumber + " (" + symbol + "): unparseable date '"
                                + dateRaw + "'";
                        rejectReasons.add(reason);
                        log.warn(reason);
                        continue;
                    }

                    Optional<Security> existing = securityRepository.findById(symbol);
                    if (existing.isEmpty()) {
                        rejected++;
                        String reason = "Line " + lineNumber + ": unknown symbol '" + symbol + "'";
                        rejectReasons.add(reason);
                        log.warn(reason);
                        continue;
                    }

                    Security security = existing.get();
                    security.setLastPrice(price);
                    security.setPriceDate(priceDate);
                    securityRepository.save(security);
                    updated++;
                } catch (RuntimeException ex) {
                    rejected++;
                    String reason = "Line " + lineNumber + ": unexpected error - " + ex.getMessage();
                    rejectReasons.add(reason);
                    log.warn(reason, ex);
                }
            }
        } catch (java.io.IOException ex) {
            log.warn("Failed to read price load resource '{}': {}", resourcePath, ex.getMessage(), ex);
            return new PriceLoadResult(processed, updated, rejected, rejectReasons);
        }

        log.info("Price load complete: processed={} updated={} rejected={}", processed, updated, rejected);
        return new PriceLoadResult(processed, updated, rejected, rejectReasons);
    }
}
