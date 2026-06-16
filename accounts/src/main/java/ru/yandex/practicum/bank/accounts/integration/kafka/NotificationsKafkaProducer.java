package ru.yandex.practicum.bank.accounts.integration.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.bank.accounts.integration.kafka.model.ProfileNotificationKafkaEvent;

@Component
public class NotificationsKafkaProducer {
    private static final Logger log = LoggerFactory.getLogger(NotificationsKafkaProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String profileNotificationsTopic;

    public NotificationsKafkaProducer(
        KafkaTemplate<String, Object> kafkaTemplate,
        @Value("${kafka.topics.notifications.profile}") String profileNotificationsTopic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.profileNotificationsTopic = profileNotificationsTopic;
    }

    public boolean sendProfileUpdateNotification(String operationId, String login) {
        try {
            kafkaTemplate.send(
                profileNotificationsTopic,
                operationId,
                new ProfileNotificationKafkaEvent(operationId, login)
            ).get();
            return true;
        } catch (Exception ex) {
            log.error("Failed to publish profile notification event, operationId={}", operationId, ex);
            return false;
        }
    }
}
