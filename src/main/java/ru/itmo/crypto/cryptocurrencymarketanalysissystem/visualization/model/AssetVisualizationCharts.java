package ru.itmo.crypto.cryptocurrencymarketanalysissystem.visualization.model;

import java.nio.file.Path;
import java.util.List;

public record AssetVisualizationCharts(
        String assetSymbol,
        Path priceChart,
        Path volumeChart,
        Path returnsChart
) {

    public List<Path> chartPaths() {
        return List.of(priceChart, volumeChart, returnsChart);
    }
}
