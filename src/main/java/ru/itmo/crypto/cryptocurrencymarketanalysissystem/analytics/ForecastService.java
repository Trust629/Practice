package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.MarketCandleRepository;

@Service
public class ForecastService {

    private static final String SOURCE_CODE = "binance";
    private static final String INTERVAL = "1d";
    private static final int HORIZON_DAYS = 7;
    private static final int PRICE_WINDOW = 30;
    private static final int VOLUME_MA_WINDOW = 7;
    private static final int SCALE = 8;
    private static final long SECONDS_PER_DAY = 86_400L;

    private final MarketCandleRepository marketCandleRepository;

    public ForecastService(MarketCandleRepository marketCandleRepository) {
        this.marketCandleRepository = marketCandleRepository;
    }

    @Transactional(readOnly = true)
    public List<ForecastResult> forecastDefaults() {
        return forecastAssets(List.of("BTC", "ETH"), SOURCE_CODE, INTERVAL);
    }

    @Transactional(readOnly = true)
    public List<ForecastResult> forecastAssets(List<String> assetSymbols, String sourceCode, String interval) {
        return forecastAssets(assetSymbols, sourceCode, interval, HORIZON_DAYS);
    }

    @Transactional(readOnly = true)
    public List<ForecastResult> forecastAssets(
            List<String> assetSymbols,
            String sourceCode,
            String interval,
            int horizonDays
    ) {
        return assetSymbols.stream()
                .map(assetSymbol -> forecastAsset(assetSymbol, sourceCode, interval, horizonDays))
                .toList();
    }

    @Transactional(readOnly = true)
    public ForecastResult forecastAsset(String assetSymbol, String sourceCode, String interval, int horizonDays) {
        List<MarketCandle> candles = marketCandleRepository.findForPriceDynamics(assetSymbol, sourceCode, interval);
        if (candles.size() < 2) {
            throw new IllegalArgumentException(
                    "Need 2 candles for forecast: asset=" + assetSymbol
                            + ", source=" + sourceCode
                            + ", interval=" + interval
            );
        }

        List<MarketCandle> priceWindow = tail(candles, PRICE_WINDOW);
        Line priceLine = fitLine(closePrices(priceWindow));
        BigDecimal predictedVolume = averageVolume(tail(candles, VOLUME_MA_WINDOW));
        Instant lastTime = candles.get(candles.size() - 1).getCloseTime();

        List<ForecastPoint> points = new ArrayList<>();
        for (int day = 1; day <= horizonDays; day++) {
            BigDecimal predictedPrice = decimal(priceLine.at(priceWindow.size() - 1 + day));
            points.add(new ForecastPoint(
                    lastTime.plusSeconds(SECONDS_PER_DAY * day),
                    positiveOrZero(predictedPrice),
                    positiveOrZero(predictedVolume)
            ));
        }

        return new ForecastResult(
                assetSymbol.toUpperCase(Locale.ROOT),
                sourceCode,
                interval,
                "price=linear, volume=ma",
                horizonDays,
                points
        );
    }

    private List<MarketCandle> tail(List<MarketCandle> candles, int size) {
        if (candles.size() <= size) {
            return candles;
        }
        return candles.subList(candles.size() - size, candles.size());
    }

    private List<BigDecimal> closePrices(List<MarketCandle> candles) {
        return candles.stream()
                .map(MarketCandle::getClosePrice)
                .toList();
    }

    private BigDecimal averageVolume(List<MarketCandle> candles) {
        BigDecimal sum = candles.stream()
                .map(MarketCandle::getVolume)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(candles.size()), SCALE, RoundingMode.HALF_UP);
    }

    private Line fitLine(List<BigDecimal> values) {
        int count = values.size();
        double xSum = 0;
        double ySum = 0;
        double xySum = 0;
        double xSquaredSum = 0;

        for (int index = 0; index < count; index++) {
            double x = index;
            double y = values.get(index).doubleValue();
            xSum += x;
            ySum += y;
            xySum += x * y;
            xSquaredSum += x * x;
        }

        double denominator = count * xSquaredSum - xSum * xSum;
        if (denominator == 0) {
            return new Line(0, values.get(count - 1).doubleValue());
        }
        double slope = (count * xySum - xSum * ySum) / denominator;
        double intercept = (ySum - slope * xSum) / count;
        return new Line(slope, intercept);
    }

    private BigDecimal decimal(double value) {
        return BigDecimal.valueOf(value).setScale(SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal positiveOrZero(BigDecimal value) {
        if (value.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return value;
    }

    private record Line(
            double slope,
            double intercept
    ) {

        private double at(double x) {
            return slope * x + intercept;
        }
    }
}
