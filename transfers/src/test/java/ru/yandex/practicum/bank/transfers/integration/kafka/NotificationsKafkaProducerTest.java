package ru.yandex.practicum.bank.transfers.integration.kafka;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import ru.yandex.practicum.bank.contracts.kafka.notifications.TransferNotificationKafkaEvent;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationsKafkaProducerTest {
    private static final String TOPIC = "notifications.transfer";
    private static final long SYNC_TIMEOUT_MS = 5000;

    private final KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
    private final NotificationsKafkaProducer producer =
        new NotificationsKafkaProducer(kafkaTemplate, SYNC_TIMEOUT_MS, TOPIC);

    @Test
    void sendTransferNotificationReturnsTrueWhenKafkaSendSucceeds() {
        TransferNotificationKafkaEvent event =
            new TransferNotificationKafkaEvent("operation-1", "alice", "bob", 250);
        RecordMetadata metadata = new RecordMetadata(new TopicPartition(TOPIC, 0), 0, 5, 0, 0, 0);

        when(kafkaTemplate.send(TOPIC, "operation-1", event))
            .thenReturn(CompletableFuture.completedFuture(new SendResult<>(
                new ProducerRecord<>(TOPIC, "operation-1", event),
                metadata
            )));

        boolean result = producer.sendTransferNotification("operation-1", "alice", "bob", 250);

        assertThat(result).isTrue();
        verify(kafkaTemplate).send(TOPIC, "operation-1", event);
    }

    @Test
    void sendTransferNotificationReturnsFalseWhenKafkaSendFails() {
        TransferNotificationKafkaEvent event =
            new TransferNotificationKafkaEvent("operation-1", "alice", "bob", 250);

        when(kafkaTemplate.send(TOPIC, "operation-1", event))
            .thenReturn(CompletableFuture.failedFuture(new RuntimeException("kafka failure")));

        boolean result = producer.sendTransferNotification("operation-1", "alice", "bob", 250);

        assertThat(result).isFalse();
        verify(kafkaTemplate).send(TOPIC, "operation-1", event);
    }
}
