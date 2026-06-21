package ru.yandex.practicum.bank.cash.integration.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.bank.contracts.kafka.notifications.CashNotificationKafkaEvent;
import ru.yandex.practicum.bank.domain.BalanceOperationType;

import java.util.concurrent.TimeUnit;

@Component
public class NotificationsKafkaProducer {
    private static final Logger log = LoggerFactory.getLogger(NotificationsKafkaProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final long syncTimeoutMs;
    private final String cashNotificationsTopic;

    public NotificationsKafkaProducer(
        KafkaTemplate<String, Object> kafkaTemplate,
        @Value("${kafka.producer.sync-timeout-ms}") long syncTimeoutMs,
        @Value("${kafka.topics.notifications.cash}") String cashNotificationsTopic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.syncTimeoutMs = syncTimeoutMs;
        this.cashNotificationsTopic = cashNotificationsTopic;
    }

    public boolean sendCashNotification(
        String operationId,
        String login,
        int amount,
        BalanceOperationType type
    ) {
        try {
            CashNotificationKafkaEvent event = new CashNotificationKafkaEvent(
                operationId,
                login,
                type,
                amount
            );
            kafkaTemplate.send(cashNotificationsTopic, operationId, event).get(syncTimeoutMs, TimeUnit.MILLISECONDS);
            return true;
        } catch (Exception ex) {
            log.error("Failed to publish cash notification event, operationId={}", operationId, ex);
            return false;
        }
    }
}
