package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.binance;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.extract.binance.dto.BinanceCandleDto;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.transform.model.MarketCandleData;

class BinanceTransformerTest {

    @Test
    void shouldKeepRequestedIntervalInCandleData() {
        BinanceTransformer transformer = new BinanceTransformer(new DataLoadingProperties());
        DataLoadingProperties.TrackedAsset btc = new DataLoadingProperties.TrackedAsset(
                "bitcoin",
                "BTC",
                "Bitcoin",
                "native_coin",
                "BTCUSDT"
        );
        BinanceCandleDto candle = new BinanceCandleDto(
                Instant.parse("2026-06-01T00:00:00Z"),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(110),
                BigDecimal.valueOf(90),
                BigDecimal.valueOf(105),
                BigDecimal.valueOf(42),
                Instant.parse("2026-06-01T03:59:59Z"),
                BigDecimal.valueOf(4_200),
                12
        );

        List<MarketCandleData> candles = transformer.toCandles(btc, List.of(candle), "4h");

        assertThat(candles).hasSize(1);
        assertThat(candles.get(0).interval()).isEqualTo("4h");
    }
}
