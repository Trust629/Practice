package ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model;

import java.math.BigDecimal;

public record VolatilityRankingItem(
        int rank,
        String assetSymbol,
        BigDecimal dailyVolatility,
        BigDecimal weeklyVolatility,
        BigDecimal monthlyVolatility,
        BigDecimal annualizedVolatility
) {
}
