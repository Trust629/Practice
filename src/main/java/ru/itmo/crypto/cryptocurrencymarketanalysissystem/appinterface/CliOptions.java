package ru.itmo.crypto.cryptocurrencymarketanalysissystem.appinterface;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;

public record CliOptions(
        List<String> assetSymbols,
        int days,
        String interval,
        boolean etlEnabled,
        String reportType,
        Path outputPath,
        boolean helpRequested
) {

    private static final String DEFAULT_REPORT_TYPE = "full";
    private static final Path DEFAULT_OUTPUT_PATH = Path.of("reports", "market-analysis-report.pdf");
    private static final int MAX_DAYS = 3650;
    private static final Set<String> ALLOWED_KEYS = Set.of(
            "assets",
            "days",
            "interval",
            "etl",
            "report",
            "output",
            "help"
    );
    private static final Set<String> BINANCE_INTERVALS = Set.of(
            "1m",
            "3m",
            "5m",
            "15m",
            "30m",
            "1h",
            "2h",
            "4h",
            "6h",
            "8h",
            "12h",
            "1d",
            "3d",
            "1w",
            "1M"
    );

    public CliOptions {
        assetSymbols = List.copyOf(assetSymbols);
    }

    public static CliOptions parse(String[] args, DataLoadingProperties properties) {
        Map<String, String> values = parseArguments(args);
        if (values.containsKey("help")) {
            return new CliOptions(
                    defaultAssetSymbols(properties),
                    properties.getBinance().getHistoricalDays(),
                    properties.getBinance().getKlineInterval(),
                    properties.isEnabled(),
                    DEFAULT_REPORT_TYPE,
                    DEFAULT_OUTPUT_PATH,
                    true
            );
        }

        List<String> assetSymbols = parseAssets(values.get("assets"), properties);
        int days = parsePositiveInt(
                values.get("days"),
                properties.getBinance().getHistoricalDays(),
                "days"
        );
        String interval = parseInterval(values.get("interval"), properties.getBinance().getKlineInterval());
        boolean etlEnabled = parseBoolean(values.get("etl"), properties.isEnabled(), "etl");
        String reportType = valueOrDefault(values.get("report"), DEFAULT_REPORT_TYPE).toLowerCase(Locale.ROOT);
        if (!DEFAULT_REPORT_TYPE.equals(reportType)) {
            throw new IllegalArgumentException("Only --report=full now");
        }
        Path outputPath = parseOutputPath(values.get("output"));

        return new CliOptions(assetSymbols, days, interval, etlEnabled, reportType, outputPath, false);
    }

    public List<DataLoadingProperties.TrackedAsset> selectAssets(DataLoadingProperties properties) {
        Map<String, DataLoadingProperties.TrackedAsset> configuredAssets = new LinkedHashMap<>();
        for (DataLoadingProperties.TrackedAsset asset : properties.getAssets()) {
            configuredAssets.put(normalize(asset.getSymbol()), asset);
        }

        List<DataLoadingProperties.TrackedAsset> selectedAssets = new ArrayList<>();
        for (String symbol : assetSymbols) {
            DataLoadingProperties.TrackedAsset asset = configuredAssets.get(normalize(symbol));
            if (asset == null) {
                throw new IllegalArgumentException("Asset not in config: " + symbol);
            }
            selectedAssets.add(asset);
        }
        return selectedAssets;
    }

    public static String usage() {
        return """
                Usage:
                  java -jar crypto-market-analysis.jar [options]

                Options:
                  --assets=BTC,ETH       Assets from application.yaml to analyze
                  --days=365             Historical period in days, 1..3650
                  --interval=1d          Binance candle interval, e.g. 1h, 4h, 1d
                  --etl=true             Run ETL before analytics
                  --report=full          Report type, currently only full is supported
                  --output=path.pdf      PDF output path, must end with .pdf
                  --help                 Show this message

                Example:
                  java -jar crypto-market-analysis.jar --assets=BTC,ETH --days=365 --interval=1d --etl=true --output=reports/report.pdf
                """;
    }

    private static Map<String, String> parseArguments(String[] args) {
        Map<String, String> values = new LinkedHashMap<>();
        for (int index = 0; index < args.length; index++) {
            String argument = args[index];
            if ("--help".equals(argument) || "-h".equals(argument)) {
                values.put("help", "true");
                continue;
            }
            if (!argument.startsWith("--")) {
                throw new IllegalArgumentException("Bad argument: " + argument);
            }

            String body = argument.substring(2);
            String key;
            String value;
            int separator = body.indexOf('=');
            if (separator >= 0) {
                key = body.substring(0, separator);
                value = body.substring(separator + 1);
            } else {
                key = body;
                if (index + 1 < args.length && !args[index + 1].startsWith("--")) {
                    value = args[++index];
                } else {
                    value = "true";
                }
            }

            key = key.toLowerCase(Locale.ROOT);
            if (!ALLOWED_KEYS.contains(key)) {
                throw new IllegalArgumentException("Bad option: --" + key);
            }
            values.put(key, value);
        }
        return values;
    }

    private static List<String> parseAssets(String value, DataLoadingProperties properties) {
        List<String> symbols = value == null || value.isBlank()
                ? defaultAssetSymbols(properties)
                : splitSymbols(value);
        if (symbols.size() < 2) {
            throw new IllegalArgumentException("Need 2 assets for report");
        }
        return symbols;
    }

    private static List<String> defaultAssetSymbols(DataLoadingProperties properties) {
        return properties.getAssets().stream()
                .map(DataLoadingProperties.TrackedAsset::getSymbol)
                .map(CliOptions::normalize)
                .toList();
    }

    private static List<String> splitSymbols(String value) {
        List<String> symbols = new ArrayList<>();
        for (String item : value.split(",")) {
            String symbol = normalize(item);
            if (!symbol.isBlank() && !symbols.contains(symbol)) {
                symbols.add(symbol);
            }
        }
        return symbols;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private static String valueOrDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static int parsePositiveInt(String value, int defaultValue, String optionName) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            int parsedValue = Integer.parseInt(value.trim());
            if (parsedValue <= 0) {
                throw new IllegalArgumentException("--" + optionName + " > 0");
            }
            if (parsedValue > MAX_DAYS) {
                throw new IllegalArgumentException("--" + optionName + " max is " + MAX_DAYS);
            }
            return parsedValue;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("--" + optionName + " must be number", exception);
        }
    }

    private static String parseInterval(String value, String defaultValue) {
        String interval = valueOrDefault(value, defaultValue);
        if (!BINANCE_INTERVALS.contains(interval)) {
            throw new IllegalArgumentException("Bad Binance interval: " + interval);
        }
        return interval;
    }

    private static Path parseOutputPath(String value) {
        Path path = Path.of(valueOrDefault(value, DEFAULT_OUTPUT_PATH.toString())).normalize();
        Path fileName = path.getFileName();
        if (fileName == null || !fileName.toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException("--output must be .pdf");
        }
        return path;
    }

    private static boolean parseBoolean(String value, boolean defaultValue, String optionName) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        String normalizedValue = value.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(normalizedValue) || "yes".equals(normalizedValue) || "1".equals(normalizedValue)) {
            return true;
        }
        if ("false".equals(normalizedValue) || "no".equals(normalizedValue) || "0".equals(normalizedValue)) {
            return false;
        }
        throw new IllegalArgumentException("--" + optionName + " must be true/false");
    }
}
