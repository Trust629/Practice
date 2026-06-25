package ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model;

import java.math.BigDecimal;
import java.time.Instant;

public record CorrelationDynamicsPoint(
        String baseAssetSymbol,
        String comparedAssetSymbol,
        Instant periodStart,
        Instant periodEnd,
        int windowDays,
        BigDecimal correlationCoefficient
) {
}
