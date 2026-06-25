package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "crypto.data-loading")
public class DataLoadingProperties {

    private boolean enabled;

    @NotEmpty
    private List<@Valid TrackedAsset> assets = defaultAssets();

    @Valid
    private Binance binance = new Binance();

    @Valid
    private CoinGecko coinGecko = new CoinGecko();

    private Duration requestTimeout = Duration.ofSeconds(15);

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<TrackedAsset> getAssets() {
        return assets;
    }

    public void setAssets(List<TrackedAsset> assets) {
        this.assets = assets;
    }

    public Binance getBinance() {
        return binance;
    }

    public void setBinance(Binance binance) {
        this.binance = binance;
    }

    public CoinGecko getCoinGecko() {
        return coinGecko;
    }

    public void setCoinGecko(CoinGecko coinGecko) {
        this.coinGecko = coinGecko;
    }

    public Duration getRequestTimeout() {
        return requestTimeout;
    }

    public void setRequestTimeout(Duration requestTimeout) {
        this.requestTimeout = requestTimeout;
    }

    private static List<TrackedAsset> defaultAssets() {
        List<TrackedAsset> defaults = new ArrayList<>();
        defaults.add(new TrackedAsset("bitcoin", "BTC", "Bitcoin", "native_coin", "BTCUSDT"));
        defaults.add(new TrackedAsset("ethereum", "ETH", "Ethereum", "smart_contract_platform_asset", "ETHUSDT"));
        return defaults;
    }

    public static class TrackedAsset {

        @NotBlank
        private String coingeckoId;

        @NotBlank
        private String symbol;

        @NotBlank
        private String name;

        @NotBlank
        private String assetType;

        @NotBlank
        private String binanceSymbol;

        public TrackedAsset() {
        }

        public TrackedAsset(String coingeckoId, String symbol, String name, String assetType, String binanceSymbol) {
            this.coingeckoId = coingeckoId;
            this.symbol = symbol;
            this.name = name;
            this.assetType = assetType;
            this.binanceSymbol = binanceSymbol;
        }

        public String getCoingeckoId() {
            return coingeckoId;
        }

        public void setCoingeckoId(String coingeckoId) {
            this.coingeckoId = coingeckoId;
        }

        public String getSymbol() {
            return symbol;
        }

        public void setSymbol(String symbol) {
            this.symbol = symbol;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getAssetType() {
            return assetType;
        }

        public void setAssetType(String assetType) {
            this.assetType = assetType;
        }

        public String getBinanceSymbol() {
            return binanceSymbol;
        }

        public void setBinanceSymbol(String binanceSymbol) {
            this.binanceSymbol = binanceSymbol;
        }
    }

    public static class Binance {

        @NotBlank
        private String baseUrl = "https://api.binance.com";

        @NotBlank
        private String klineInterval = "1d";

        @Positive
        private int historicalDays = 365;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getKlineInterval() {
            return klineInterval;
        }

        public void setKlineInterval(String klineInterval) {
            this.klineInterval = klineInterval;
        }

        public int getHistoricalDays() {
            return historicalDays;
        }

        public void setHistoricalDays(int historicalDays) {
            this.historicalDays = historicalDays;
        }
    }

    public static class CoinGecko {

        @NotBlank
        private String baseUrl = "https://api.coingecko.com/api/v3";

        @NotBlank
        private String vsCurrency = "usd";

        @Positive
        private int marketChartDays = 365;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getVsCurrency() {
            return vsCurrency;
        }

        public void setVsCurrency(String vsCurrency) {
            this.vsCurrency = vsCurrency;
        }

        public int getMarketChartDays() {
            return marketChartDays;
        }

        public void setMarketChartDays(int marketChartDays) {
            this.marketChartDays = marketChartDays;
        }
    }
}
