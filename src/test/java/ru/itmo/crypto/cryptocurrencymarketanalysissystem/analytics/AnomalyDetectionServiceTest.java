package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.AnomalyEvent;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.MarketCandleRepository;

@ExtendWith(MockitoExtension.class)
class AnomalyDetectionServiceTest {

    @Mock
    private MarketCandleRepository marketCandleRepository;

    private AnomalyDetectionService service;

    @BeforeEach
    void setUp() {
        service = new AnomalyDetectionService(marketCandleRepository);
    }

    @Test
    void detectAnomaliesFindsPriceChangesAndVolumeSpikes() {
        List<MarketCandle> candles = new ArrayList<>();
        for (int day = 0; day < 20; day++) {
            candles.add(candle(day, "100", "101", "100"));
        }
        candles.add(candle(day(20), "100", "108", "100", "108", "100"));
        candles.add(candle(day(21), "100", "100", "90", "90", "100"));
        candles.add(candle(day(22), "100", "101", "100", "101", "10000"));

        when(marketCandleRepository.findForPriceDynamics("BTC", "binance", "1d")).thenReturn(candles);

        List<AnomalyEvent> events = service.detectAnomalies("BTC", "binance", "1d");

        assertThat(events)
                .extracting(AnomalyEvent::eventType)
                .contains(
                        "PRICE_GROWTH",
                        "PRICE_DROP",
                        "VOLUME_SPIKE",
                        "VOLUME_MA_SPIKE",
                        "VOLUME_IQR",
                        "VOLATILITY_SPIKE"
                );
        assertThat(events)
                .allMatch(event -> event.assetSymbol().equals("BTC"))
                .allMatch(event -> event.sourceCode().equals("binance"))
                .allMatch(event -> event.interval().equals("1d"));
    }

    private MarketCandle candle(int day, String openPrice, String closePrice, String quoteVolume) {
        return candle(day(day), openPrice, closePrice, openPrice, closePrice, quoteVolume);
    }

    private MarketCandle candle(
            Instant openTime,
            String openPrice,
            String highPrice,
            String lowPrice,
            String closePrice,
            String quoteVolume
    ) {
        MarketCandle candle = new MarketCandle();
        candle.setOpenTime(openTime);
        candle.setCloseTime(openTime.plusSeconds(86_399L));
        candle.setOpenPrice(decimal(openPrice));
        candle.setHighPrice(decimal(highPrice));
        candle.setLowPrice(decimal(lowPrice));
        candle.setClosePrice(decimal(closePrice));
        candle.setVolume(BigDecimal.ONE);
        candle.setQuoteVolume(decimal(quoteVolume));
        return candle;
    }

    private Instant day(int day) {
        Instant openTime = Instant.parse("2025-01-01T00:00:00Z").plusSeconds(day * 86_400L);
        return openTime;
    }

    private BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
