package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.TrendResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.TrendMetric;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.DataSourceRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.MarketCandleRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.TrendMetricRepository;

@ExtendWith(MockitoExtension.class)
class TrendAnalysisServiceTest {

    @Mock
    private MarketCandleRepository marketCandleRepository;

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private DataSourceRepository dataSourceRepository;

    @Mock
    private TrendMetricRepository trendMetricRepository;

    private TrendAnalysisService service;

    @BeforeEach
    void setUp() {
        service = new TrendAnalysisService(
                marketCandleRepository,
                assetRepository,
                dataSourceRepository,
                trendMetricRepository
        );
    }

    @ParameterizedTest
    @MethodSource("trendScenarios")
    void calculateTrendClassifiesDirection(List<String> closePrices, String expectedDirection) {
        when(assetRepository.findBySymbol("BTC")).thenReturn(Optional.of(asset()));
        when(dataSourceRepository.findByCode("binance")).thenReturn(Optional.of(dataSource()));
        when(marketCandleRepository.findForPriceDynamics("BTC", "binance", "1d"))
                .thenReturn(candles(closePrices));
        when(trendMetricRepository.findByAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
                any(), any(), any(), any(), any()
        )).thenReturn(Optional.empty());
        when(trendMetricRepository.save(any(TrendMetric.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TrendResult result = service.calculateTrend("BTC", "binance", "1d");

        assertThat(result.trendDirection()).isEqualTo(expectedDirection);
    }

    private static Stream<Arguments> trendScenarios() {
        return Stream.of(
                Arguments.of(List.of("100", "110", "120", "130"), "UPWARD"),
                Arguments.of(List.of("100", "95", "90", "80"), "DOWNWARD"),
                Arguments.of(List.of("100", "101", "99", "102"), "SIDEWAYS")
        );
    }

    private List<MarketCandle> candles(List<String> closePrices) {
        return java.util.stream.IntStream.range(0, closePrices.size())
                .mapToObj(index -> candle(index, closePrices.get(index)))
                .toList();
    }

    private MarketCandle candle(int day, String closePrice) {
        Instant openTime = Instant.parse("2025-01-01T00:00:00Z").plusSeconds(day * 86_400L);
        MarketCandle candle = new MarketCandle();
        candle.setOpenTime(openTime);
        candle.setCloseTime(openTime.plusSeconds(86_399L));
        candle.setOpenPrice(decimal(closePrice));
        candle.setHighPrice(decimal(closePrice));
        candle.setLowPrice(decimal(closePrice));
        candle.setClosePrice(decimal(closePrice));
        candle.setVolume(BigDecimal.ONE);
        return candle;
    }

    private Asset asset() {
        Asset asset = new Asset();
        asset.setCoingeckoId("bitcoin");
        asset.setSymbol("BTC");
        asset.setName("Bitcoin");
        return asset;
    }

    private DataSource dataSource() {
        DataSource dataSource = new DataSource();
        dataSource.setCode("binance");
        dataSource.setName("Binance");
        dataSource.setType("exchange");
        dataSource.setBaseUrl("https://api.binance.com");
        return dataSource;
    }

    private BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
