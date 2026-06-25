package ru.itmo.crypto.cryptocurrencymarketanalysissystem.appinterface;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;

class CliOptionsTest {

    @Test
    void shouldParseCommandLineOptions() {
        DataLoadingProperties properties = new DataLoadingProperties();

        CliOptions options = CliOptions.parse(
                new String[] {
                        "--assets=eth,btc",
                        "--days=180",
                        "--interval=1d",
                        "--etl=false",
                        "--output=reports/custom.pdf"
                },
                properties
        );

        assertThat(options.assetSymbols()).containsExactly("ETH", "BTC");
        assertThat(options.days()).isEqualTo(180);
        assertThat(options.interval()).isEqualTo("1d");
        assertThat(options.etlEnabled()).isFalse();
        assertThat(options.outputPath()).isEqualTo(Path.of("reports/custom.pdf"));
        assertThat(options.selectAssets(properties))
                .extracting(DataLoadingProperties.TrackedAsset::getSymbol)
                .containsExactly("ETH", "BTC");
    }

    @Test
    void shouldUseConfigurationDefaultsWhenOptionsAreMissing() {
        DataLoadingProperties properties = new DataLoadingProperties();

        CliOptions options = CliOptions.parse(new String[0], properties);

        assertThat(options.assetSymbols()).containsExactly("BTC", "ETH");
        assertThat(options.days()).isEqualTo(365);
        assertThat(options.interval()).isEqualTo("1d");
        assertThat(options.etlEnabled()).isFalse();
        assertThat(options.reportType()).isEqualTo("full");
    }

    @Test
    void shouldRejectSingleAssetForFullReport() {
        DataLoadingProperties properties = new DataLoadingProperties();

        assertThatThrownBy(() -> CliOptions.parse(new String[] {"--assets=BTC"}, properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Need 2 assets");
    }

    @Test
    void shouldRejectUnknownConfiguredAsset() {
        DataLoadingProperties properties = new DataLoadingProperties();

        CliOptions options = new CliOptions(
                List.of("BTC", "DOGE"),
                365,
                "1d",
                true,
                "full",
                Path.of("reports/report.pdf"),
                false
        );

        assertThatThrownBy(() -> options.selectAssets(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DOGE");
    }

    @Test
    void shouldRejectTooLongHistoricalPeriod() {
        DataLoadingProperties properties = new DataLoadingProperties();

        assertThatThrownBy(() -> CliOptions.parse(new String[] {"--days=5000"}, properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("3650");
    }

    @Test
    void shouldRejectUnsupportedBinanceInterval() {
        DataLoadingProperties properties = new DataLoadingProperties();

        assertThatThrownBy(() -> CliOptions.parse(new String[] {"--interval=2d"}, properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Bad Binance interval");
    }

    @Test
    void shouldRejectNonPdfOutputPath() {
        DataLoadingProperties properties = new DataLoadingProperties();

        assertThatThrownBy(() -> CliOptions.parse(new String[] {"--output=reports/report.txt"}, properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(".pdf");
    }
}
