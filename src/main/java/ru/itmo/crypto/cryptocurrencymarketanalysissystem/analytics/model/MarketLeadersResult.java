package ru.itmo.crypto.cryptocurrencymarketanalysissystem.analytics.model;

import java.util.List;

public record MarketLeadersResult(
        List<MarketLeader> marketCapLeaders,
        List<MarketLeader> volumeLeaders,
        List<MarketLeader> returnLeaders
) {
}
