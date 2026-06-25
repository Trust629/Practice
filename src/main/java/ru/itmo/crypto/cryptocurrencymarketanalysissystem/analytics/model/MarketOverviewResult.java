package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.util.List;

public record MarketOverviewResult(
        List<AssetTypeInfo> assetTypes,
        List<BasicAssetAnalysis> basicAnalysis,
        List<MarketDynamicsAnalysis> dynamicsAnalysis,
        MarketLeadersResult leaders
) {
}
