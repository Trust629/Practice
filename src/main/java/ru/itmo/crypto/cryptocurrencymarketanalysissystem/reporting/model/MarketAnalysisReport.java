package ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.model;

import java.time.Instant;
import java.util.List;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.AnomalyEvent;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketOverviewResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsSummary;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.TrendResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.service.DataLoadingPipelineResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.StatisticalProcessingResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization.model.VisualizationResult;

public record MarketAnalysisReport(
        Instant generatedAt,
        DataLoadingPipelineResult dataLoadingResult,
        List<PriceDynamicsSummary> priceDynamics,
        MarketOverviewResult marketOverview,
        StatisticalProcessingResult statisticalProcessingResult,
        List<TrendResult> trends,
        List<AnomalyEvent> anomalyEvents,
        List<ForecastResult> forecasts,
        VisualizationResult visualizationResult
) {
}
