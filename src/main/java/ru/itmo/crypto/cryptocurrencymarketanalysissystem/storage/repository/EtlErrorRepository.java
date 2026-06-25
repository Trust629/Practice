package ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.itmo.crypto.cryptocurrencymarketanalysissystem.storage.entity.EtlError;

public interface EtlErrorRepository extends JpaRepository<EtlError, Long> {
}
