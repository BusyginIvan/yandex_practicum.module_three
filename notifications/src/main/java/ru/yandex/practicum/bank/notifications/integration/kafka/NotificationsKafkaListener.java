package ru.yandex.practicum.bank.notifications.integration.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.bank.notifications.integration.kafka.model.CashNotificationKafkaEvent;
import ru.yandex.practicum.bank.notifications.integration.kafka.model.ProfileNotificationKafkaEvent;
import ru.yandex.practicum.bank.notifications.integration.kafka.model.TransferNotificationKafkaEvent;
import ru.yandex.practicum.bank.notifications.service.NotificationsService;

@Component
public class NotificationsKafkaListener {
    private final NotificationsService notificationsService;

    public NotificationsKafkaListener(NotificationsService notificationsService) {
        this.notificationsService = notificationsService;
    }

    @KafkaListener(topics = "${kafka.topics.notifications.cash}")
    public void onCashNotification(CashNotificationKafkaEvent event) {
        notificationsService.sendCashOperationNotification(
            event.operationId(),
            event.login(),
            event.type(),
            event.amount()
        );
    }

    @KafkaListener(topics = "${kafka.topics.notifications.profile}")
    public void onProfileNotification(ProfileNotificationKafkaEvent event) {
        notificationsService.sendProfileUpdateNotification(
            event.operationId(),
            event.login()
        );
    }

    @KafkaListener(topics = "${kafka.topics.notifications.transfer}")
    public void onTransferNotification(TransferNotificationKafkaEvent event) {
        notificationsService.sendTransferNotification(
            event.operationId(),
            event.senderLogin(),
            event.recipientLogin(),
            event.amount()
        );
    }
}
