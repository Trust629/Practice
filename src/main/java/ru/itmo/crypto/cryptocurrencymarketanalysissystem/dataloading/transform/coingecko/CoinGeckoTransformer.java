package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.coingecko;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.exception.DataLoadingException;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto.GeckoChartDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto.GeckoChartPointDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto.GeckoMarketDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.AssetData;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.AssetMarketData;

@Component
public class CoinGeckoTransformer {

    private static final String SOURCE_CODE = "coingecko";
    private static final String USD = "usd";

    private final DataLoadingProperties properties;

    public CoinGeckoTransformer(DataLoadingProperties properties) {
        this.properties = properties;
    }

    public List<AssetData> toAssets(List<GeckoMarketDto> markets) {
        return markets.stream()
                .map(this::toAsset)
                .toList();
    }

    public AssetData toAsset(GeckoMarketDto market) {
        DataLoadingProperties.TrackedAsset configuredAsset = findConfiguredAsset(market.id());
        return new AssetData(
                required(market.id(), "CoinGecko asset id"),
                normalizeSymbol(firstPresent(market.symbol(), configuredAsset.getSymbol())),
                firstPresent(market.name(), configuredAsset.getName()),
                configuredAsset.getAssetType()
        );
    }

    public List<AssetMarketData> toCurrentMarkets(List<GeckoMarketDto> markets) {
        ensureUsdCurrency();
        return markets.stream()
                .map(this::toCurrentMarket)
                .toList();
    }

    public AssetMarketData toCurrentMarket(GeckoMarketDto market) {
        return new AssetMarketData(
                SOURCE_CODE,
                required(market.id(), "CoinGecko asset id"),
                market.lastUpdated() == null ? Instant.now() : market.lastUpdated(),
                positiveOrNull(market.currentPrice()),
                nonNegativeOrNull(market.marketCap()),
                nonNegativeOrNull(market.totalVolume()),
                market.marketCapRank(),
                nonNegativeOrNull(market.circulatingSupply()),
                nonNegativeOrNull(market.totalSupply()),
                nonNegativeOrNull(market.maxSupply())
        );
    }

    public List<AssetMarketData> toMarketHistory(
            String coingeckoId,
            GeckoChartDto chart
    ) {
        ensureUsdCurrency();
        Map<Instant, ChartPointAccumulator> points = new LinkedHashMap<>();

        for (GeckoChartPointDto point : chart.prices()) {
            accumulator(points, point).priceUsd = positiveOrNull(point.value());
        }
        for (GeckoChartPointDto point : chart.marketCaps()) {
            accumulator(points, point).marketCap = nonNegativeOrNull(point.value());
        }
        for (GeckoChartPointDto point : chart.totalVolumes()) {
            accumulator(points, point).totalVolume = nonNegativeOrNull(point.value());
        }

        return points.entrySet().stream()
                .map(entry -> entry.getValue().toData(SOURCE_CODE, coingeckoId, entry.getKey()))
                .filter(AssetMarketData::hasAnyMarketMetric)
                .toList();
    }

    private ChartPointAccumulator accumulator(
            Map<Instant, ChartPointAccumulator> points,
            GeckoChartPointDto point
    ) {
        if (point.timestamp() == null) {
            throw new DataLoadingException("CoinGecko chart time missed");
        }
        return points.computeIfAbsent(point.timestamp(), ignored -> new ChartPointAccumulator());
    }

    private DataLoadingProperties.TrackedAsset findConfiguredAsset(String coingeckoId) {
        String normalizedId = required(coingeckoId, "CoinGecko asset id");
        return properties.getAssets().stream()
                .filter(asset -> normalizedId.equals(asset.getCoingeckoId()))
                .findFirst()
                .orElseThrow(() -> new DataLoadingException("Bad CoinGecko id: " + coingeckoId));
    }

    private void ensureUsdCurrency() {
        if (!USD.equalsIgnoreCase(properties.getCoinGecko().getVsCurrency())) {
            throw new DataLoadingException("Only USD can be saved");
        }
    }

    private String normalizeSymbol(String symbol) {
        return required(symbol, "asset symbol").trim().toUpperCase(Locale.ROOT);
    }

    private String required(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new DataLoadingException(fieldName + " missed");
        }
        return value.trim();
    }

    private String firstPresent(String first, String fallback) {
        if (first != null && !first.isBlank()) {
            return first.trim();
        }
        return required(fallback, "fallback value");
    }

    private BigDecimal positiveOrNull(BigDecimal value) {
        if (value == null || value.signum() <= 0) {
            return null;
        }
        return value;
    }

    private BigDecimal nonNegativeOrNull(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            return null;
        }
        return value;
    }

    private static class ChartPointAccumulator {

        private BigDecimal priceUsd;
        private BigDecimal marketCap;
        private BigDecimal totalVolume;

        private AssetMarketData toData(String sourceCode, String coingeckoId, Instant timestamp) {
            return new AssetMarketData(
                    sourceCode,
                    coingeckoId,
                    timestamp,
                    priceUsd,
                    marketCap,
                    totalVolume,
                    null,
                    null,
                    null,
                    null
            );
        }
    }
}
