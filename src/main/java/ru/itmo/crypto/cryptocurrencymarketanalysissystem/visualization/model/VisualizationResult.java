package ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization.model;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public record VisualizationResult(
        List<AssetVisualizationCharts> assetCharts,
        Path priceComparisonChart,
        Path marketCapComparisonChart,
        Path volumeComparisonChart,
        Path volatilityComparisonChart,
        Path volatilityRankingChart,
        Path volatilityDynamicsChart,
        Path marketCapRankingChart,
        Path volumeRankingChart,
        Path returnRankingChart,
        Path correlationHeatmapChart,
        Path correlationGraphChart,
        Path correlationDynamicsChart,
        Path forecastPriceChart,
        Path forecastVolumeChart,
        Path anomaliesChart
) {

    public List<Path> chartPaths() {
        List<Path> paths = new ArrayList<>();
        assetCharts.forEach(assetChart -> paths.addAll(assetChart.chartPaths()));
        paths.addAll(
                List.of(
                    priceComparisonChart,
                    marketCapComparisonChart,
                    volumeComparisonChart,
                    volatilityComparisonChart,
                    volatilityRankingChart,
                    volatilityDynamicsChart,
                    marketCapRankingChart,
                    volumeRankingChart,
                    returnRankingChart,
                    correlationHeatmapChart,
                    correlationGraphChart,
                    correlationDynamicsChart,
                    forecastPriceChart,
                    forecastVolumeChart,
                    anomaliesChart
            )
        );
        return paths;
    }
}
