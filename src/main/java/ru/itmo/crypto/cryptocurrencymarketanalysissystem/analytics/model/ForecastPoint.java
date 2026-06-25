package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.math.BigDecimal;
import java.time.Instant;

public record ForecastPoint(
        Instant forecastTime,
        BigDecimal predictedPrice,
        BigDecimal predictedVolume
) {
}
