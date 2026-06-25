package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.coingecko.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record GeckoChartPointDto(
        Instant timestamp,
        BigDecimal value
) {
}
