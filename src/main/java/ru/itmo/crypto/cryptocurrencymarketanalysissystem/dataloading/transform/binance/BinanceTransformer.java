package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.binance;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.exception.DataLoadingException;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.binance.dto.BinanceCandleDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.MarketCandleData;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.TradingPairData;

@Component
public class BinanceTransformer {

    private static final String SOURCE_CODE = "binance";
    private static final String ACTIVE_STATUS = "ACTIVE";

    private final DataLoadingProperties properties;

    public BinanceTransformer(DataLoadingProperties properties) {
        this.properties = properties;
    }

    public List<MarketCandleData> toCandles(
            DataLoadingProperties.TrackedAsset asset,
            List<BinanceCandleDto> klines,
            String interval
    ) {
        TradingPairData pair = toTradingPair(asset);
        return klines.stream()
                .filter(this::hasRequiredPrices)
                .map(kline -> toCandle(pair, kline, interval))
                .toList();
    }

    public TradingPairData toTradingPair(DataLoadingProperties.TrackedAsset asset) {
        String pairSymbol = normalizeSymbol(asset.getBinanceSymbol());
        String baseSymbol = normalizeSymbol(asset.getSymbol());
        return new TradingPairData(
                SOURCE_CODE,
                pairSymbol,
                baseSymbol,
                resolveQuoteAssetSymbol(pairSymbol, baseSymbol),
                ACTIVE_STATUS
        );
    }

    private MarketCandleData toCandle(TradingPairData pair, BinanceCandleDto kline, String interval) {
        return new MarketCandleData(
                pair,
                normalizeInterval(interval),
                kline.openTime(),
                kline.closeTime(),
                kline.openPrice(),
                kline.highPrice(),
                kline.lowPrice(),
                kline.closePrice(),
                kline.volume(),
                kline.quoteVolume(),
                kline.tradesCount()
        );
    }

    private boolean hasRequiredPrices(BinanceCandleDto kline) {
        return isPositive(kline.openPrice())
                && isPositive(kline.highPrice())
                && isPositive(kline.lowPrice())
                && isPositive(kline.closePrice())
                && kline.openTime() != null
                && kline.closeTime() != null;
    }

    private boolean isPositive(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    private String normalizeInterval(String interval) {
        if (interval == null || interval.isBlank()) {
            return properties.getBinance().getKlineInterval();
        }
        return interval.trim();
    }

    private String normalizeSymbol(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            throw new DataLoadingException("Asset symbol missed for Binance");
        }
        return symbol.trim().toUpperCase();
    }

    private String resolveQuoteAssetSymbol(String pairSymbol, String baseSymbol) {
        if (!pairSymbol.startsWith(baseSymbol) || pairSymbol.length() == baseSymbol.length()) {
            throw new DataLoadingException("Can not read quote from Binance symbol: " + pairSymbol);
        }
        return pairSymbol.substring(baseSymbol.length());
    }
}
