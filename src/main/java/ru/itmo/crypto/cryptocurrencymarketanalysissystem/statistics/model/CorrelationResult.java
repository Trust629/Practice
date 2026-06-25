package ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CorrelationResult(
        String baseAssetSymbol,
        String comparedAssetSymbol,
        String sourceCode,
        String interval,
        Instant periodStart,
        Instant periodEnd,
        int observationsCount,
        BigDecimal correlationCoefficient,
        List<CorrelationDynamicsPoint> correlationDynamics
) {
    public CorrelationResult {
        correlationDynamics = List.copyOf(correlationDynamics);
    }
}
