package ru.yandex.practicum.bank.notifications.config;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import ru.yandex.practicum.bank.notifications.persistence.repository.ProcessedNotificationRepository;

import static org.mockito.Mockito.mock;

@TestConfiguration
@ComponentScan(basePackages = {
    "ru.yandex.practicum.bank.notifications.service",
    "ru.yandex.practicum.bank.notifications.cron"
})
public class BusinessLayerTestConfig {

    @Bean
    ProcessedNotificationRepository processedNotificationRepository() {
        return mock(ProcessedNotificationRepository.class);
    }

    @Bean
    MeterRegistry meterRegistry() {
        return new SimpleMeterRegistry();
    }
}
