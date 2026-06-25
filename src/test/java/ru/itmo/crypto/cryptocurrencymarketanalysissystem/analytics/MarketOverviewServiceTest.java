package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketOverviewResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsSummary;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.AssetMarket;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetMarketRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetRepository;

@ExtendWith(MockitoExtension.class)
class MarketOverviewServiceTest {

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private AssetMarketRepository assetMarketRepository;

    private MarketOverviewService service;

    @BeforeEach
    void setUp() {
        service = new MarketOverviewService(assetRepository, assetMarketRepository);
    }

    @Test
    void analyzeCalculatesBasicDynamicsAndLeaderMetrics() {
        PriceDynamicsSummary btc = summary("BTC", List.of("100", "120", "140"), "40.0");
        PriceDynamicsSummary eth = summary("ETH", List.of("50", "60", "55"), "10.0");
        when(assetMarketRepository.findForVisualization(List.of("BTC", "ETH"), "coingecko"))
                .thenReturn(List.of(
                        marketPoint("BTC", 0, "1000", "500"),
                        marketPoint("BTC", 1, "1200", "700"),
                        marketPoint("ETH", 0, "700", "900"),
                        marketPoint("ETH", 1, "900", "800")
                ));
        when(assetRepository.findBySymbol("BTC"))
                .thenReturn(Optional.of(asset("BTC", "Bitcoin", "native_coin")));
        when(assetRepository.findBySymbol("ETH"))
                .thenReturn(Optional.of(asset("ETH", "Ethereum", "smart_contract_platform_asset")));

        MarketOverviewResult result = service.analyze(List.of(btc, eth));

        assertThat(result.assetTypes()).hasSize(2);
        assertThat(result.assetTypes().get(0).type()).isEqualTo("native_coin");
        assertThat(result.basicAnalysis().get(0).medianPrice()).isEqualByComparingTo("120");
        assertThat(result.basicAnalysis().get(0).priceStandardDeviation()).isEqualByComparingTo("20");
        assertThat(result.dynamicsAnalysis().get(0).volumePercentageChange()).isEqualByComparingTo("320.000000");
        assertThat(result.dynamicsAnalysis().get(0).marketCapPercentageChange()).isEqualByComparingTo("20.000000");
        assertThat(result.leaders().marketCapLeaders().get(0).assetSymbol()).isEqualTo("BTC");
        assertThat(result.leaders().volumeLeaders().get(0).assetSymbol()).isEqualTo("ETH");
        assertThat(result.leaders().returnLeaders().get(0).assetSymbol()).isEqualTo("BTC");
    }

    private PriceDynamicsSummary summary(String symbol, List<String> closePrices, String percentageChange) {
        List<PriceDynamicsPoint> points = java.util.stream.IntStream.range(0, closePrices.size())
                .mapToObj(index -> point(index, closePrices.get(index)))
                .toList();
        BigDecimal firstPrice = decimal(closePrices.get(0));
        BigDecimal lastPrice = decimal(closePrices.get(closePrices.size() - 1));
        BigDecimal sum = closePrices.stream()
                .map(this::decimal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = sum.divide(BigDecimal.valueOf(closePrices.size()));

        return new PriceDynamicsSummary(
                symbol,
                "binance",
                "1d",
                points.get(0).openTime(),
                points.get(points.size() - 1).closeTime(),
                points.size(),
                firstPrice,
                lastPrice,
                lastPrice.subtract(firstPrice),
                decimal(percentageChange),
                closePrices.stream().map(this::decimal).min(BigDecimal::compareTo).orElseThrow(),
                closePrices.stream().map(this::decimal).max(BigDecimal::compareTo).orElseThrow(),
                average,
                BigDecimal.TEN,
                points
        );
    }

    private PriceDynamicsPoint point(int day, String closePrice) {
        Instant openTime = Instant.parse("2025-01-01T00:00:00Z").plusSeconds(day * 86_400L);
        BigDecimal price = decimal(closePrice);
        BigDecimal volume = BigDecimal.TEN.multiply(BigDecimal.valueOf(day + 1));
        return new PriceDynamicsPoint(
                openTime,
                openTime.plusSeconds(86_399L),
                price,
                price,
                price,
                price,
                volume,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
    }

    private AssetMarket marketPoint(String symbol, int day, String marketCap, String volume) {
        AssetMarket point = new AssetMarket();
        point.setAsset(asset(symbol, symbol, null));
        point.setSourceTimestamp(Instant.parse("2025-01-01T00:00:00Z").plusSeconds(day * 86_400L));
        point.setMarketCap(decimal(marketCap));
        point.setTotalVolume(decimal(volume));
        return point;
    }

    private Asset asset(String symbol, String name, String type) {
        Asset asset = new Asset();
        asset.setSymbol(symbol);
        asset.setName(name);
        asset.setAssetType(type);
        return asset;
    }

    private BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
