package ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.CorrelationDynamicsPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.CorrelationResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.StatisticalProcessingResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.VolatilityDynamicsPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.VolatilityRankingItem;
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

@Service
public class StatisticalService {

    private static final String SOURCE_CODE = "binance";
    private static final String INTERVAL = "1d";
    private static final List<String> ASSETS = List.of("BTC", "ETH");
    private static final int SCALE = 18;
    private static final int WEEK_DAYS = 7;
    private static final int MONTH_DAYS = 30;
    private static final int YEAR_DAYS = 365;
    private static final int CORR_WINDOW_DAYS = 30;

    private final MarketCandleRepository marketCandleRepository;
    private final AssetRepository assetRepository;
    private final DataSourceRepository dataSourceRepository;
    private final VolatilityMetricRepository volatilityMetricRepository;
    private final CorrelationMetricRepository correlationMetricRepository;

    public StatisticalService(
            MarketCandleRepository marketCandleRepository,
            AssetRepository assetRepository,
            DataSourceRepository dataSourceRepository,
            VolatilityMetricRepository volatilityMetricRepository,
            CorrelationMetricRepository correlationMetricRepository
    ) {
        this.marketCandleRepository = marketCandleRepository;
        this.assetRepository = assetRepository;
        this.dataSourceRepository = dataSourceRepository;
        this.volatilityMetricRepository = volatilityMetricRepository;
        this.correlationMetricRepository = correlationMetricRepository;
    }

    @Transactional
    public StatisticalProcessingResult calculateDefaultStatistics() {
        return calculateStatistics(ASSETS, SOURCE_CODE, INTERVAL);
    }

    @Transactional
    public StatisticalProcessingResult calculateStatistics(
            List<String> assetSymbols,
            String sourceCode,
            String interval
    ) {
        List<String> normalizedAssetSymbols = assetSymbols.stream()
                .map(this::normalizeSymbol)
                .distinct()
                .toList();
        List<VolatilityResult> volatilityResults = normalizedAssetSymbols.stream()
                .map(assetSymbol -> calculateVolatility(assetSymbol, sourceCode, interval))
                .toList();
        List<CorrelationResult> correlationResults = calculateCorrelations(
                normalizedAssetSymbols,
                sourceCode,
                interval
        );
        return new StatisticalProcessingResult(
                volatilityResults,
                volatilityLeaders(volatilityResults),
                correlationResults,
                strongestCorrelations(correlationResults),
                weakestCorrelations(correlationResults)
        );
    }

    @Transactional
    public VolatilityResult calculateVolatility(String symbol, String sourceCode, String interval) {
        Asset asset = resolveAsset(symbol);
        DataSource source = resolveDataSource(sourceCode);
        List<MarketCandle> candles = loadCandles(symbol, sourceCode, interval);
        List<ReturnObservation> observations = closeToCloseReturnObservations(candles);
        List<Double> returns = observations.stream()
                .map(ReturnObservation::value)
                .toList();
        if (returns.size() < 2) {
            throw new IllegalArgumentException("Need 2 returns for volatility");
        }

        double avgReturn = average(returns);
        double stdDev = sampleStandardDeviation(returns, avgReturn);
        double dailyVolatility = stdDev;
        double weeklyVolatility = dailyVolatility * Math.sqrt(WEEK_DAYS);
        double monthlyVolatility = dailyVolatility * Math.sqrt(MONTH_DAYS);
        double annualVolatility = dailyVolatility * Math.sqrt(YEAR_DAYS);
        Instant periodStart = observations.get(0).periodStart();
        Instant periodEnd = observations.get(observations.size() - 1).periodEnd();

        VolatilityResult result = new VolatilityResult(
                normalizeSymbol(symbol),
                sourceCode,
                interval,
                periodStart,
                periodEnd,
                returns.size(),
                decimal(avgReturn),
                decimal(stdDev),
                decimal(dailyVolatility),
                decimal(weeklyVolatility),
                decimal(monthlyVolatility),
                decimal(annualVolatility),
                volatilityDynamics(normalizeSymbol(symbol), observations)
        );
        saveVolatility(asset, source, result);
        return result;
    }

    private void saveVolatility(Asset asset, DataSource source, VolatilityResult result) {
        VolatilityMetric metric = volatilityMetricRepository
                .findByAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
                        asset,
                        source,
                        result.interval(),
                        result.periodStart(),
                        result.periodEnd()
                )
                .orElseGet(VolatilityMetric::new);
        metric.setAsset(asset);
        metric.setSource(source);
        metric.setInterval(result.interval());
        metric.setPeriodStart(result.periodStart());
        metric.setPeriodEnd(result.periodEnd());
        metric.setObservationsCount(result.observationsCount());
        metric.setAverageReturn(result.averageReturn());
        metric.setReturnStandardDeviation(result.returnStandardDeviation());
        metric.setDailyVolatility(result.dailyVolatility());
        metric.setWeeklyVolatility(result.weeklyVolatility());
        metric.setMonthlyVolatility(result.monthlyVolatility());
        metric.setVolatility(result.dailyVolatility());
        metric.setAnnualizedVolatility(result.annualizedVolatility());
        metric.setCalculatedAt(Instant.now());
        volatilityMetricRepository.save(metric);
    }

    @Transactional
    public CorrelationResult calculateCorrelation(
            String baseAssetSymbol,
            String comparedAssetSymbol,
            String sourceCode,
            String interval
    ) {
        Asset baseAsset = resolveAsset(baseAssetSymbol);
        Asset comparedAsset = resolveAsset(comparedAssetSymbol);
        DataSource source = resolveDataSource(sourceCode);

        List<MarketCandle> baseCandles = loadCandles(baseAssetSymbol, sourceCode, interval);
        List<MarketCandle> comparedCandles = loadCandles(comparedAssetSymbol, sourceCode, interval);
        List<ReturnObservation> baseReturnObservations = closeToCloseReturnObservations(baseCandles);
        List<ReturnObservation> comparedReturnObservations = closeToCloseReturnObservations(comparedCandles);
        int observationsCount = Math.min(baseReturnObservations.size(), comparedReturnObservations.size());
        if (observationsCount < 2) {
            throw new IllegalArgumentException("Need 2 pairs for correlation");
        }

        List<ReturnObservation> alignedBaseObservations = baseReturnObservations.subList(
                baseReturnObservations.size() - observationsCount,
                baseReturnObservations.size()
        );
        List<ReturnObservation> alignedComparedObservations = comparedReturnObservations.subList(
                comparedReturnObservations.size() - observationsCount,
                comparedReturnObservations.size()
        );
        List<Double> alignedBaseReturns = alignedBaseObservations.stream()
                .map(ReturnObservation::value)
                .toList();
        List<Double> alignedComparedReturns = alignedComparedObservations.stream()
                .map(ReturnObservation::value)
                .toList();
        double correlation = pearsonCorrelation(alignedBaseReturns, alignedComparedReturns);

        Instant periodStart = later(
                alignedBaseObservations.get(0).periodStart(),
                alignedComparedObservations.get(0).periodStart()
        );
        Instant periodEnd = earlier(
                alignedBaseObservations.get(alignedBaseObservations.size() - 1).periodEnd(),
                alignedComparedObservations.get(alignedComparedObservations.size() - 1).periodEnd()
        );

        CorrelationResult result = new CorrelationResult(
                normalizeSymbol(baseAssetSymbol),
                normalizeSymbol(comparedAssetSymbol),
                sourceCode,
                interval,
                periodStart,
                periodEnd,
                observationsCount,
                decimal(correlation),
                correlationDynamics(
                        normalizeSymbol(baseAssetSymbol),
                        normalizeSymbol(comparedAssetSymbol),
                        alignedBaseObservations,
                        alignedComparedObservations
                )
        );
        saveCorrelation(baseAsset, comparedAsset, source, result);
        return result;
    }

    private void saveCorrelation(
            Asset baseAsset,
            Asset comparedAsset,
            DataSource source,
            CorrelationResult result
    ) {
        CorrelationMetric metric = correlationMetricRepository
                .findByBaseAssetAndComparedAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
                        baseAsset,
                        comparedAsset,
                        source,
                        result.interval(),
                        result.periodStart(),
                        result.periodEnd()
                )
                .orElseGet(CorrelationMetric::new);
        metric.setBaseAsset(baseAsset);
        metric.setComparedAsset(comparedAsset);
        metric.setSource(source);
        metric.setInterval(result.interval());
        metric.setPeriodStart(result.periodStart());
        metric.setPeriodEnd(result.periodEnd());
        metric.setObservationsCount(result.observationsCount());
        metric.setCorrelationCoefficient(result.correlationCoefficient());
        metric.setCalculatedAt(Instant.now());
        correlationMetricRepository.save(metric);
    }

    private List<CorrelationResult> calculateCorrelations(
            List<String> assetSymbols,
            String sourceCode,
            String interval
    ) {
        List<CorrelationResult> results = new ArrayList<>();
        for (int baseIndex = 0; baseIndex < assetSymbols.size(); baseIndex++) {
            for (int comparedIndex = baseIndex + 1; comparedIndex < assetSymbols.size(); comparedIndex++) {
                results.add(calculateCorrelation(
                        assetSymbols.get(baseIndex),
                        assetSymbols.get(comparedIndex),
                        sourceCode,
                        interval
                ));
            }
        }
        return results;
    }

    private List<VolatilityRankingItem> volatilityLeaders(List<VolatilityResult> volatilityResults) {
        List<VolatilityResult> sortedResults = volatilityResults.stream()
                .sorted(Comparator.comparing(VolatilityResult::dailyVolatility).reversed())
                .toList();

        List<VolatilityRankingItem> leaders = new ArrayList<>();
        for (int index = 0; index < sortedResults.size(); index++) {
            VolatilityResult result = sortedResults.get(index);
            leaders.add(new VolatilityRankingItem(
                    index + 1,
                    result.assetSymbol(),
                    result.dailyVolatility(),
                    result.weeklyVolatility(),
                    result.monthlyVolatility(),
                    result.annualizedVolatility()
            ));
        }
        return leaders;
    }

    private List<CorrelationResult> strongestCorrelations(List<CorrelationResult> correlationResults) {
        return correlationResults.stream()
                .sorted(Comparator.comparing(this::absoluteCorrelation).reversed())
                .toList();
    }

    private List<CorrelationResult> weakestCorrelations(List<CorrelationResult> correlationResults) {
        return correlationResults.stream()
                .sorted(Comparator.comparing(this::absoluteCorrelation))
                .toList();
    }

    private BigDecimal absoluteCorrelation(CorrelationResult result) {
        return result.correlationCoefficient().abs();
    }

    private List<MarketCandle> loadCandles(String assetSymbol, String sourceCode, String interval) {
        List<MarketCandle> candles = marketCandleRepository.findForPriceDynamics(assetSymbol, sourceCode, interval);
        if (candles.size() < 3) {
            throw new IllegalArgumentException(
                    "Few candles for stats: asset=" + assetSymbol
                            + ", source=" + sourceCode
                            + ", interval=" + interval
            );
        }
        return candles;
    }

    private List<ReturnObservation> closeToCloseReturnObservations(List<MarketCandle> candles) {
        List<ReturnObservation> returns = new ArrayList<>();
        for (int index = 1; index < candles.size(); index++) {
            BigDecimal previousClose = candles.get(index - 1).getClosePrice();
            BigDecimal currentClose = candles.get(index).getClosePrice();
            if (previousClose.signum() > 0 && currentClose.signum() > 0) {
                double value = currentClose
                        .subtract(previousClose)
                        .divide(previousClose, SCALE, RoundingMode.HALF_UP)
                        .doubleValue();
                returns.add(new ReturnObservation(
                        candles.get(index).getOpenTime(),
                        candles.get(index).getCloseTime(),
                        value
                ));
            }
        }
        return returns;
    }

    private List<VolatilityDynamicsPoint> volatilityDynamics(
            String assetSymbol,
            List<ReturnObservation> returnObservations
    ) {
        List<VolatilityDynamicsPoint> points = new ArrayList<>();
        points.addAll(rollingVolatility(assetSymbol, returnObservations, WEEK_DAYS));
        points.addAll(rollingVolatility(assetSymbol, returnObservations, MONTH_DAYS));
        return points;
    }

    private List<VolatilityDynamicsPoint> rollingVolatility(
            String assetSymbol,
            List<ReturnObservation> returnObservations,
            int windowDays
    ) {
        if (returnObservations.size() < windowDays) {
            return List.of();
        }

        List<VolatilityDynamicsPoint> points = new ArrayList<>();
        for (int index = windowDays - 1; index < returnObservations.size(); index++) {
            List<ReturnObservation> window = returnObservations.subList(index - windowDays + 1, index + 1);
            List<Double> values = values(window);
            double average = average(values);
            double volatility = sampleStandardDeviation(values, average);
            points.add(new VolatilityDynamicsPoint(
                    assetSymbol,
                    window.get(0).periodStart(),
                    window.get(window.size() - 1).periodEnd(),
                    windowDays,
                    decimal(volatility)
            ));
        }
        return points;
    }

    private List<CorrelationDynamicsPoint> correlationDynamics(
            String baseAssetSymbol,
            String comparedAssetSymbol,
            List<ReturnObservation> baseReturns,
            List<ReturnObservation> comparedReturns
    ) {
        if (baseReturns.size() < CORR_WINDOW_DAYS
                || comparedReturns.size() < CORR_WINDOW_DAYS) {
            return List.of();
        }

        List<CorrelationDynamicsPoint> points = new ArrayList<>();
        for (int index = CORR_WINDOW_DAYS - 1; index < baseReturns.size(); index++) {
            List<ReturnObservation> baseWindow =
                    baseReturns.subList(index - CORR_WINDOW_DAYS + 1, index + 1);
            List<ReturnObservation> comparedWindow =
                    comparedReturns.subList(index - CORR_WINDOW_DAYS + 1, index + 1);
            double correlation = pearsonCorrelation(values(baseWindow), values(comparedWindow));
            points.add(new CorrelationDynamicsPoint(
                    baseAssetSymbol,
                    comparedAssetSymbol,
                    later(baseWindow.get(0).periodStart(), comparedWindow.get(0).periodStart()),
                    earlier(
                            baseWindow.get(baseWindow.size() - 1).periodEnd(),
                            comparedWindow.get(comparedWindow.size() - 1).periodEnd()
                    ),
                    CORR_WINDOW_DAYS,
                    decimal(correlation)
            ));
        }
        return points;
    }

    private List<Double> values(List<ReturnObservation> returnObservations) {
        return returnObservations.stream()
                .map(ReturnObservation::value)
                .toList();
    }

    private double average(List<Double> values) {
        return values.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElseThrow();
    }

    private double sampleStandardDeviation(List<Double> values, double average) {
        double squaredDeviationSum = values.stream()
                .mapToDouble(value -> Math.pow(value - average, 2))
                .sum();
        return Math.sqrt(squaredDeviationSum / (values.size() - 1));
    }

    private double pearsonCorrelation(List<Double> first, List<Double> second) {
        double firstAverage = average(first);
        double secondAverage = average(second);
        double numerator = 0;
        double firstSquaredDeviationSum = 0;
        double secondSquaredDeviationSum = 0;

        for (int index = 0; index < first.size(); index++) {
            double firstDeviation = first.get(index) - firstAverage;
            double secondDeviation = second.get(index) - secondAverage;
            numerator += firstDeviation * secondDeviation;
            firstSquaredDeviationSum += Math.pow(firstDeviation, 2);
            secondSquaredDeviationSum += Math.pow(secondDeviation, 2);
        }

        double denominator = Math.sqrt(firstSquaredDeviationSum * secondSquaredDeviationSum);
        if (denominator == 0) {
            return 0;
        }
        return numerator / denominator;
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

    private Instant later(Instant first, Instant second) {
        if (first.isAfter(second)) {
            return first;
        }
        return second;
    }

    private Instant earlier(Instant first, Instant second) {
        if (first.isBefore(second)) {
            return first;
        }
        return second;
    }

    private record ReturnObservation(
            Instant periodStart,
            Instant periodEnd,
            double value
    ) {
    }
}
