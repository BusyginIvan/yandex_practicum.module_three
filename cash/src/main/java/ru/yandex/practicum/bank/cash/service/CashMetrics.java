package ru.yandex.practicum.bank.cash.service;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class CashMetrics {
    private final MeterRegistry meterRegistry;

    public CashMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void incrementInsufficientFunds(String login) {
        meterRegistry.counter(
            "bank.cash.withdraw.insufficient.funds",
            "login",
            login
        ).increment();
    }
}
