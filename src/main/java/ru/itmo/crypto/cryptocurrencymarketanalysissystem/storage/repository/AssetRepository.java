package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.Asset;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    Optional<Asset> findByCoingeckoId(String coingeckoId);

    Optional<Asset> findBySymbol(String symbol);
}
