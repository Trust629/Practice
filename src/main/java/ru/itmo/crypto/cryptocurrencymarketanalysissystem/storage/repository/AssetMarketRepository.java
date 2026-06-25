package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.AssetMarket;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;

public interface AssetMarketRepository extends JpaRepository<AssetMarket, Long> {

    Optional<AssetMarket> findByAssetAndSourceAndSourceTimestamp(
            Asset asset,
            DataSource source,
            Instant sourceTimestamp
    );

    @Query("""
            select point
            from AssetMarket point
            join fetch point.asset asset
            join fetch point.source source
            where upper(asset.symbol) in :assetSymbols
              and source.code = :sourceCode
            order by asset.symbol asc, point.sourceTimestamp asc
            """)
    List<AssetMarket> findForVisualization(
            @Param("assetSymbols") Collection<String> assetSymbols,
            @Param("sourceCode") String sourceCode
    );
}
