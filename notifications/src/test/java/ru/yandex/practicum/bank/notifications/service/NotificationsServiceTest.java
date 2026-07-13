package ru.yandex.practicum.bank.notifications.service;

import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import ru.yandex.practicum.bank.domain.BalanceOperationType;
import ru.yandex.practicum.bank.notifications.config.BusinessLayerTestConfig;
import ru.yandex.practicum.bank.notifications.persistence.repository.ProcessedNotificationRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(classes = BusinessLayerTestConfig.class)
@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = {
    "notifications.cleanup.cron=0 0 * * * *",
    "notifications.cleanup.batch-size=100"
})
class NotificationsServiceTest {
    @Autowired
    private NotificationsService notificationsService;
    @Autowired
    private ProcessedNotificationRepository processedNotificationRepository;
    @Autowired
    private MeterRegistry meterRegistry;

    @BeforeEach
    void resetMocks() {
        reset(processedNotificationRepository);
    }

    @Test
    void sendCashOperationNotificationWritesBusinessLog(CapturedOutput output) {
        when(processedNotificationRepository.createIfMissing("operation-1")).thenReturn(1);

        notificationsService.sendCashOperationNotification(
            "operation-1",
            "alice",
            BalanceOperationType.DEPOSIT,
            100
        );

        verify(processedNotificationRepository).createIfMissing("operation-1");
        assertThat(output).contains("Notification for user alice: deposited 100 rubles.");
    }

    @Test
    void sendCashOperationNotificationIncrementsFailureMetric() {
        double countBefore = counterValue("bank.notification.failed.attempts");
        when(processedNotificationRepository.createIfMissing("operation-1"))
            .thenThrow(new RuntimeException("db failure"));

        assertThatThrownBy(() -> notificationsService.sendCashOperationNotification(
            "operation-1",
            "alice",
            BalanceOperationType.DEPOSIT,
            100
        )).isInstanceOf(RuntimeException.class);

        assertThat(meterRegistry.get("bank.notification.failed.attempts")
            .counter()
            .count()).isEqualTo(countBefore + 1.0);
    }

    private double counterValue(String name) {
        var counter = meterRegistry.find(name).counter();
        return counter == null ? 0.0 : counter.count();
    }
}
