package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.EtlRun;

public interface EtlRunRepository extends JpaRepository<EtlRun, Long> {
}
