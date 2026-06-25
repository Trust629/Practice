package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.math.BigDecimal;

public record MarketLeader(
        int rank,
        String assetSymbol,
        BigDecimal value
) {
}
