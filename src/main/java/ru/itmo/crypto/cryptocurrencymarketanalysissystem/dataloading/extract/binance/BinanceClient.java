package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.binance;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.exception.DataLoadingException;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.binance.dto.BinanceCandleDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.binance.dto.BinanceTickerDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.common.ApiHttpClient;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.common.ApiUriBuilder;

@Component
public class BinanceClient {

    private static final int BINANCE_KLINES_LIMIT = 1000;

    private final DataLoadingProperties properties;
    private final ApiHttpClient apiHttpClient;

    public BinanceClient(DataLoadingProperties properties, ApiHttpClient apiHttpClient) {
        this.properties = properties;
        this.apiHttpClient = apiHttpClient;
    }

    public List<BinanceCandleDto> loadConfiguredHistoricalKlines(String symbol) {
        return loadHistoricalKlines(
                symbol,
                properties.getBinance().getKlineInterval(),
                properties.getBinance().getHistoricalDays()
        );
    }

    public List<BinanceCandleDto> loadHistoricalKlines(String symbol, String interval, int days) {
        Instant end = Instant.now();
        Instant start = end.minus(Duration.ofDays(days));
        return loadKlines(
                symbol,
                interval,
                start,
                end,
                BINANCE_KLINES_LIMIT
        );
    }

    public List<BinanceCandleDto> loadKlines(
            String symbol,
            String interval,
            Instant start,
            Instant end,
            int limit
    ) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("symbol", symbol);
        params.put("interval", interval);
        params.put("startTime", toEpochMillis(start));
        params.put("endTime", toEpochMillis(end));
        params.put("limit", limit);

        URI uri = ApiUriBuilder.build(properties.getBinance().getBaseUrl(), "/api/v3/klines", params);
        JsonNode root = apiHttpClient.getJson(uri);
        if (!root.isArray()) {
            throw new DataLoadingException("Bad Binance klines: " + root);
        }

        List<BinanceCandleDto> klines = new ArrayList<>();
        for (JsonNode item : root) {
            klines.add(BinanceCandleDto.fromJson(item));
        }
        return klines;
    }

    public BinanceTickerDto loadTicker24h(String symbol) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("symbol", symbol);

        URI uri = ApiUriBuilder.build(properties.getBinance().getBaseUrl(), "/api/v3/ticker/24hr", queryParams);
        JsonNode root = apiHttpClient.getJson(uri);
        if (!root.isObject()) {
            throw new DataLoadingException("Bad Binance ticker: " + root);
        }
        return BinanceTickerDto.fromJson(root);
    }

    private Long toEpochMillis(Instant instant) {
        if (instant == null) {
            return null;
        }
        return instant.toEpochMilli();
    }
}
