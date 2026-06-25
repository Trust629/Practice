package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.DataSource;

public interface DataSourceRepository extends JpaRepository<DataSource, Long> {

    Optional<DataSource> findByCode(String code);
}
