package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.exception.DataLoadingException;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto.GeckoChartDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto.GeckoMarketDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.common.ApiHttpClient;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.common.ApiUriBuilder;

@Component
public class CoinGeckoClient {

    private final DataLoadingProperties properties;
    private final ApiHttpClient apiHttpClient;

    public CoinGeckoClient(
            DataLoadingProperties properties,
            ApiHttpClient apiHttpClient
    ) {
        this.properties = properties;
        this.apiHttpClient = apiHttpClient;
    }

    public List<GeckoMarketDto> loadConfiguredMarkets() {
        List<String> ids = properties.getAssets().stream()
                .map(DataLoadingProperties.TrackedAsset::getCoingeckoId)
                .toList();
        return loadMarkets(ids);
    }

    public List<GeckoMarketDto> loadMarkets(Collection<String> coinIds) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("vs_currency", properties.getCoinGecko().getVsCurrency());
        queryParams.put("ids", String.join(",", coinIds));
        queryParams.put("order", "market_cap_desc");
        queryParams.put("per_page", 250);
        queryParams.put("page", 1);
        queryParams.put("sparkline", false);
        queryParams.put("price_change_percentage", "24h");

        URI uri = ApiUriBuilder.build(properties.getCoinGecko().getBaseUrl(), "/coins/markets", queryParams);
        JsonNode root = apiHttpClient.getJson(uri);
        if (!root.isArray()) {
            throw new DataLoadingException("Bad CoinGecko markets: " + root);
        }

        List<GeckoMarketDto> markets = new ArrayList<>();
        for (JsonNode item : root) {
            markets.add(GeckoMarketDto.fromJson(item));
        }
        return markets;
    }

    public GeckoChartDto loadConfiguredMarketChart(String coinId) {
        return loadMarketChart(coinId, properties.getCoinGecko().getMarketChartDays());
    }

    public GeckoChartDto loadMarketChart(String coinId, int days) {
        Map<String, Object> queryParams = new LinkedHashMap<>();
        queryParams.put("vs_currency", properties.getCoinGecko().getVsCurrency());
        queryParams.put("days", days);

        String path = "/coins/" + ApiUriBuilder.encodePathSegment(coinId) + "/market_chart";
        URI uri = ApiUriBuilder.build(properties.getCoinGecko().getBaseUrl(), path, queryParams);
        JsonNode root = apiHttpClient.getJson(uri);
        if (!root.isObject()) {
            throw new DataLoadingException("Bad CoinGecko chart: " + root);
        }
        return GeckoChartDto.fromJson(root);
    }

    public Map<String, GeckoChartDto> loadConfiguredMarketCharts() {
        Map<String, GeckoChartDto> charts = new LinkedHashMap<>();
        for (DataLoadingProperties.TrackedAsset asset : properties.getAssets()) {
            String coinId = asset.getCoingeckoId();
            charts.put(coinId, loadConfiguredMarketChart(coinId));
        }
        return charts;
    }
}
