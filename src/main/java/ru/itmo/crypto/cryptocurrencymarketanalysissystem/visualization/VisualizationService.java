package ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYSeries;
import org.knowm.xchart.style.markers.SeriesMarkers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.AnomalyEvent;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketLeader;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketOverviewResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsSummary;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.TrendResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.CorrelationDynamicsPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.CorrelationResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.VolatilityDynamicsPoint;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.VolatilityRankingItem;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.StatisticalProcessingResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.VolatilityResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.AssetMarket;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository.AssetMarketRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization.model.AssetVisualizationCharts;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization.model.VisualizationResult;

@Service
public class VisualizationService {

    private static final String COINGECKO_SOURCE = "coingecko";

    private final AssetMarketRepository assetMarketRepository;

    public VisualizationService(AssetMarketRepository assetMarketRepository) {
        this.assetMarketRepository = assetMarketRepository;
    }

    @Transactional(readOnly = true)
    public VisualizationResult generateVisualizations(
            List<PriceDynamicsSummary> priceDynamics,
            MarketOverviewResult marketOverview,
            StatisticalProcessingResult statisticalProcessingResult,
            List<TrendResult> trends,
            List<AnomalyEvent> anomalyEvents,
            List<ForecastResult> forecasts
    ) {
        try {
            ChartKit.ensureDir();

            List<AssetVisualizationCharts> assetCharts = new ArrayList<>();
            for (PriceDynamicsSummary summary : priceDynamics) {
                Optional<TrendResult> trend = findTrend(summary.assetSymbol(), trends);
                assetCharts.add(new AssetVisualizationCharts(
                        summary.assetSymbol(),
                        createAssetPriceChart(summary, trend),
                        createAssetVolumeChart(summary),
                        createAssetReturnsChart(summary)
                ));
            }

            List<String> assetSymbols = priceDynamics.stream()
                    .map(PriceDynamicsSummary::assetSymbol)
                    .map(symbol -> symbol.toUpperCase(Locale.ROOT))
                    .toList();
            Map<String, List<AssetMarket>> marketPoints = loadMarketPoints(assetSymbols);
            CorrelationResult correlation = statisticalProcessingResult.correlationResult();

            return new VisualizationResult(
                    assetCharts,
                    createPriceComparisonChart(priceDynamics),
                    createMarketCapComparisonChart(marketPoints),
                    createVolumeComparisonChart(priceDynamics),
                    createVolatilityComparisonChart(statisticalProcessingResult.volatilityResults()),
                    createVolatilityRankingChart(statisticalProcessingResult.volatilityLeaders()),
                    createVolatilityDynamicsChart(statisticalProcessingResult.volatilityResults()),
                    createRankingChart(
                            marketOverview.leaders().marketCapLeaders(),
                            "Лидеры по капитализации",
                            "Капитализация, млрд USD",
                            "ranking-market-cap.png",
                            1_000_000_000
                    ),
                    createRankingChart(
                            marketOverview.leaders().volumeLeaders(),
                            "Лидеры по объему торгов",
                            "Объем, млрд USD",
                            "ranking-volume.png",
                            1_000_000_000
                    ),
                    createRankingChart(
                            marketOverview.leaders().returnLeaders(),
                            "Лидеры по доходности",
                            "Доходность, %",
                            "ranking-return.png",
                            1
                    ),
                    createCorrelationHeatmapChart(correlation),
                    createCorrelationGraphChart(correlation),
                    createCorrelationDynamicsChart(statisticalProcessingResult.correlationResults()),
                    createForecastPriceChart(priceDynamics, forecasts),
                    createForecastVolumeChart(priceDynamics, forecasts),
                    createAnomaliesChart(anomalyEvents)
            );
        } catch (IOException exception) {
            throw new IllegalStateException("Can not make charts", exception);
        }
    }

    private Path createAssetPriceChart(PriceDynamicsSummary summary, Optional<TrendResult> trend) throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Динамика цены " + summary.assetSymbol(),
                "Дата",
                "Цена закрытия, USD"
        );
        XYSeries priceSeries = chart.addSeries(
                summary.assetSymbol(),
                dates(summary.points()),
                doubles(summary.points(), point -> point.closePrice())
        );
        priceSeries.setMarker(SeriesMarkers.NONE);

        trend.ifPresent(trendResult -> {
            XYSeries trendSeries = chart.addSeries(
                    "Линия тренда",
                    List.of(Date.from(summary.periodStart()), Date.from(summary.periodEnd())),
                    List.of(trendResult.startPrice().doubleValue(), trendResult.endPrice().doubleValue())
            );
            trendSeries.setMarker(SeriesMarkers.NONE);
        });

        return ChartKit.save(chart, "asset-" + symbol(summary.assetSymbol()) + "-price.png");
    }

    private Path createAssetVolumeChart(PriceDynamicsSummary summary) throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Объемы торгов " + summary.assetSymbol(),
                "Дата",
                "Объем, " + summary.assetSymbol()
        );
        XYSeries series = chart.addSeries(
                summary.assetSymbol(),
                dates(summary.points()),
                doubles(summary.points(), PriceDynamicsPoint::volume)
        );
        series.setMarker(SeriesMarkers.NONE);
        return ChartKit.save(chart, "asset-" + symbol(summary.assetSymbol()) + "-volume.png");
    }

    private Path createAssetReturnsChart(PriceDynamicsSummary summary) throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Доходность " + summary.assetSymbol(),
                "Дата",
                "Доходность дневной свечи, %"
        );
        XYSeries series = chart.addSeries(
                summary.assetSymbol(),
                dates(summary.points()),
                doubles(summary.points(), PriceDynamicsPoint::percentageChange)
        );
        series.setMarker(SeriesMarkers.NONE);
        return ChartKit.save(chart, "asset-" + symbol(summary.assetSymbol()) + "-returns.png");
    }

    private Path createPriceComparisonChart(List<PriceDynamicsSummary> summaries) throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Сравнение нормализованной цены",
                "Дата",
                "Индекс цены, первая точка = 100"
        );
        for (PriceDynamicsSummary summary : summaries) {
            BigDecimal firstPrice = summary.points().get(0).closePrice();
            XYSeries series = chart.addSeries(
                    summary.assetSymbol(),
                    dates(summary.points()),
                    summary.points().stream()
                            .map(point -> normalized(point.closePrice(), firstPrice))
                            .toList()
            );
            series.setMarker(SeriesMarkers.NONE);
        }
        return ChartKit.save(chart, "comparison-price.png");
    }

    private Path createMarketCapComparisonChart(Map<String, List<AssetMarket>> marketPoints)
            throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Сравнение рыночной капитализации",
                "Дата",
                "Капитализация, млрд USD"
        );
        for (Map.Entry<String, List<AssetMarket>> entry : marketPoints.entrySet()) {
            List<AssetMarket> points = entry.getValue().stream()
                    .filter(point -> point.getMarketCap() != null)
                    .toList();
            if (points.isEmpty()) {
                continue;
            }
            XYSeries series = chart.addSeries(
                    entry.getKey(),
                    points.stream()
                            .map(AssetMarket::getSourceTimestamp)
                            .map(Date::from)
                            .toList(),
                    points.stream()
                            .map(point -> point.getMarketCap().doubleValue() / 1_000_000_000)
                            .toList()
            );
            series.setMarker(SeriesMarkers.NONE);
        }
        return ChartKit.save(chart, "comparison-market-cap.png");
    }

    private Path createVolumeComparisonChart(List<PriceDynamicsSummary> summaries) throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Сравнение объемов торгов",
                "Дата",
                "Оценка объема, млн USD"
        );
        for (PriceDynamicsSummary summary : summaries) {
            XYSeries series = chart.addSeries(
                    summary.assetSymbol(),
                    dates(summary.points()),
                    summary.points().stream()
                            .map(point -> point.volume()
                                    .multiply(point.closePrice())
                                    .doubleValue() / 1_000_000)
                            .toList()
            );
            series.setMarker(SeriesMarkers.NONE);
        }
        return ChartKit.save(chart, "comparison-volume.png");
    }

    private Path createVolatilityComparisonChart(List<VolatilityResult> volatilityResults) throws IOException {
        CategoryChart chart = ChartKit.categoryChart(
                "Сравнение волатильности",
                "Актив",
                "Волатильность, %"
        );
        chart.addSeries(
                "Дневная",
                volatilityResults.stream().map(VolatilityResult::assetSymbol).toList(),
                volatilityResults.stream()
                        .map(result -> result.dailyVolatility().doubleValue() * 100)
                        .toList()
        );
        chart.addSeries(
                "Недельная",
                volatilityResults.stream().map(VolatilityResult::assetSymbol).toList(),
                volatilityResults.stream()
                        .map(result -> result.weeklyVolatility().doubleValue() * 100)
                        .toList()
        );
        chart.addSeries(
                "Месячная",
                volatilityResults.stream().map(VolatilityResult::assetSymbol).toList(),
                volatilityResults.stream()
                        .map(result -> result.monthlyVolatility().doubleValue() * 100)
                        .toList()
        );
        return ChartKit.save(chart, "comparison-volatility.png");
    }

    private Path createVolatilityRankingChart(List<VolatilityRankingItem> volatilityLeaders) throws IOException {
        CategoryChart chart = ChartKit.categoryChart(
                "Наиболее волатильные активы",
                "Актив",
                "Дневная волатильность, %"
        );
        if (volatilityLeaders.isEmpty()) {
            chart.addSeries("Дневная волатильность", List.of("-"), List.of(0));
            return ChartKit.save(chart, "ranking-volatility.png");
        }

        chart.addSeries(
                "Дневная волатильность",
                volatilityLeaders.stream()
                        .map(leader -> leader.rank() + ". " + leader.assetSymbol())
                        .toList(),
                volatilityLeaders.stream()
                        .map(leader -> leader.dailyVolatility().doubleValue() * 100)
                        .toList()
        );
        return ChartKit.save(chart, "ranking-volatility.png");
    }

    private Path createVolatilityDynamicsChart(List<VolatilityResult> volatilityResults) throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Динамика волатильности во времени",
                "Дата",
                "Скользящая волатильность, %"
        );
        boolean hasSeries = false;
        for (VolatilityResult result : volatilityResults) {
            hasSeries = addVolatilityDynamicsSeries(chart, result, 7) || hasSeries;
            hasSeries = addVolatilityDynamicsSeries(chart, result, 30) || hasSeries;
        }
        if (!hasSeries) {
            XYSeries series = chart.addSeries("Нет данных", List.of(new Date()), List.of(0));
            series.setMarker(SeriesMarkers.NONE);
        }
        return ChartKit.save(chart, "volatility-dynamics.png");
    }

    private boolean addVolatilityDynamicsSeries(XYChart chart, VolatilityResult result, int windowDays) {
        List<VolatilityDynamicsPoint> points = result.volatilityDynamics().stream()
                .filter(point -> point.windowDays() == windowDays)
                .toList();
        if (points.isEmpty()) {
            return false;
        }
        XYSeries series = chart.addSeries(
                result.assetSymbol() + " " + windowDays + "d",
                points.stream()
                        .map(VolatilityDynamicsPoint::periodEnd)
                        .map(Date::from)
                        .toList(),
                points.stream()
                        .map(point -> point.volatility().doubleValue() * 100)
                        .toList()
        );
        series.setMarker(SeriesMarkers.NONE);
        return true;
    }

    private Path createRankingChart(
            List<MarketLeader> leaders,
            String title,
            String yAxisTitle,
            String fileName,
            double divisor
    ) throws IOException {
        CategoryChart chart = ChartKit.categoryChart(title, "Актив", yAxisTitle);
        if (leaders.isEmpty()) {
            chart.addSeries("Значение", List.of("-"), List.of(0));
            return ChartKit.save(chart, fileName);
        }

        chart.addSeries(
                "Значение",
                leaders.stream()
                        .map(leader -> leader.rank() + ". " + leader.assetSymbol())
                        .toList(),
                leaders.stream()
                        .map(leader -> leader.value().doubleValue() / divisor)
                        .toList()
        );
        return ChartKit.save(chart, fileName);
    }

    private Path createCorrelationHeatmapChart(CorrelationResult correlation) throws IOException {
        return CorrelationCharts.heatmap(correlation);
    }

    private Path createCorrelationGraphChart(CorrelationResult correlation) throws IOException {
        return CorrelationCharts.graph(correlation);
    }

    private Path createCorrelationDynamicsChart(List<CorrelationResult> correlationResults) throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Динамика корреляции во времени",
                "Дата",
                "Коэффициент корреляции Пирсона"
        );
        boolean hasSeries = false;
        for (CorrelationResult result : correlationResults) {
            List<CorrelationDynamicsPoint> points = result.correlationDynamics();
            if (points.isEmpty()) {
                continue;
            }
            XYSeries series = chart.addSeries(
                    result.baseAssetSymbol() + "/" + result.comparedAssetSymbol(),
                    points.stream()
                            .map(CorrelationDynamicsPoint::periodEnd)
                            .map(Date::from)
                            .toList(),
                    points.stream()
                            .map(point -> point.correlationCoefficient().doubleValue())
                            .toList()
            );
            series.setMarker(SeriesMarkers.NONE);
            hasSeries = true;
        }
        if (!hasSeries) {
            XYSeries series = chart.addSeries("Нет данных", List.of(new Date()), List.of(0));
            series.setMarker(SeriesMarkers.NONE);
        }
        return ChartKit.save(chart, "correlation-dynamics.png");
    }

    private Path createForecastPriceChart(
            List<PriceDynamicsSummary> priceDynamics,
            List<ForecastResult> forecasts
    ) throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Прогноз стоимости активов",
                "Дата",
                "Цена, USD"
        );
        boolean hasSeries = false;
        for (ForecastResult forecast : forecasts) {
            Optional<PriceDynamicsSummary> summary = findSummary(forecast.assetSymbol(), priceDynamics);
            if (summary.isPresent()) {
                List<PriceDynamicsPoint> actualPoints = tail(summary.get().points(), 30);
                XYSeries actualSeries = chart.addSeries(
                        forecast.assetSymbol() + " факт",
                        dates(actualPoints),
                        doubles(actualPoints, PriceDynamicsPoint::closePrice)
                );
                actualSeries.setMarker(SeriesMarkers.NONE);
                hasSeries = true;
            }
            if (!forecast.points().isEmpty()) {
                XYSeries forecastSeries = chart.addSeries(
                        forecast.assetSymbol() + " прогноз",
                        forecastDates(forecast.points()),
                        forecastValues(forecast.points(), ForecastPoint::predictedPrice)
                );
                forecastSeries.setMarker(SeriesMarkers.NONE);
                hasSeries = true;
            }
        }
        if (!hasSeries) {
            XYSeries series = chart.addSeries("Нет данных", List.of(new Date()), List.of(0));
            series.setMarker(SeriesMarkers.NONE);
        }
        return ChartKit.save(chart, "forecast-price.png");
    }

    private Path createForecastVolumeChart(
            List<PriceDynamicsSummary> priceDynamics,
            List<ForecastResult> forecasts
    ) throws IOException {
        XYChart chart = ChartKit.xyChart(
                "Прогноз объемов торгов",
                "Дата",
                "Объем в базовом активе"
        );
        boolean hasSeries = false;
        for (ForecastResult forecast : forecasts) {
            Optional<PriceDynamicsSummary> summary = findSummary(forecast.assetSymbol(), priceDynamics);
            if (summary.isPresent()) {
                List<PriceDynamicsPoint> actualPoints = tail(summary.get().points(), 30);
                XYSeries actualSeries = chart.addSeries(
                        forecast.assetSymbol() + " факт",
                        dates(actualPoints),
                        doubles(actualPoints, PriceDynamicsPoint::volume)
                );
                actualSeries.setMarker(SeriesMarkers.NONE);
                hasSeries = true;
            }
            if (!forecast.points().isEmpty()) {
                XYSeries forecastSeries = chart.addSeries(
                        forecast.assetSymbol() + " прогноз",
                        forecastDates(forecast.points()),
                        forecastValues(forecast.points(), ForecastPoint::predictedVolume)
                );
                forecastSeries.setMarker(SeriesMarkers.NONE);
                hasSeries = true;
            }
        }
        if (!hasSeries) {
            XYSeries series = chart.addSeries("Нет данных", List.of(new Date()), List.of(0));
            series.setMarker(SeriesMarkers.NONE);
        }
        return ChartKit.save(chart, "forecast-volume.png");
    }

    private Path createAnomaliesChart(List<AnomalyEvent> anomalyEvents) throws IOException {
        CategoryChart chart = ChartKit.categoryChart(
                "Обнаруженные аномалии",
                "Тип события",
                "Количество"
        );
        Map<String, Long> grouped = new LinkedHashMap<>();
        for (AnomalyEvent event : anomalyEvents) {
            String key = event.assetSymbol() + " " + compactEventLabel(event.eventType());
            grouped.merge(key, 1L, Long::sum);
        }
        if (grouped.isEmpty()) {
            grouped.put("Нет событий", 0L);
        }
        chart.addSeries("События", new ArrayList<>(grouped.keySet()), new ArrayList<>(grouped.values()));
        return ChartKit.save(chart, "anomalies.png");
    }

    private Map<String, List<AssetMarket>> loadMarketPoints(List<String> assetSymbols) {
        List<AssetMarket> points = assetMarketRepository.findForVisualization(
                assetSymbols,
                COINGECKO_SOURCE
        );
        Map<String, List<AssetMarket>> grouped = new LinkedHashMap<>();
        for (String symbol : assetSymbols) {
            grouped.put(symbol, new ArrayList<>());
        }
        for (AssetMarket point : points) {
            grouped.computeIfAbsent(point.getAsset().getSymbol(), key -> new ArrayList<>()).add(point);
        }
        grouped.values().forEach(list -> list.sort(Comparator.comparing(AssetMarket::getSourceTimestamp)));
        return grouped;
    }

    private Optional<TrendResult> findTrend(String assetSymbol, List<TrendResult> trends) {
        return trends.stream()
                .filter(trend -> trend.assetSymbol().equalsIgnoreCase(assetSymbol))
                .findFirst();
    }

    private Optional<PriceDynamicsSummary> findSummary(
            String assetSymbol,
            List<PriceDynamicsSummary> summaries
    ) {
        return summaries.stream()
                .filter(summary -> summary.assetSymbol().equalsIgnoreCase(assetSymbol))
                .findFirst();
    }

    private List<PriceDynamicsPoint> tail(List<PriceDynamicsPoint> points, int size) {
        if (points.size() <= size) {
            return points;
        }
        return points.subList(points.size() - size, points.size());
    }

    private List<Date> dates(List<PriceDynamicsPoint> points) {
        return points.stream()
                .map(PriceDynamicsPoint::closeTime)
                .map(Date::from)
                .toList();
    }

    private List<Date> forecastDates(List<ForecastPoint> points) {
        return points.stream()
                .map(ForecastPoint::forecastTime)
                .map(Date::from)
                .toList();
    }

    private List<Double> doubles(
            List<PriceDynamicsPoint> points,
            java.util.function.Function<PriceDynamicsPoint, BigDecimal> extractor
    ) {
        return points.stream()
                .map(extractor)
                .map(BigDecimal::doubleValue)
                .toList();
    }

    private List<Double> forecastValues(
            List<ForecastPoint> points,
            java.util.function.Function<ForecastPoint, BigDecimal> extractor
    ) {
        return points.stream()
                .map(extractor)
                .map(BigDecimal::doubleValue)
                .toList();
    }

    private double normalized(BigDecimal value, BigDecimal firstValue) {
        if (firstValue == null || firstValue.signum() == 0) {
            return 0;
        }
        return value.divide(firstValue, 8, java.math.RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();
    }

    private String compactEventLabel(String eventType) {
        return switch (eventType) {
            case "PRICE_CHANGE" -> "price";
            case "PRICE_GROWTH" -> "price +";
            case "PRICE_DROP" -> "price -";
            case "VOLUME_SPIKE" -> "vol";
            case "VOLUME_MA_SPIKE" -> "vol MA";
            case "VOLUME_IQR" -> "vol IQR";
            case "VOLATILITY_SPIKE" -> "volatility";
            default -> eventType;
        };
    }

    private String readableEventType(String eventType) {
        return switch (eventType) {
            case "PRICE_CHANGE" -> "цена";
            case "PRICE_GROWTH" -> "рост цены";
            case "PRICE_DROP" -> "падение цены";
            case "VOLUME_SPIKE" -> "объем";
            case "VOLUME_MA_SPIKE" -> "объем MA";
            case "VOLUME_IQR" -> "объем IQR";
            case "VOLATILITY_SPIKE" -> "волатильность";
            default -> eventType;
        };
    }

    private String symbol(String assetSymbol) {
        return assetSymbol.toLowerCase(Locale.ROOT);
    }
}
