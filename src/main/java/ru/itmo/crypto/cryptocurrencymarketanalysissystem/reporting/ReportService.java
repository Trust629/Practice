package ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.AnomalyEvent;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.ForecastResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.MarketOverviewResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.PriceDynamicsSummary;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model.TrendResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.service.DataLoadingPipelineResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.model.MarketAnalysisReport;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.reporting.pdf.PdfReport;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model.StatisticalProcessingResult;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization.model.VisualizationResult;

@Service
public class ReportService {

    private final PdfReport pdfReport;

    public ReportService(PdfReport pdfReport) {
        this.pdfReport = pdfReport;
    }

    public Path generatePdfReport(
            DataLoadingPipelineResult dataLoadingResult,
            List<PriceDynamicsSummary> priceDynamics,
            MarketOverviewResult marketOverview,
            StatisticalProcessingResult statisticalProcessingResult,
            List<TrendResult> trends,
            List<AnomalyEvent> anomalyEvents,
            List<ForecastResult> forecasts,
            VisualizationResult visualizationResult
    ) {
        return generatePdfReport(
                dataLoadingResult,
                priceDynamics,
                marketOverview,
                statisticalProcessingResult,
                trends,
                anomalyEvents,
                forecasts,
                visualizationResult,
                null
        );
    }

    public Path generatePdfReport(
            DataLoadingPipelineResult dataLoadingResult,
            List<PriceDynamicsSummary> priceDynamics,
            MarketOverviewResult marketOverview,
            StatisticalProcessingResult statisticalProcessingResult,
            List<TrendResult> trends,
            List<AnomalyEvent> anomalyEvents,
            List<ForecastResult> forecasts,
            VisualizationResult visualizationResult,
            Path outputPath
    ) {
        MarketAnalysisReport report = new MarketAnalysisReport(
                Instant.now(),
                dataLoadingResult,
                priceDynamics,
                marketOverview,
                statisticalProcessingResult,
                trends,
                anomalyEvents,
                forecasts,
                visualizationResult
        );
        if (outputPath == null) {
            return pdfReport.write(report);
        }
        return pdfReport.write(report, outputPath);
    }
}
