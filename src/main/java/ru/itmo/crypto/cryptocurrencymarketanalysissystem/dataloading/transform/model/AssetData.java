package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model;

public record AssetData(
        String coingeckoId,
        String symbol,
        String name,
        String assetType
) {
}
