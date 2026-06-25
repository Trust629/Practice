package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.TrendResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.TrendMetric;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.DataSourceRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.MarketCandleRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.TrendMetricRepository;

@Service
public class TrendAnalysisService {

    private static final String SOURCE_CODE = "binance";
    private static final String INTERVAL = "1d";
    private static final String TREND_UPWARD = "UPWARD";
    private static final String TREND_DOWNWARD = "DOWNWARD";
    private static final String TREND_SIDEWAYS = "SIDEWAYS";
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal FLAT_LIMIT_PERCENT = BigDecimal.valueOf(3);
    private static final int SCALE = 18;
    private static final int PERCENT_SCALE = 6;

    private final MarketCandleRepository marketCandleRepository;
    private final AssetRepository assetRepository;
    private final DataSourceRepository dataSourceRepository;
    private final TrendMetricRepository trendMetricRepository;

    public TrendAnalysisService(
            MarketCandleRepository marketCandleRepository,
            AssetRepository assetRepository,
            DataSourceRepository dataSourceRepository,
            TrendMetricRepository trendMetricRepository
    ) {
        this.marketCandleRepository = marketCandleRepository;
        this.assetRepository = assetRepository;
        this.dataSourceRepository = dataSourceRepository;
        this.trendMetricRepository = trendMetricRepository;
    }

    @Transactional
    public List<TrendResult> calculateDefaultTrends() {
        return calculateTrends(List.of("BTC", "ETH"), SOURCE_CODE, INTERVAL);
    }

    @Transactional
    public List<TrendResult> calculateTrends(List<String> assetSymbols, String sourceCode, String interval) {
        return assetSymbols.stream()
                .map(assetSymbol -> calculateTrend(assetSymbol, sourceCode, interval))
                .toList();
    }

    @Transactional
    public TrendResult calculateTrend(String assetSymbol, String sourceCode, String interval) {
        Asset asset = resolveAsset(assetSymbol);
        DataSource source = resolveDataSource(sourceCode);
        List<MarketCandle> candles = marketCandleRepository.findForPriceDynamics(assetSymbol, sourceCode, interval);
        if (candles.size() < 2) {
            throw new IllegalArgumentException(
                    "Need 2 candles for trend: asset=" + assetSymbol
                            + ", source=" + sourceCode
                            + ", interval=" + interval
            );
        }

        MarketCandle first = candles.get(0);
        MarketCandle last = candles.get(candles.size() - 1);
        BigDecimal startPrice = first.getClosePrice();
        BigDecimal endPrice = last.getClosePrice();
        BigDecimal absoluteChange = endPrice.subtract(startPrice);
        BigDecimal percentageChange = percentageChange(absoluteChange, startPrice);
        BigDecimal averageClosePrice = averageClosePrice(candles);
        BigDecimal linearRegressionSlope = decimal(linearRegressionSlope(candles));
        BigDecimal trendStrength = percentageChange.abs();
        String trendDirection = trendDirection(percentageChange);
        Instant periodStart = first.getOpenTime();
        Instant periodEnd = last.getCloseTime();

        TrendResult result = new TrendResult(
                normalizeSymbol(assetSymbol),
                sourceCode,
                interval,
                periodStart,
                periodEnd,
                candles.size(),
                startPrice,
                endPrice,
                absoluteChange,
                percentageChange,
                averageClosePrice,
                linearRegressionSlope,
                trendStrength,
                trendDirection
        );
        saveTrend(asset, source, result);
        return result;
    }

    private void saveTrend(Asset asset, DataSource source, TrendResult result) {
        TrendMetric metric = trendMetricRepository
                .findByAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
                        asset,
                        source,
                        result.interval(),
                        result.periodStart(),
                        result.periodEnd()
                )
                .orElseGet(TrendMetric::new);
        metric.setAsset(asset);
        metric.setSource(source);
        metric.setInterval(result.interval());
        metric.setPeriodStart(result.periodStart());
        metric.setPeriodEnd(result.periodEnd());
        metric.setObservationsCount(result.observationsCount());
        metric.setStartPrice(result.startPrice());
        metric.setEndPrice(result.endPrice());
        metric.setAbsoluteChange(result.absoluteChange());
        metric.setPercentageChange(result.percentageChange());
        metric.setAverageClosePrice(result.averageClosePrice());
        metric.setLinearRegressionSlope(result.linearRegressionSlope());
        metric.setTrendStrength(result.trendStrength());
        metric.setTrendDirection(result.trendDirection());
        metric.setCalculatedAt(Instant.now());
        trendMetricRepository.save(metric);
    }

    private BigDecimal averageClosePrice(List<MarketCandle> candles) {
        BigDecimal sum = candles.stream()
                .map(MarketCandle::getClosePrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(candles.size()), SCALE, RoundingMode.HALF_UP);
    }

    private double linearRegressionSlope(List<MarketCandle> candles) {
        double xAverage = (candles.size() - 1) / 2.0;
        double yAverage = candles.stream()
                .map(MarketCandle::getClosePrice)
                .mapToDouble(BigDecimal::doubleValue)
                .average()
                .orElseThrow();
        double numerator = 0;
        double denominator = 0;

        for (int index = 0; index < candles.size(); index++) {
            double xDeviation = index - xAverage;
            double yDeviation = candles.get(index).getClosePrice().doubleValue() - yAverage;
            numerator += xDeviation * yDeviation;
            denominator += Math.pow(xDeviation, 2);
        }

        if (denominator == 0) {
            return 0;
        }
        return numerator / denominator;
    }

    private String trendDirection(BigDecimal percentageChange) {
        if (percentageChange.abs().compareTo(FLAT_LIMIT_PERCENT) < 0) {
            return TREND_SIDEWAYS;
        }
        if (percentageChange.signum() > 0) {
            return TREND_UPWARD;
        }
        return TREND_DOWNWARD;
    }

    private BigDecimal percentageChange(BigDecimal absoluteChange, BigDecimal baseValue) {
        if (baseValue == null || baseValue.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return absoluteChange
                .multiply(ONE_HUNDRED)
                .divide(baseValue, PERCENT_SCALE, RoundingMode.HALF_UP);
    }

    private Asset resolveAsset(String assetSymbol) {
        return assetRepository.findBySymbol(normalizeSymbol(assetSymbol))
                .orElseThrow(() -> new IllegalArgumentException("No asset: " + assetSymbol));
    }

    private DataSource resolveDataSource(String sourceCode) {
        return dataSourceRepository.findByCode(sourceCode)
                .orElseThrow(() -> new IllegalArgumentException("No source: " + sourceCode));
    }

    private String normalizeSymbol(String symbol) {
        return symbol.trim().toUpperCase(Locale.ROOT);
    }

    private BigDecimal decimal(double value) {
        return BigDecimal.valueOf(value).setScale(SCALE, RoundingMode.HALF_UP);
    }
}
