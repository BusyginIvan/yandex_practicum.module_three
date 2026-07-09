package ru.yandex.practicum.bank.transfers.service;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class TransferMetrics {
    private final MeterRegistry meterRegistry;

    public TransferMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void incrementInsufficientFunds(String senderLogin, String recipientLogin) {
        meterRegistry.counter(
            "bank.transfer.insufficient.funds",
            "senderLogin",
            senderLogin,
            "recipientLogin",
            recipientLogin
        ).increment();
    }
}
