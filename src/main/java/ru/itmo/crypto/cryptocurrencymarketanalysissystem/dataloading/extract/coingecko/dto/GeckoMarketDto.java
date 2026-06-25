package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto;

import java.math.BigDecimal;
import java.time.Instant;
import tools.jackson.databind.JsonNode;

public record GeckoMarketDto(
        String id,
        String symbol,
        String name,
        BigDecimal currentPrice,
        BigDecimal marketCap,
        Integer marketCapRank,
        BigDecimal totalVolume,
        BigDecimal high24h,
        BigDecimal low24h,
        BigDecimal priceChange24h,
        BigDecimal priceChangePercentage24h,
        BigDecimal circulatingSupply,
        BigDecimal totalSupply,
        BigDecimal maxSupply,
        Instant lastUpdated
) {

    public static GeckoMarketDto fromJson(JsonNode node) {
        return new GeckoMarketDto(
                text(node, "id"),
                text(node, "symbol"),
                text(node, "name"),
                decimal(node, "current_price"),
                decimal(node, "market_cap"),
                integer(node, "market_cap_rank"),
                decimal(node, "total_volume"),
                decimal(node, "high_24h"),
                decimal(node, "low_24h"),
                decimal(node, "price_change_24h"),
                decimal(node, "price_change_percentage_24h"),
                decimal(node, "circulating_supply"),
                decimal(node, "total_supply"),
                decimal(node, "max_supply"),
                instant(node, "last_updated")
        );
    }

    private static String text(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        if (field == null || field.isNull()) {
            return null;
        }
        return field.asText();
    }

    private static BigDecimal decimal(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        if (field == null || field.isNull()) {
            return null;
        }
        return new BigDecimal(field.asText());
    }

    private static Integer integer(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        if (field == null || field.isNull()) {
            return null;
        }
        return field.asInt();
    }

    private static Instant instant(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        if (field == null || field.isNull()) {
            return null;
        }
        return Instant.parse(field.asText());
    }
}
