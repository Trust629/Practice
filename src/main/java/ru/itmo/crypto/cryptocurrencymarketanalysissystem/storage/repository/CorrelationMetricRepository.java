package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.CorrelationMetric;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;

public interface CorrelationMetricRepository extends JpaRepository<CorrelationMetric, Long> {

    Optional<CorrelationMetric> findByBaseAssetAndComparedAssetAndSourceAndIntervalAndPeriodStartAndPeriodEnd(
            Asset baseAsset,
            Asset comparedAsset,
            DataSource source,
            String interval,
            Instant periodStart,
            Instant periodEnd
    );
}
