package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model;

public record TradingPairData(
        String sourceCode,
        String symbol,
        String baseAssetSymbol,
        String quoteAssetSymbol,
        String status
) {
}
