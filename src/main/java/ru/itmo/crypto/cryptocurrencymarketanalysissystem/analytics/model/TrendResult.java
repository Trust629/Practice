package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.math.BigDecimal;
import java.time.Instant;

public record TrendResult(
        String assetSymbol,
        String sourceCode,
        String interval,
        Instant periodStart,
        Instant periodEnd,
        int observationsCount,
        BigDecimal startPrice,
        BigDecimal endPrice,
        BigDecimal absoluteChange,
        BigDecimal percentageChange,
        BigDecimal averageClosePrice,
        BigDecimal linearRegressionSlope,
        BigDecimal trendStrength,
        String trendDirection
) {
}
