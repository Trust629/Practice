package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model;

import java.math.BigDecimal;
import java.time.Instant;

public record AssetMarketData(
        String sourceCode,
        String coingeckoId,
        Instant sourceTimestamp,
        BigDecimal priceUsd,
        BigDecimal marketCap,
        BigDecimal totalVolume,
        Integer marketCapRank,
        BigDecimal circulatingSupply,
        BigDecimal totalSupply,
        BigDecimal maxSupply
) {

    public boolean hasAnyMarketMetric() {
        return priceUsd != null
                || marketCap != null
                || totalVolume != null
                || marketCapRank != null
                || circulatingSupply != null
                || totalSupply != null
                || maxSupply != null;
    }
}
