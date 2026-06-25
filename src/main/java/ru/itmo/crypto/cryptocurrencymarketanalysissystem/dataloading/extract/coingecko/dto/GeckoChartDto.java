package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.exception.DataLoadingException;

public record GeckoChartDto(
        List<GeckoChartPointDto> prices,
        List<GeckoChartPointDto> marketCaps,
        List<GeckoChartPointDto> totalVolumes
) {

    public static GeckoChartDto fromJson(JsonNode node) {
        return new GeckoChartDto(
                points(node, "prices"),
                points(node, "market_caps"),
                points(node, "total_volumes")
        );
    }

    private static List<GeckoChartPointDto> points(JsonNode node, String fieldName) {
        JsonNode array = node.get(fieldName);
        if (array == null || !array.isArray()) {
            throw new DataLoadingException("Bad CoinGecko chart field: " + fieldName);
        }

        List<GeckoChartPointDto> points = new ArrayList<>();
        for (JsonNode item : array) {
            if (!item.isArray() || item.size() < 2) {
                throw new DataLoadingException("Bad CoinGecko chart point: " + item);
            }
            points.add(new GeckoChartPointDto(
                    Instant.ofEpochMilli(item.get(0).asLong()),
                    new BigDecimal(item.get(1).asText())
            ));
        }
        return points;
    }
}
