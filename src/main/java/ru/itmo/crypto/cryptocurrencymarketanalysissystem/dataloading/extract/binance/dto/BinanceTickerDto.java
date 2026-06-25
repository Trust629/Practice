package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.binance.dto;

import java.math.BigDecimal;
import java.time.Instant;
import tools.jackson.databind.JsonNode;

public record BinanceTickerDto(
        String symbol,
        BigDecimal lastPrice,
        BigDecimal openPrice,
        BigDecimal highPrice,
        BigDecimal lowPrice,
        BigDecimal volume,
        BigDecimal quoteVolume,
        Instant openTime,
        Instant closeTime,
        long tradesCount
) {

    public static BinanceTickerDto fromJson(JsonNode node) {
        return new BinanceTickerDto(
                text(node, "symbol"),
                decimal(node, "lastPrice"),
                decimal(node, "openPrice"),
                decimal(node, "highPrice"),
                decimal(node, "lowPrice"),
                decimal(node, "volume"),
                decimal(node, "quoteVolume"),
                instant(node, "openTime"),
                instant(node, "closeTime"),
                number(node, "count")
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

    private static Instant instant(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        if (field == null || field.isNull()) {
            return null;
        }
        return Instant.ofEpochMilli(field.asLong());
    }

    private static long number(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        if (field == null || field.isNull()) {
            return 0;
        }
        return field.asLong();
    }
}
