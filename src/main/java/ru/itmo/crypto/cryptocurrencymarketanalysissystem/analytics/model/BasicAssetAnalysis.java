package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.math.BigDecimal;

public record BasicAssetAnalysis(
        String assetSymbol,
        String sourceCode,
        String interval,
        int observationsCount,
        BigDecimal minimumPrice,
        BigDecimal maximumPrice,
        BigDecimal averagePrice,
        BigDecimal medianPrice,
        BigDecimal priceStandardDeviation
) {
}
