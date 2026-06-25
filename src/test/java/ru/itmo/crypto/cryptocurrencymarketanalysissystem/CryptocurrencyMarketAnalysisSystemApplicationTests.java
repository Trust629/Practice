package ru.itmo.crypto.cryptocurrencymarketanalysissystem;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.Test;

class CryptocurrencyMarketAnalysisSystemApplicationTests {

    @Test
    void applicationClassCanBeLoaded() {
        assertDoesNotThrow(() -> Class.forName(CryptocurrencyMarketAnalysisSystemApplication.class.getName()));
    }
}
