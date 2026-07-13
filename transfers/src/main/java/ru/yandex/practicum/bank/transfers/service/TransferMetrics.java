package ru.yandex.practicum.bank.transfers.service;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class TransferMetrics {
    private final MeterRegistry meterRegistry;

    public TransferMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void incrementInsufficientFunds() {
        meterRegistry.counter("bank.transfer.insufficient.funds").increment();
    }
}
