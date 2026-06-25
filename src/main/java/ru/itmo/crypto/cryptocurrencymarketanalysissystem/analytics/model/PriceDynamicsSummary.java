package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PriceDynamicsSummary(
        String assetSymbol,
        String sourceCode,
        String interval,
        Instant periodStart,
        Instant periodEnd,
        int candlesCount,
        BigDecimal firstOpenPrice,
        BigDecimal lastClosePrice,
        BigDecimal absoluteChange,
        BigDecimal percentageChange,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        BigDecimal averageClosePrice,
        BigDecimal totalVolume,
        List<PriceDynamicsPoint> points
) {
}
