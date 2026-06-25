package ru.yandex.practicum.bank.cash.integration.kafka;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import ru.yandex.practicum.bank.contracts.kafka.notifications.CashNotificationKafkaEvent;
import ru.yandex.practicum.bank.domain.BalanceOperationType;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationsKafkaProducerTest {
    private static final String TOPIC = "notifications.cash";
    private static final long SYNC_TIMEOUT_MS = 5000;

    private final KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
    private final NotificationsKafkaProducer producer =
        new NotificationsKafkaProducer(kafkaTemplate, SYNC_TIMEOUT_MS, TOPIC);

    @Test
    void sendCashNotificationReturnsTrueWhenKafkaSendSucceeds() {
        CashNotificationKafkaEvent event =
            new CashNotificationKafkaEvent("operation-1", "alice", BalanceOperationType.DEPOSIT, 100);
        RecordMetadata metadata = new RecordMetadata(new TopicPartition(TOPIC, 0), 0, 5, 0, 0, 0);

        when(kafkaTemplate.send(TOPIC, "operation-1", event))
            .thenReturn(CompletableFuture.completedFuture(new SendResult<>(
                new ProducerRecord<>(TOPIC, "operation-1", event),
                metadata
            )));

        boolean result = producer.sendCashNotification("operation-1", "alice", 100, BalanceOperationType.DEPOSIT);

        assertThat(result).isTrue();
        verify(kafkaTemplate).send(TOPIC, "operation-1", event);
    }

    @Test
    void sendCashNotificationReturnsFalseWhenKafkaSendFails() {
        CashNotificationKafkaEvent event =
            new CashNotificationKafkaEvent("operation-1", "alice", BalanceOperationType.DEPOSIT, 100);

        when(kafkaTemplate.send(TOPIC, "operation-1", event))
            .thenReturn(CompletableFuture.failedFuture(new RuntimeException("kafka failure")));

        boolean result = producer.sendCashNotification("operation-1", "alice", 100, BalanceOperationType.DEPOSIT);

        assertThat(result).isFalse();
        verify(kafkaTemplate).send(TOPIC, "operation-1", event);
    }
}
