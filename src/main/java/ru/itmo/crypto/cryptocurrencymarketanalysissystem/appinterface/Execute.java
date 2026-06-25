package ru.itmo.crypto.cryptocurrencymarketanalysissystem.appinterface;

import java.nio.file.Path;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.AnomalyDetectionService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.ForecastService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.MarketAnalyticsService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.MarketOverviewService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.TrendAnalysisService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.AnomalyEvent;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketOverviewResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsSummary;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.TrendResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.config.DataLoadingProperties;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.service.DataLoadingPipelineResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.service.DataLoadingPipelineService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.ReportService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.StatisticalService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.StatisticalProcessingResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization.VisualizationService;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization.model.VisualizationResult;

@Component
public class Execute implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(Execute.class);
    private static final String BINANCE_SOURCE = "binance";

    private final DataLoadingProperties dataLoadingProperties;
    private final DataLoadingPipelineService dataLoadingPipelineService;
    private final MarketAnalyticsService marketAnalyticsService;
    private final MarketOverviewService marketOverviewService;
    private final TrendAnalysisService trendAnalysisService;
    private final AnomalyDetectionService anomalyDetectionService;
    private final ForecastService forecastService;
    private final StatisticalService statisticalService;
    private final ReportService reportService;
    private final VisualizationService visualizationService;

    public Execute(
            DataLoadingProperties dataLoadingProperties,
            DataLoadingPipelineService dataLoadingPipelineService,
            MarketAnalyticsService marketAnalyticsService,
            MarketOverviewService marketOverviewService,
            TrendAnalysisService trendAnalysisService,
            AnomalyDetectionService anomalyDetectionService,
            ForecastService forecastService,
            StatisticalService statisticalService,
            ReportService reportService,
            VisualizationService visualizationService
    ) {
        this.dataLoadingProperties = dataLoadingProperties;
        this.dataLoadingPipelineService = dataLoadingPipelineService;
        this.marketAnalyticsService = marketAnalyticsService;
        this.marketOverviewService = marketOverviewService;
        this.trendAnalysisService = trendAnalysisService;
        this.anomalyDetectionService = anomalyDetectionService;
        this.forecastService = forecastService;
        this.statisticalService = statisticalService;
        this.reportService = reportService;
        this.visualizationService = visualizationService;
    }

    @Override
    public void run(String... args) {
        CliOptions options = CliOptions.parse(args, dataLoadingProperties);
        if (options.helpRequested()) {
            System.out.println(CliOptions.usage());
            return;
        }

        log.info("Market analysis execution started");
        log.info(
                "CLI options: assets={}, days={}, interval={}, etl={}, report={}, output={}",
                options.assetSymbols(),
                options.days(),
                options.interval(),
                options.etlEnabled(),
                options.reportType(),
                options.outputPath()
        );

        DataLoadingPipelineResult result = dataLoadingPipelineService.runIfEnabled(
                options.etlEnabled(),
                options.selectAssets(dataLoadingProperties),
                options.interval(),
                options.days()
        );
        log.info(
                "Data loading finished: runId={}, assetsProcessed={}, candlesSaved={}, marketPointsSaved={}",
                result.runId(),
                result.assetsProcessed(),
                result.candlesSaved(),
                result.marketPointsSaved()
        );

        List<String> symbols = options.assetSymbols();
        String interval = options.interval();

        List<PriceDynamicsSummary> priceDynamics = symbols.stream()
                .map(assetSymbol -> marketAnalyticsService.analyzePriceDynamics(
                        assetSymbol,
                        BINANCE_SOURCE,
                        interval
                ))
                .toList();
        MarketOverviewResult marketOverview = marketOverviewService.analyze(priceDynamics);
        StatisticalProcessingResult statisticalProcessingResult = statisticalService.calculateStatistics(
                symbols,
                BINANCE_SOURCE,
                interval
        );
        List<TrendResult> trends = trendAnalysisService.calculateTrends(symbols, BINANCE_SOURCE, interval);
        List<AnomalyEvent> anomalyEvents = anomalyDetectionService.detectAnomalies(symbols, BINANCE_SOURCE, interval);
        List<ForecastResult> forecasts = forecastService.forecastAssets(symbols, BINANCE_SOURCE, interval);
        log.info(
                "Analysis finished: assets={}, volatilities={}, correlations={}, trends={}, anomalies={}, forecasts={}",
                symbols,
                statisticalProcessingResult.volatilityResults().size(),
                statisticalProcessingResult.correlationResults().size(),
                trends.size(),
                anomalyEvents.size(),
                forecasts.size()
        );

        VisualizationResult visualizationResult = visualizationService.generateVisualizations(
                priceDynamics,
                marketOverview,
                statisticalProcessingResult,
                trends,
                anomalyEvents,
                forecasts
        );
        log.info("Visualization charts generated: {} files", visualizationResult.chartPaths().size());

        Path reportPath = reportService.generatePdfReport(
                result,
                priceDynamics,
                marketOverview,
                statisticalProcessingResult,
                trends,
                anomalyEvents,
                forecasts,
                visualizationResult,
                options.outputPath()
        );
        log.info("PDF report generated: {}", reportPath);

        log.info("Market analysis execution finished");
    }
}
