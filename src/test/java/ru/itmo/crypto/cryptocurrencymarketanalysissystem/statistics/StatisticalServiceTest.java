package ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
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
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.CorrelationResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.StatisticalProcessingResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.VolatilityResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.CorrelationMetric;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.VolatilityMetric;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.CorrelationMetricRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.DataSourceRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.MarketCandleRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.VolatilityMetricRepository;

@ExtendWith(MockitoExtension.class)
class StatisticalServiceTest {

    @Mock
    private MarketCandleRepository marketCandleRepository;

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private DataSourceRepository dataSourceRepository;

    @Mock
    private VolatilityMetricRepository volatilityMetricRepository;

    @Mock
    private CorrelationMetricRepository correlationMetricRepository;

    private StatisticalService service;

    @BeforeEach
    void setUp() {
        service = new StatisticalService(
                marketCandleRepository,
                assetRepository,
                dataSourceRepository,
                volatilityMetricRepository,
                correlationMetricRepository
        );
    }

    @Test
    void calculateVolatilityUsesCloseToCloseReturns() {
        Asset btc = asset("BTC");
        DataSource binance = dataSource();
        when(assetRepository.findBySymbol("BTC")).thenReturn(Optional.of(btc));
        when(dataSourceRepository.findByCode("binance")).thenReturn(Optional.of(binance));
        when(marketCandleRepository.findForPriceDynamics("BTC", "binance", "1d")).thenReturn(List.of(
                candle(0, "100"),
                candle(1, "110"),
                candle(2, "121"),
                candle(3, "133.1")
        ));
        when(volatilityMetricRepository.findByAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
                any(), any(), any(), any(), any()
        )).thenReturn(Optional.empty());
        when(volatilityMetricRepository.save(any(VolatilityMetric.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VolatilityResult result = service.calculateVolatility("BTC", "binance", "1d");

        assertThat(result.assetSymbol()).isEqualTo("BTC");
        assertThat(result.observationsCount()).isEqualTo(3);
        assertThat(result.averageReturn().doubleValue()).isCloseTo(0.1, within(0.000000000001));
        assertThat(result.returnStandardDeviation().doubleValue()).isCloseTo(0.0, within(0.000000000001));
        assertThat(result.dailyVolatility().doubleValue()).isCloseTo(0.0, within(0.000000000001));
        assertThat(result.weeklyVolatility().doubleValue()).isCloseTo(0.0, within(0.000000000001));
        assertThat(result.monthlyVolatility().doubleValue()).isCloseTo(0.0, within(0.000000000001));
        assertThat(result.volatility().doubleValue()).isCloseTo(0.0, within(0.000000000001));
        assertThat(result.annualizedVolatility().doubleValue()).isCloseTo(0.0, within(0.000000000001));
        assertThat(result.volatilityDynamics()).isEmpty();
    }

    @Test
    void calculateCorrelationReturnsPearsonCoefficient() {
        Asset btc = asset("BTC");
        Asset eth = asset("ETH");
        DataSource binance = dataSource();
        when(assetRepository.findBySymbol("BTC")).thenReturn(Optional.of(btc));
        when(assetRepository.findBySymbol("ETH")).thenReturn(Optional.of(eth));
        when(dataSourceRepository.findByCode("binance")).thenReturn(Optional.of(binance));
        when(marketCandleRepository.findForPriceDynamics("BTC", "binance", "1d")).thenReturn(List.of(
                candle(0, "100"),
                candle(1, "110"),
                candle(2, "99"),
                candle(3, "118.8")
        ));
        when(marketCandleRepository.findForPriceDynamics("ETH", "binance", "1d")).thenReturn(List.of(
                candle(0, "50"),
                candle(1, "55"),
                candle(2, "49.5"),
                candle(3, "59.4")
        ));
        when(correlationMetricRepository.findByBaseAssetAndComparedAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
                any(), any(), any(), any(), any(), any()
        )).thenReturn(Optional.empty());
        when(correlationMetricRepository.save(any(CorrelationMetric.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CorrelationResult result = service.calculateCorrelation("BTC", "ETH", "binance", "1d");

        assertThat(result.baseAssetSymbol()).isEqualTo("BTC");
        assertThat(result.comparedAssetSymbol()).isEqualTo("ETH");
        assertThat(result.observationsCount()).isEqualTo(3);
        assertThat(result.correlationCoefficient().doubleValue()).isCloseTo(1.0, within(0.000000000001));
        assertThat(result.correlationDynamics()).isEmpty();
    }

    @Test
    void calculateDefaultStatisticsBuildsRankingsAndCorrelationLists() {
        Asset btc = asset("BTC");
        Asset eth = asset("ETH");
        DataSource binance = dataSource();
        when(assetRepository.findBySymbol("BTC")).thenReturn(Optional.of(btc));
        when(assetRepository.findBySymbol("ETH")).thenReturn(Optional.of(eth));
        when(dataSourceRepository.findByCode("binance")).thenReturn(Optional.of(binance));
        when(marketCandleRepository.findForPriceDynamics("BTC", "binance", "1d")).thenReturn(List.of(
                candle(0, "100"),
                candle(1, "130"),
                candle(2, "91"),
                candle(3, "118.3")
        ));
        when(marketCandleRepository.findForPriceDynamics("ETH", "binance", "1d")).thenReturn(List.of(
                candle(0, "100"),
                candle(1, "105"),
                candle(2, "99.75"),
                candle(3, "104.7375")
        ));
        when(volatilityMetricRepository.findByAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
                any(), any(), any(), any(), any()
        )).thenReturn(Optional.empty());
        when(volatilityMetricRepository.save(any(VolatilityMetric.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(correlationMetricRepository.findByBaseAssetAndComparedAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
                any(), any(), any(), any(), any(), any()
        )).thenReturn(Optional.empty());
        when(correlationMetricRepository.save(any(CorrelationMetric.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StatisticalProcessingResult result = service.calculateDefaultStatistics();

        assertThat(result.volatilityResults()).hasSize(2);
        assertThat(result.volatilityLeaders()).hasSize(2);
        assertThat(result.volatilityLeaders().get(0).assetSymbol()).isEqualTo("BTC");
        assertThat(result.correlationResults()).hasSize(1);
        assertThat(result.strongestCorrelations()).hasSize(1);
        assertThat(result.weakestCorrelations()).hasSize(1);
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

    private Asset asset(String symbol) {
        Asset asset = new Asset();
        asset.setCoingeckoId(symbol.toLowerCase());
        asset.setSymbol(symbol);
        asset.setName(symbol);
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
