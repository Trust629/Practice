package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketCandleData(
        TradingPairData pair,
        String interval,
        Instant openTime,
        Instant closeTime,
        BigDecimal openPrice,
        BigDecimal highPrice,
        BigDecimal lowPrice,
        BigDecimal closePrice,
        BigDecimal volume,
        BigDecimal quoteVolume,
        Long tradesCount
) {
}
