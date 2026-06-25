package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.MarketCandle;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.TradingPair;

public interface MarketCandleRepository extends JpaRepository<MarketCandle, Long> {

    Optional<MarketCandle> findByPairAndIntervalAndOpenTime(TradingPair pair, String interval, Instant openTime);

    @Query("""
            select c
            from MarketCandle c
            join fetch c.pair p
            join fetch p.baseAsset a
            join fetch p.source s
            where upper(a.symbol) = upper(:assetSymbol)
              and s.code = :sourceCode
              and c.interval = :interval
            order by c.openTime asc
            """)
    List<MarketCandle> findForPriceDynamics(
            @Param("assetSymbol") String assetSymbol,
            @Param("sourceCode") String sourceCode,
            @Param("interval") String interval
    );
}
