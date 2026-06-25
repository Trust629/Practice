package ru.itmo.crypto.cryptocurrencymarketanalysissystem.dataloading.service;

public record DataLoadingPipelineResult(
        Long runId,
        int assetsProcessed,
        int candlesSaved,
        int marketPointsSaved
) {

    public static DataLoadingPipelineResult skipped() {
        return new DataLoadingPipelineResult(null, 0, 0, 0);
    }
}
