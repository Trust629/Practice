package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.math.BigDecimal;
import java.time.Instant;

public record PriceDynamicsPoint(
        Instant openTime,
        Instant closeTime,
        BigDecimal openPrice,
        BigDecimal closePrice,
        BigDecimal highPrice,
        BigDecimal lowPrice,
        BigDecimal volume,
        BigDecimal absoluteChange,
        BigDecimal percentageChange
) {
}
