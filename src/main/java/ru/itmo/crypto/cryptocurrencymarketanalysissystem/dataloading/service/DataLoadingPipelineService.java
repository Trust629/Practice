package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.service;

import java.util.List;
import org.springframework.stereotype.Service;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.binance.BinanceClient;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.binance.dto.BinanceCandleDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.CoinGeckoClient;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto.GeckoChartDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto.GeckoMarketDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.load.MarketDataLoadService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.binance.BinanceTransformer;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.coingecko.CoinGeckoTransformer;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.AssetData;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.AssetMarketData;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.MarketCandleData;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.EtlRun;

@Service
public class DataLoadingPipelineService {

    private final DataLoadingProperties properties;
    private final CoinGeckoClient coinGeckoClient;
    private final BinanceClient binanceClient;
    private final CoinGeckoTransformer coinGeckoTransformer;
    private final BinanceTransformer binanceTransformer;
    private final MarketDataLoadService marketDataLoadService;
    private final DataLoadingService dataLoadingService;

    public DataLoadingPipelineService(
            DataLoadingProperties properties,
            CoinGeckoClient coinGeckoClient,
            BinanceClient binanceClient,
            CoinGeckoTransformer coinGeckoTransformer,
            BinanceTransformer binanceTransformer,
            MarketDataLoadService marketDataLoadService,
            DataLoadingService dataLoadingService
    ) {
        this.properties = properties;
        this.coinGeckoClient = coinGeckoClient;
        this.binanceClient = binanceClient;
        this.coinGeckoTransformer = coinGeckoTransformer;
        this.binanceTransformer = binanceTransformer;
        this.marketDataLoadService = marketDataLoadService;
        this.dataLoadingService = dataLoadingService;
    }

    public DataLoadingPipelineResult runOnce() {
        return runOnce(
                properties.getAssets(),
                properties.getBinance().getKlineInterval(),
                properties.getBinance().getHistoricalDays()
        );
    }

    public DataLoadingPipelineResult runOnce(
            List<DataLoadingProperties.TrackedAsset> assets,
            String interval,
            int days
    ) {
        EtlRun run = dataLoadingService.startRun();
        int assetsProcessed = 0;
        int candlesSaved = 0;
        int marketPointsSaved = 0;

        try {
            List<String> geckoIds = assets.stream()
                    .map(DataLoadingProperties.TrackedAsset::getCoingeckoId)
                    .toList();
            List<GeckoMarketDto> markets = coinGeckoClient.loadMarkets(geckoIds);
            List<AssetData> assetData = coinGeckoTransformer.toAssets(markets);
            assetsProcessed += marketDataLoadService.upsertAssets(assetData);

            List<AssetMarketData> currentPoints = coinGeckoTransformer.toCurrentMarkets(markets);
            marketPointsSaved += marketDataLoadService.upsertAssetMarkets(currentPoints);

            for (DataLoadingProperties.TrackedAsset asset : assets) {
                List<BinanceCandleDto> klines =
                        binanceClient.loadHistoricalKlines(asset.getBinanceSymbol(), interval, days);
                List<MarketCandleData> candles = binanceTransformer.toCandles(asset, klines, interval);
                candlesSaved += marketDataLoadService.upsertCandles(candles);

                GeckoChartDto chart =
                        coinGeckoClient.loadMarketChart(asset.getCoingeckoId(), days);
                List<AssetMarketData> historyPoints =
                        coinGeckoTransformer.toMarketHistory(asset.getCoingeckoId(), chart);
                marketPointsSaved += marketDataLoadService.upsertAssetMarkets(historyPoints);
            }

            dataLoadingService.completeRun(run, assetsProcessed, candlesSaved, marketPointsSaved);
            return new DataLoadingPipelineResult(run.getId(), assetsProcessed, candlesSaved, marketPointsSaved);
        } catch (RuntimeException exception) {
            dataLoadingService.recordError(run, null, "ETL_PIPELINE", null, exception);
            dataLoadingService.failRun(run, exception);
            throw exception;
        }
    }

    public DataLoadingPipelineResult runIfEnabled() {
        if (!properties.isEnabled()) {
            return DataLoadingPipelineResult.skipped();
        }
        return runOnce();
    }

    public DataLoadingPipelineResult runIfEnabled(
            boolean enabled,
            List<DataLoadingProperties.TrackedAsset> assets,
            String interval,
            int days
    ) {
        if (!enabled) {
            return DataLoadingPipelineResult.skipped();
        }
        return runOnce(assets, interval, days);
    }
}
