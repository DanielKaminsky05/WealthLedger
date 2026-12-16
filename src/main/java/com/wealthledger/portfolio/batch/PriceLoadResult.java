package com.wealthledger.portfolio.batch;

import java.util.List;

/**
 * Outcome of a single price-load run.
 *
 * @param processed     number of data rows read (excludes the header)
 * @param updated       number of securities whose price was updated
 * @param rejected      number of rows rejected for validation or lookup failures
 * @param rejectReasons human-readable reasons, one per rejected row
 */
public record PriceLoadResult(int processed, int updated, int rejected, List<String> rejectReasons) {
}
