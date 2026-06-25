package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsSummary;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.MarketCandleRepository;

@Service
public class MarketAnalyticsService {

    private static final String SOURCE_CODE = "binance";
    private static final String INTERVAL = "1d";
    private static final int SCALE = 12;
    private static final int PERCENT_SCALE = 6;
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private final MarketCandleRepository marketCandleRepository;

    public MarketAnalyticsService(MarketCandleRepository marketCandleRepository) {
        this.marketCandleRepository = marketCandleRepository;
    }

    @Transactional(readOnly = true)
    public PriceDynamicsSummary analyzeDefaultDailyDynamics(String assetSymbol) {
        return analyzePriceDynamics(assetSymbol, SOURCE_CODE, INTERVAL);
    }

    @Transactional(readOnly = true)
    public PriceDynamicsSummary analyzePriceDynamics(String assetSymbol, String sourceCode, String interval) {
        List<MarketCandle> candles = marketCandleRepository.findForPriceDynamics(assetSymbol, sourceCode, interval);
        if (candles.isEmpty()) {
            throw new IllegalArgumentException(
                    "No market candles found for asset=" + assetSymbol
                            + ", source=" + sourceCode
                            + ", interval=" + interval
            );
        }

        MarketCandle first = candles.get(0);
        MarketCandle last = candles.get(candles.size() - 1);
        BigDecimal firstOpenPrice = first.getOpenPrice();
        BigDecimal lastClosePrice = last.getClosePrice();

        List<PriceDynamicsPoint> points = candles.stream()
                .map(this::toPoint)
                .toList();

        BigDecimal minPrice = candles.stream()
                .map(MarketCandle::getLowPrice)
                .min(BigDecimal::compareTo)
                .orElseThrow();
        BigDecimal maxPrice = candles.stream()
                .map(MarketCandle::getHighPrice)
                .max(BigDecimal::compareTo)
                .orElseThrow();
        BigDecimal totalVolume = candles.stream()
                .map(MarketCandle::getVolume)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal closePriceSum = candles.stream()
                .map(MarketCandle::getClosePrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal averageClosePrice = closePriceSum.divide(
                BigDecimal.valueOf(candles.size()),
                SCALE,
                RoundingMode.HALF_UP
        );

        BigDecimal absoluteChange = lastClosePrice.subtract(firstOpenPrice);

        return new PriceDynamicsSummary(
                assetSymbol.toUpperCase(),
                sourceCode,
                interval,
                first.getOpenTime(),
                last.getCloseTime(),
                candles.size(),
                firstOpenPrice,
                lastClosePrice,
                absoluteChange,
                percentageChange(absoluteChange, firstOpenPrice),
                minPrice,
                maxPrice,
                averageClosePrice,
                totalVolume,
                points
        );
    }

    private PriceDynamicsPoint toPoint(MarketCandle candle) {
        BigDecimal absoluteChange = candle.getClosePrice().subtract(candle.getOpenPrice());
        return new PriceDynamicsPoint(
                candle.getOpenTime(),
                candle.getCloseTime(),
                candle.getOpenPrice(),
                candle.getClosePrice(),
                candle.getHighPrice(),
                candle.getLowPrice(),
                candle.getVolume(),
                absoluteChange,
                percentageChange(absoluteChange, candle.getOpenPrice())
        );
    }

    private BigDecimal percentageChange(BigDecimal absoluteChange, BigDecimal baseValue) {
        if (baseValue == null || baseValue.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return absoluteChange
                .multiply(ONE_HUNDRED)
                .divide(baseValue, PERCENT_SCALE, RoundingMode.HALF_UP);
    }
}
