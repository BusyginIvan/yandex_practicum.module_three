package ru.yandex.practicum.bank.transfers.integration.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.bank.contracts.kafka.notifications.TransferNotificationKafkaEvent;

import java.util.concurrent.TimeUnit;

@Component
public class NotificationsKafkaProducer {
    private static final Logger log = LoggerFactory.getLogger(NotificationsKafkaProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final long syncTimeoutMs;
    private final String transferNotificationsTopic;

    public NotificationsKafkaProducer(
        KafkaTemplate<String, Object> kafkaTemplate,
        @Value("${kafka.producer.sync-timeout-ms}") long syncTimeoutMs,
        @Value("${kafka.topics.notifications.transfer}") String transferNotificationsTopic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.syncTimeoutMs = syncTimeoutMs;
        this.transferNotificationsTopic = transferNotificationsTopic;
    }

    public boolean sendTransferNotification(
        String operationId,
        String senderLogin,
        String recipientLogin,
        int amount
    ) {
        try {
            TransferNotificationKafkaEvent event =
                new TransferNotificationKafkaEvent(operationId, senderLogin, recipientLogin, amount);
            kafkaTemplate.send(transferNotificationsTopic, operationId, event)
                .get(syncTimeoutMs, TimeUnit.MILLISECONDS);
            return true;
        } catch (Exception ex) {
            log.error("Failed to publish transfer notification event, operationId={}", operationId, ex);
            return false;
        }
    }
}
