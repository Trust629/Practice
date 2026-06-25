package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.AssetTypeInfo;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.BasicAssetAnalysis;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketDynamicsAnalysis;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketLeader;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketLeadersResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketOverviewResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsSummary;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.AssetMarket;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetMarketRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetRepository;

@Service
public class MarketOverviewService {

    private static final String COINGECKO_SOURCE = "coingecko";
    private static final int SCALE = 12;
    private static final int PERCENT_SCALE = 6;
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private final AssetRepository assetRepository;
    private final AssetMarketRepository assetMarketRepository;

    public MarketOverviewService(AssetRepository assetRepository, AssetMarketRepository assetMarketRepository) {
        this.assetRepository = assetRepository;
        this.assetMarketRepository = assetMarketRepository;
    }

    @Transactional(readOnly = true)
    public MarketOverviewResult analyze(List<PriceDynamicsSummary> priceDynamics) {
        List<String> assetSymbols = priceDynamics.stream()
                .map(PriceDynamicsSummary::assetSymbol)
                .map(symbol -> symbol.toUpperCase(Locale.ROOT))
                .toList();

        Map<String, List<AssetMarket>> marketPoints = loadMarketPoints(assetSymbols);
        List<BasicAssetAnalysis> basicAnalysis = priceDynamics.stream()
                .map(this::basicAnalysis)
                .toList();
        List<MarketDynamicsAnalysis> dynamicsAnalysis = priceDynamics.stream()
                .map(summary -> dynamicsAnalysis(
                        summary,
                        marketPoints.getOrDefault(summary.assetSymbol().toUpperCase(Locale.ROOT), List.of())
                ))
                .toList();

        return new MarketOverviewResult(
                assetTypes(assetSymbols),
                basicAnalysis,
                dynamicsAnalysis,
                marketLeaders(assetSymbols, marketPoints, dynamicsAnalysis)
        );
    }

    private List<AssetTypeInfo> assetTypes(List<String> symbols) {
        return symbols.stream()
                .map(this::assetType)
                .toList();
    }

    private AssetTypeInfo assetType(String symbol) {
        Asset asset = assetRepository.findBySymbol(symbol)
                .orElseThrow(() -> new IllegalArgumentException("No asset: " + symbol));
        String type = asset.getAssetType() == null || asset.getAssetType().isBlank()
                ? "unknown"
                : asset.getAssetType();
        return new AssetTypeInfo(
                asset.getSymbol(),
                asset.getName(),
                type,
                typeDescription(type)
        );
    }

    private String typeDescription(String type) {
        return switch (type) {
            case "native_coin" -> "\u041d\u0430\u0442\u0438\u0432\u043d\u0430\u044f \u043c\u043e\u043d\u0435\u0442\u0430 \u0431\u043b\u043e\u043a\u0447\u0435\u0439\u043d\u0430";
            case "smart_contract_platform_asset" -> "\u0410\u043a\u0442\u0438\u0432 \u043f\u043b\u0430\u0442\u0444\u043e\u0440\u043c\u044b \u0441\u043c\u0430\u0440\u0442-\u043a\u043e\u043d\u0442\u0440\u0430\u043a\u0442\u043e\u0432";
            default -> "\u0422\u0438\u043f \u0430\u043a\u0442\u0438\u0432\u0430 \u0438\u0437 \u043a\u043e\u043d\u0444\u0438\u0433\u0430";
        };
    }

    private BasicAssetAnalysis basicAnalysis(PriceDynamicsSummary summary) {
        List<BigDecimal> closePrices = summary.points().stream()
                .map(PriceDynamicsPoint::closePrice)
                .sorted()
                .toList();

        return new BasicAssetAnalysis(
                summary.assetSymbol(),
                summary.sourceCode(),
                summary.interval(),
                summary.candlesCount(),
                summary.minPrice(),
                summary.maxPrice(),
                summary.averageClosePrice(),
                median(closePrices),
                sampleStandardDeviation(closePrices, summary.averageClosePrice())
        );
    }

    private MarketDynamicsAnalysis dynamicsAnalysis(
            PriceDynamicsSummary summary,
            List<AssetMarket> marketPoints
    ) {
        PriceDynamicsPoint firstPoint = summary.points().get(0);
        PriceDynamicsPoint lastPoint = summary.points().get(summary.points().size() - 1);
        BigDecimal startVolume = estimatedQuoteVolume(firstPoint);
        BigDecimal endVolume = estimatedQuoteVolume(lastPoint);
        BigDecimal volumeAbsoluteChange = subtractIfPresent(endVolume, startVolume);
        BigDecimal startMarketCap = firstValue(marketPoints, AssetMarket::getMarketCap);
        BigDecimal endMarketCap = lastValue(marketPoints, AssetMarket::getMarketCap);
        BigDecimal marketCapAbsoluteChange = subtractIfPresent(endMarketCap, startMarketCap);

        return new MarketDynamicsAnalysis(
                summary.assetSymbol(),
                summary.sourceCode(),
                summary.interval(),
                summary.periodStart(),
                summary.periodEnd(),
                summary.firstOpenPrice(),
                summary.lastClosePrice(),
                summary.absoluteChange(),
                summary.percentageChange(),
                startVolume,
                endVolume,
                volumeAbsoluteChange,
                percentageChange(volumeAbsoluteChange, startVolume),
                startMarketCap,
                endMarketCap,
                marketCapAbsoluteChange,
                percentageChange(marketCapAbsoluteChange, startMarketCap)
        );
    }

    private MarketLeadersResult marketLeaders(
            List<String> assetSymbols,
            Map<String, List<AssetMarket>> marketPoints,
            List<MarketDynamicsAnalysis> dynamicsAnalysis
    ) {
        Map<String, BigDecimal> marketCapValues = new LinkedHashMap<>();
        Map<String, BigDecimal> volumeValues = new LinkedHashMap<>();
        for (String symbol : assetSymbols) {
            List<AssetMarket> points = marketPoints.getOrDefault(symbol, List.of());
            marketCapValues.put(symbol, lastValue(points, AssetMarket::getMarketCap));
            volumeValues.put(symbol, lastValue(points, AssetMarket::getTotalVolume));
        }

        Map<String, BigDecimal> returnValues = new LinkedHashMap<>();
        for (MarketDynamicsAnalysis analysis : dynamicsAnalysis) {
            returnValues.put(analysis.assetSymbol(), analysis.pricePercentageChange());
        }

        return new MarketLeadersResult(
                rank(marketCapValues),
                rank(volumeValues),
                rank(returnValues)
        );
    }

    private Map<String, List<AssetMarket>> loadMarketPoints(Collection<String> assetSymbols) {
        List<AssetMarket> points = assetMarketRepository.findForVisualization(
                assetSymbols,
                COINGECKO_SOURCE
        );
        Map<String, List<AssetMarket>> grouped = new LinkedHashMap<>();
        for (String symbol : assetSymbols) {
            grouped.put(symbol, new ArrayList<>());
        }
        for (AssetMarket point : points) {
            String symbol = point.getAsset().getSymbol().toUpperCase(Locale.ROOT);
            grouped.computeIfAbsent(symbol, key -> new ArrayList<>()).add(point);
        }
        grouped.values().forEach(list -> list.sort(Comparator.comparing(AssetMarket::getSourceTimestamp)));
        return grouped;
    }

    private List<MarketLeader> rank(Map<String, BigDecimal> values) {
        List<Map.Entry<String, BigDecimal>> sortedValues = values.entrySet().stream()
                .filter(entry -> entry.getValue() != null)
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .toList();

        List<MarketLeader> leaders = new ArrayList<>();
        for (int index = 0; index < sortedValues.size(); index++) {
            Map.Entry<String, BigDecimal> entry = sortedValues.get(index);
            leaders.add(new MarketLeader(index + 1, entry.getKey(), entry.getValue()));
        }
        return leaders;
    }

    private BigDecimal median(List<BigDecimal> sortedValues) {
        if (sortedValues.isEmpty()) {
            return null;
        }
        int middle = sortedValues.size() / 2;
        if (sortedValues.size() % 2 == 1) {
            return sortedValues.get(middle);
        }
        return sortedValues.get(middle - 1)
                .add(sortedValues.get(middle))
                .divide(BigDecimal.valueOf(2), SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal sampleStandardDeviation(List<BigDecimal> values, BigDecimal average) {
        if (values.size() < 2) {
            return BigDecimal.ZERO;
        }
        double averageValue = average.doubleValue();
        double squareSum = values.stream()
                .map(BigDecimal::doubleValue)
                .map(value -> Math.pow(value - averageValue, 2))
                .reduce(0.0, Double::sum);
        return BigDecimal.valueOf(Math.sqrt(squareSum / (values.size() - 1)))
                .setScale(SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal estimatedQuoteVolume(PriceDynamicsPoint point) {
        return point.volume().multiply(point.closePrice());
    }

    private BigDecimal firstValue(
            List<AssetMarket> points,
            Function<AssetMarket, BigDecimal> extractor
    ) {
        return points.stream()
                .map(extractor)
                .filter(value -> value != null)
                .findFirst()
                .orElse(null);
    }

    private BigDecimal lastValue(
            List<AssetMarket> points,
            Function<AssetMarket, BigDecimal> extractor
    ) {
        for (int index = points.size() - 1; index >= 0; index--) {
            BigDecimal value = extractor.apply(points.get(index));
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private BigDecimal subtractIfPresent(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) {
            return null;
        }
        return left.subtract(right);
    }

    private BigDecimal percentageChange(BigDecimal absoluteChange, BigDecimal baseValue) {
        if (absoluteChange == null || baseValue == null || baseValue.signum() == 0) {
            return null;
        }
        return absoluteChange
                .multiply(ONE_HUNDRED)
                .divide(baseValue, PERCENT_SCALE, RoundingMode.HALF_UP);
    }
}
