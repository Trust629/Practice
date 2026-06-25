package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.AnomalyEvent;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.MarketCandleRepository;

@Service
public class AnomalyDetectionService {

    private static final String SOURCE_CODE = "binance";
    private static final String INTERVAL = "1d";
    private static final BigDecimal PRICE_THRESHOLD_PERCENT = BigDecimal.valueOf(7);
    private static final double VOLUME_STD_MULTIPLIER = 2.5;
    private static final double VOLATILITY_STD_MULTIPLIER = 2.5;
    private static final int VOLUME_MA_WINDOW = 7;
    private static final double VOLUME_MA_MULTIPLIER = 2.0;
    private static final double VOLUME_IQR_MULTIPLIER = 1.5;
    private static final int SCALE = 8;

    private final MarketCandleRepository marketCandleRepository;

    public AnomalyDetectionService(MarketCandleRepository marketCandleRepository) {
        this.marketCandleRepository = marketCandleRepository;
    }

    @Transactional(readOnly = true)
    public List<AnomalyEvent> detectDefaultAnomalies() {
        return detectAnomalies(List.of("BTC", "ETH"), SOURCE_CODE, INTERVAL);
    }

    @Transactional(readOnly = true)
    public List<AnomalyEvent> detectAnomalies(List<String> assetSymbols, String sourceCode, String interval) {
        List<AnomalyEvent> events = new ArrayList<>();
        for (String assetSymbol : assetSymbols) {
            events.addAll(detectAnomalies(assetSymbol, sourceCode, interval));
        }
        return events.stream()
                .sorted(Comparator.comparing(AnomalyEvent::eventTime))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnomalyEvent> detectAnomalies(String assetSymbol, String sourceCode, String interval) {
        List<MarketCandle> candles = marketCandleRepository.findForPriceDynamics(assetSymbol, sourceCode, interval);
        if (candles.size() < 3) {
            return List.of();
        }

        List<AnomalyEvent> events = new ArrayList<>();
        events.addAll(detectPriceMoves(assetSymbol, sourceCode, interval, candles));
        events.addAll(detectVolumeStd(assetSymbol, sourceCode, interval, candles));
        events.addAll(detectVolumeMa(assetSymbol, sourceCode, interval, candles));
        events.addAll(detectVolumeIqr(assetSymbol, sourceCode, interval, candles));
        events.addAll(detectVolatility(assetSymbol, sourceCode, interval, candles));
        return events.stream()
                .sorted(Comparator.comparing(AnomalyEvent::eventTime))
                .toList();
    }

    private List<AnomalyEvent> detectPriceMoves(
            String assetSymbol,
            String sourceCode,
            String interval,
            List<MarketCandle> candles
    ) {
        List<AnomalyEvent> events = new ArrayList<>();
        for (MarketCandle candle : candles) {
            BigDecimal changePercent = percentChange(candle.getClosePrice(), candle.getOpenPrice());
            if (changePercent.compareTo(PRICE_THRESHOLD_PERCENT) >= 0) {
                events.add(event(
                        assetSymbol,
                        sourceCode,
                        interval,
                        candle,
                        "PRICE_GROWTH",
                        changePercent,
                        PRICE_THRESHOLD_PERCENT,
                        "Резкий рост цены за дневную свечу"
                ));
            } else if (changePercent.compareTo(PRICE_THRESHOLD_PERCENT.negate()) <= 0) {
                events.add(event(
                        assetSymbol,
                        sourceCode,
                        interval,
                        candle,
                        "PRICE_DROP",
                        changePercent,
                        PRICE_THRESHOLD_PERCENT.negate(),
                        "Резкое падение цены за дневную свечу"
                ));
            }
        }
        return events;
    }

    private List<AnomalyEvent> detectVolumeStd(
            String assetSymbol,
            String sourceCode,
            String interval,
            List<MarketCandle> candles
    ) {
        List<Double> volumes = candles.stream()
                .map(this::volumeValue)
                .filter(value -> value > 0)
                .toList();
        if (volumes.size() < 3) {
            return List.of();
        }

        double average = volumes.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0);
        double standardDeviation = sampleStandardDeviation(volumes, average);
        double threshold = average + VOLUME_STD_MULTIPLIER * standardDeviation;

        List<AnomalyEvent> events = new ArrayList<>();
        for (MarketCandle candle : candles) {
            double value = volumeValue(candle);
            if (value > threshold) {
                events.add(event(
                        assetSymbol,
                        sourceCode,
                        interval,
                        candle,
                        "VOLUME_SPIKE",
                        decimal(value, 2),
                        decimal(threshold, 2),
                        "Аномально высокий объем торгов"
                ));
            }
        }
        return events;
    }

    private List<AnomalyEvent> detectVolumeMa(
            String assetSymbol,
            String sourceCode,
            String interval,
            List<MarketCandle> candles
    ) {
        if (candles.size() <= VOLUME_MA_WINDOW) {
            return List.of();
        }

        List<AnomalyEvent> events = new ArrayList<>();
        for (int index = VOLUME_MA_WINDOW; index < candles.size(); index++) {
            List<Double> window = candles.subList(index - VOLUME_MA_WINDOW, index).stream()
                    .map(this::volumeValue)
                    .filter(value -> value > 0)
                    .toList();
            if (window.isEmpty()) {
                continue;
            }

            double movingAverage = average(window);
            double threshold = movingAverage * VOLUME_MA_MULTIPLIER;
            double value = volumeValue(candles.get(index));
            if (value > threshold) {
                events.add(event(
                        assetSymbol,
                        sourceCode,
                        interval,
                        candles.get(index),
                        "VOLUME_MA_SPIKE",
                        decimal(value, 2),
                        decimal(threshold, 2),
                        "Объем торгов выше скользящего среднего"
                ));
            }
        }
        return events;
    }

    private List<AnomalyEvent> detectVolumeIqr(
            String assetSymbol,
            String sourceCode,
            String interval,
            List<MarketCandle> candles
    ) {
        List<Double> volumes = candles.stream()
                .map(this::volumeValue)
                .filter(value -> value > 0)
                .sorted()
                .toList();
        if (volumes.size() < 4) {
            return List.of();
        }

        double firstQuartile = percentile(volumes, 0.25);
        double thirdQuartile = percentile(volumes, 0.75);
        double threshold = thirdQuartile + VOLUME_IQR_MULTIPLIER * (thirdQuartile - firstQuartile);

        List<AnomalyEvent> events = new ArrayList<>();
        for (MarketCandle candle : candles) {
            double value = volumeValue(candle);
            if (value > threshold) {
                events.add(event(
                        assetSymbol,
                        sourceCode,
                        interval,
                        candle,
                        "VOLUME_IQR",
                        decimal(value, 2),
                        decimal(threshold, 2),
                        "Объем торгов является выбросом по межквартильному размаху"
                ));
            }
        }
        return events;
    }

    private List<AnomalyEvent> detectVolatility(
            String assetSymbol,
            String sourceCode,
            String interval,
            List<MarketCandle> candles
    ) {
        List<Double> volatilityValues = candles.stream()
                .map(this::candleVolatilityPercent)
                .filter(value -> value > 0)
                .toList();
        if (volatilityValues.size() < 3) {
            return List.of();
        }

        double average = average(volatilityValues);
        double standardDeviation = sampleStandardDeviation(volatilityValues, average);
        double threshold = average + VOLATILITY_STD_MULTIPLIER * standardDeviation;

        List<AnomalyEvent> events = new ArrayList<>();
        for (MarketCandle candle : candles) {
            double value = candleVolatilityPercent(candle);
            if (value > threshold) {
                events.add(event(
                        assetSymbol,
                        sourceCode,
                        interval,
                        candle,
                        "VOLATILITY_SPIKE",
                        decimal(value, 2),
                        decimal(threshold, 2),
                        "Необычно широкий дневной диапазон цены"
                ));
            }
        }
        return events;
    }

    private AnomalyEvent event(
            String assetSymbol,
            String sourceCode,
            String interval,
            MarketCandle candle,
            String eventType,
            BigDecimal metricValue,
            BigDecimal thresholdValue,
            String description
    ) {
        return new AnomalyEvent(
                assetSymbol,
                sourceCode,
                interval,
                candle.getCloseTime(),
                eventType,
                metricValue,
                thresholdValue,
                description
        );
    }

    private BigDecimal percentChange(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return current.subtract(previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(previous, SCALE, RoundingMode.HALF_UP);
    }

    private double volumeValue(MarketCandle candle) {
        BigDecimal value = candle.getQuoteVolume() != null ? candle.getQuoteVolume() : candle.getVolume();
        return value == null ? 0 : value.doubleValue();
    }

    private double candleVolatilityPercent(MarketCandle candle) {
        if (candle.getOpenPrice() == null || candle.getOpenPrice().signum() == 0) {
            return 0;
        }
        return candle.getHighPrice()
                .subtract(candle.getLowPrice())
                .multiply(BigDecimal.valueOf(100))
                .divide(candle.getOpenPrice(), SCALE, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private double average(List<Double> values) {
        return values.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0);
    }

    private double sampleStandardDeviation(List<Double> values, double average) {
        if (values.size() < 2) {
            return 0;
        }
        double squaredDeviationSum = values.stream()
                .mapToDouble(value -> Math.pow(value - average, 2))
                .sum();
        return Math.sqrt(squaredDeviationSum / (values.size() - 1));
    }

    private double percentile(List<Double> sortedValues, double percentile) {
        if (sortedValues.isEmpty()) {
            return 0;
        }
        double position = percentile * (sortedValues.size() - 1);
        int lowerIndex = (int) Math.floor(position);
        int upperIndex = (int) Math.ceil(position);
        if (lowerIndex == upperIndex) {
            return sortedValues.get(lowerIndex);
        }
        double weight = position - lowerIndex;
        return sortedValues.get(lowerIndex) * (1 - weight) + sortedValues.get(upperIndex) * weight;
    }

    private BigDecimal decimal(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }
}
