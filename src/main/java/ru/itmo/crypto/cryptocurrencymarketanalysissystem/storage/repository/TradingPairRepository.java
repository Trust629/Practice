package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.TradingPair;

public interface TradingPairRepository extends JpaRepository<TradingPair, Long> {

    Optional<TradingPair> findBySourceAndSymbol(DataSource source, String symbol);
}
