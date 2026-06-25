package ru.itmo.crypto.cryptocurrencymarketanalysissystem.statistics.model;

import java.util.List;

public record StatisticalProcessingResult(
        List<VolatilityResult> volatilityResults,
        List<VolatilityRankingItem> volatilityLeaders,
        List<CorrelationResult> correlationResults,
        List<CorrelationResult> strongestCorrelations,
        List<CorrelationResult> weakestCorrelations
) {
    public StatisticalProcessingResult {
        volatilityResults = List.copyOf(volatilityResults);
        volatilityLeaders = List.copyOf(volatilityLeaders);
        correlationResults = List.copyOf(correlationResults);
        strongestCorrelations = List.copyOf(strongestCorrelations);
        weakestCorrelations = List.copyOf(weakestCorrelations);
    }

    public CorrelationResult correlationResult() {
        if (correlationResults.isEmpty()) {
            throw new IllegalStateException("Correlation result is not available");
        }
        return correlationResults.get(0);
    }
}
