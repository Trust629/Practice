package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.VolatilityMetric;

public interface VolatilityMetricRepository extends JpaRepository<VolatilityMetric, Long> {

    Optional<VolatilityMetric> findByAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
            Asset asset,
            DataSource source,
            String interval,
            Instant periodStart,
            Instant periodEnd
    );
}
