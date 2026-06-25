package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.binance.dto;

import java.math.BigDecimal;
import java.time.Instant;
import tools.jackson.databind.JsonNode;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.exception.DataLoadingException;

public record BinanceCandleDto(
        Instant openTime,
        BigDecimal openPrice,
        BigDecimal highPrice,
        BigDecimal lowPrice,
        BigDecimal closePrice,
        BigDecimal volume,
        Instant closeTime,
        BigDecimal quoteVolume,
        long tradesCount
) {

    private static final int MIN_KLINE_SIZE = 9;

    public static BinanceCandleDto fromJson(JsonNode node) {
        if (!node.isArray() || node.size() < MIN_KLINE_SIZE) {
            throw new DataLoadingException("Bad Binance kline: " + node);
        }

        return new BinanceCandleDto(
                Instant.ofEpochMilli(node.get(0).asLong()),
                decimal(node.get(1)),
                decimal(node.get(2)),
                decimal(node.get(3)),
                decimal(node.get(4)),
                decimal(node.get(5)),
                Instant.ofEpochMilli(node.get(6).asLong()),
                decimal(node.get(7)),
                node.get(8).asLong()
        );
    }

    private static BigDecimal decimal(JsonNode node) {
        return new BigDecimal(node.asText());
    }
}
