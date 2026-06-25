package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketDynamicsAnalysis(
        String assetSymbol,
        String sourceCode,
        String interval,
        Instant periodStart,
        Instant periodEnd,
        BigDecimal startPrice,
        BigDecimal endPrice,
        BigDecimal priceAbsoluteChange,
        BigDecimal pricePercentageChange,
        BigDecimal startVolume,
        BigDecimal endVolume,
        BigDecimal volumeAbsoluteChange,
        BigDecimal volumePercentageChange,
        BigDecimal startMarketCap,
        BigDecimal endMarketCap,
        BigDecimal marketCapAbsoluteChange,
        BigDecimal marketCapPercentageChange
) {
}
