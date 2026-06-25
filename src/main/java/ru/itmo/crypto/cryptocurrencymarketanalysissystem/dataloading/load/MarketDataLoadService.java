package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.load;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.exception.DataLoadingException;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.AssetData;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.AssetMarketData;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.MarketCandleData;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.TradingPairData;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.AssetMarket;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.TradingPair;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetMarketRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.DataSourceRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.MarketCandleRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.TradingPairRepository;

@Service
public class MarketDataLoadService {

    private final AssetRepository assetRepository;
    private final DataSourceRepository dataSourceRepository;
    private final TradingPairRepository tradingPairRepository;
    private final MarketCandleRepository marketCandleRepository;
    private final AssetMarketRepository assetMarketRepository;

    public MarketDataLoadService(
            AssetRepository assetRepository,
            DataSourceRepository dataSourceRepository,
            TradingPairRepository tradingPairRepository,
            MarketCandleRepository marketCandleRepository,
            AssetMarketRepository assetMarketRepository
    ) {
        this.assetRepository = assetRepository;
        this.dataSourceRepository = dataSourceRepository;
        this.tradingPairRepository = tradingPairRepository;
        this.marketCandleRepository = marketCandleRepository;
        this.assetMarketRepository = assetMarketRepository;
    }

    @Transactional
    public int upsertAssets(List<AssetData> assets) {
        for (AssetData asset : assets) {
            upsertAsset(asset);
        }
        return assets.size();
    }

    @Transactional
    public int upsertCandles(List<MarketCandleData> candles) {
        for (MarketCandleData candle : candles) {
            upsertCandle(candle);
        }
        return candles.size();
    }

    @Transactional
    public int upsertAssetMarkets(List<AssetMarketData> points) {
        for (AssetMarketData point : points) {
            upsertAssetMarket(point);
        }
        return points.size();
    }

    private Asset upsertAsset(AssetData data) {
        String coingeckoId = required(data.coingeckoId(), "asset coingecko id");
        Asset asset = assetRepository.findByCoingeckoId(coingeckoId)
                .orElseGet(Asset::new);
        asset.setCoingeckoId(coingeckoId);
        asset.setSymbol(normalizeSymbol(data.symbol()));
        asset.setName(required(data.name(), "asset name"));
        asset.setAssetType(data.assetType());
        return assetRepository.save(asset);
    }

    private MarketCandle upsertCandle(MarketCandleData data) {
        TradingPair pair = upsertTradingPair(data.pair());
        String interval = required(data.interval(), "candle interval");
        Instant openTime = required(data.openTime(), "candle open time");
        MarketCandle candle = marketCandleRepository
                .findByPairAndIntervalAndOpenTime(pair, interval, openTime)
                .orElseGet(MarketCandle::new);

        candle.setPair(pair);
        candle.setInterval(interval);
        candle.setOpenTime(openTime);
        candle.setCloseTime(required(data.closeTime(), "candle close time"));
        candle.setOpenPrice(required(data.openPrice(), "candle open price"));
        candle.setHighPrice(required(data.highPrice(), "candle high price"));
        candle.setLowPrice(required(data.lowPrice(), "candle low price"));
        candle.setClosePrice(required(data.closePrice(), "candle close price"));
        candle.setVolume(required(data.volume(), "candle volume"));
        candle.setQuoteVolume(data.quoteVolume());
        candle.setTradesCount(data.tradesCount());
        return marketCandleRepository.save(candle);
    }

    private TradingPair upsertTradingPair(TradingPairData data) {
        DataSource source = resolveDataSource(data.sourceCode());
        String pairSymbol = normalizeSymbol(data.symbol());
        TradingPair pair = tradingPairRepository.findBySourceAndSymbol(source, pairSymbol)
                .orElseGet(TradingPair::new);

        pair.setSource(source);
        pair.setSymbol(pairSymbol);
        pair.setBaseAsset(resolveAssetBySymbol(data.baseAssetSymbol()));
        pair.setQuoteAssetSymbol(normalizeSymbol(data.quoteAssetSymbol()));
        pair.setStatus(required(data.status(), "trading pair status"));
        return tradingPairRepository.save(pair);
    }

    private AssetMarket upsertAssetMarket(AssetMarketData data) {
        Asset asset = resolveAssetByCoingeckoId(data.coingeckoId());
        DataSource source = resolveDataSource(data.sourceCode());
        var sourceTimestamp = required(data.sourceTimestamp(), "market data timestamp");
        AssetMarket point = assetMarketRepository
                .findByAssetAndSourceAndSourceTimestamp(asset, source, sourceTimestamp)
                .orElseGet(AssetMarket::new);

        point.setAsset(asset);
        point.setSource(source);
        point.setSourceTimestamp(sourceTimestamp);
        point.setPriceUsd(data.priceUsd());
        point.setMarketCap(data.marketCap());
        point.setTotalVolume(data.totalVolume());
        point.setMarketCapRank(data.marketCapRank());
        point.setCirculatingSupply(data.circulatingSupply());
        point.setTotalSupply(data.totalSupply());
        point.setMaxSupply(data.maxSupply());
        return assetMarketRepository.save(point);
    }

    private DataSource resolveDataSource(String code) {
        return dataSourceRepository.findByCode(required(code, "data source code"))
                .orElseThrow(() -> new DataLoadingException("No source: " + code));
    }

    private Asset resolveAssetByCoingeckoId(String coingeckoId) {
        return assetRepository.findByCoingeckoId(required(coingeckoId, "asset coingecko id"))
                .orElseThrow(() -> new DataLoadingException("No asset by CoinGecko id: " + coingeckoId));
    }

    private Asset resolveAssetBySymbol(String symbol) {
        return assetRepository.findBySymbol(normalizeSymbol(symbol))
                .orElseThrow(() -> new DataLoadingException("No asset by symbol: " + symbol));
    }

    private String normalizeSymbol(String symbol) {
        return required(symbol, "symbol").toUpperCase(Locale.ROOT);
    }

    private <T> T required(T value, String fieldName) {
        if (value == null) {
            throw new DataLoadingException(fieldName + " missed");
        }
        return value;
    }

    private String required(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new DataLoadingException(fieldName + " missed");
        }
        return value.trim();
    }
}
