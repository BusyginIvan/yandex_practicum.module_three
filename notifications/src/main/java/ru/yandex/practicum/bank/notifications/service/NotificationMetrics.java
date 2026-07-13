package ru.yandex.practicum.bank.notifications.service;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class NotificationMetrics {
    private final MeterRegistry meterRegistry;

    public NotificationMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void incrementFailedNotifications() {
        meterRegistry.counter("bank.notification.failed.attempts").increment();
    }
}
