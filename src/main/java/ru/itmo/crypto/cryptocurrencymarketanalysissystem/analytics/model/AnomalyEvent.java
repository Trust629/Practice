package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.math.BigDecimal;
import java.time.Instant;

public record AnomalyEvent(
        String assetSymbol,
        String sourceCode,
        String interval,
        Instant eventTime,
        String eventType,
        BigDecimal metricValue,
        BigDecimal thresholdValue,
        String description
) {
}
