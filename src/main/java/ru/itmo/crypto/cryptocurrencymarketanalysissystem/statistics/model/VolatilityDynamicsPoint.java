package ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model;

import java.math.BigDecimal;
import java.time.Instant;

public record VolatilityDynamicsPoint(
        String assetSymbol,
        Instant periodStart,
        Instant periodEnd,
        int windowDays,
        BigDecimal volatility
) {
}
