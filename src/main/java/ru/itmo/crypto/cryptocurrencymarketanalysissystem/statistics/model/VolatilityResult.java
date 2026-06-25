package ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record VolatilityResult(
        String assetSymbol,
        String sourceCode,
        String interval,
        Instant periodStart,
        Instant periodEnd,
        int observationsCount,
        BigDecimal averageReturn,
        BigDecimal returnStandardDeviation,
        BigDecimal dailyVolatility,
        BigDecimal weeklyVolatility,
        BigDecimal monthlyVolatility,
        BigDecimal annualizedVolatility,
        List<VolatilityDynamicsPoint> volatilityDynamics
) {
    public VolatilityResult {
        volatilityDynamics = List.copyOf(volatilityDynamics);
    }

    public BigDecimal volatility() {
        return dailyVolatility;
    }
}
