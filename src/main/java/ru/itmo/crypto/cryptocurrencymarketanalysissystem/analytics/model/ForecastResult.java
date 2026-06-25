package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.util.List;

public record ForecastResult(
        String assetSymbol,
        String sourceCode,
        String interval,
        String method,
        int horizonDays,
        List<ForecastPoint> points
) {
    public ForecastResult {
        points = List.copyOf(points);
    }
}
