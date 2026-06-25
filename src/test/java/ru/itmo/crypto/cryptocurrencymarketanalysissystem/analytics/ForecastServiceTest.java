package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.MarketCandleRepository;

@ExtendWith(MockitoExtension.class)
class ForecastServiceTest {

    @Mock
    private MarketCandleRepository marketCandleRepository;

    private ForecastService service;

    @BeforeEach
    void setUp() {
        service = new ForecastService(marketCandleRepository);
    }

    @Test
    void forecastAssetUsesLinearRegressionForPriceAndMovingAverageForVolume() {
        when(marketCandleRepository.findForPriceDynamics("BTC", "binance", "1d")).thenReturn(List.of(
                candle(0, "100", "10"),
                candle(1, "110", "20"),
                candle(2, "120", "30"),
                candle(3, "130", "40"),
                candle(4, "140", "50")
        ));

        ForecastResult result = service.forecastAsset("BTC", "binance", "1d", 2);

        assertThat(result.assetSymbol()).isEqualTo("BTC");
        assertThat(result.horizonDays()).isEqualTo(2);
        assertThat(result.points()).hasSize(2);
        assertThat(result.points().get(0).predictedPrice()).isEqualByComparingTo("150");
        assertThat(result.points().get(1).predictedPrice()).isEqualByComparingTo("160");
        assertThat(result.points().get(0).predictedVolume()).isEqualByComparingTo("30");
        assertThat(result.points().get(1).predictedVolume()).isEqualByComparingTo("30");
    }

    private MarketCandle candle(int day, String closePrice, String volume) {
        Instant openTime = Instant.parse("2025-01-01T00:00:00Z").plusSeconds(day * 86_400L);
        MarketCandle candle = new MarketCandle();
        candle.setOpenTime(openTime);
        candle.setCloseTime(openTime.plusSeconds(86_399L));
        candle.setOpenPrice(decimal(closePrice));
        candle.setHighPrice(decimal(closePrice));
        candle.setLowPrice(decimal(closePrice));
        candle.setClosePrice(decimal(closePrice));
        candle.setVolume(decimal(volume));
        return candle;
    }

    private BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
