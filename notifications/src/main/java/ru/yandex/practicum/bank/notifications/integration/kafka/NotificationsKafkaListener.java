package ru.yandex.practicum.bank.notifications.integration.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.bank.contracts.kafka.notifications.CashNotificationKafkaEvent;
import ru.yandex.practicum.bank.contracts.kafka.notifications.ProfileNotificationKafkaEvent;
import ru.yandex.practicum.bank.contracts.kafka.notifications.TransferNotificationKafkaEvent;
import ru.yandex.practicum.bank.notifications.service.NotificationsService;

@Component
public class NotificationsKafkaListener {
    private final NotificationsService notificationsService;

    public NotificationsKafkaListener(NotificationsService notificationsService) {
        this.notificationsService = notificationsService;
    }

    @KafkaListener(id = "cashNotificationsListener", topics = "${kafka.topics.notifications.cash}")
    public void onCashNotification(CashNotificationKafkaEvent event) {
        notificationsService.sendCashOperationNotification(
            event.operationId(),
            event.login(),
            event.type(),
            event.amount()
        );
    }

    @KafkaListener(id = "profileNotificationsListener", topics = "${kafka.topics.notifications.profile}")
    public void onProfileNotification(ProfileNotificationKafkaEvent event) {
        notificationsService.sendProfileUpdateNotification(
            event.operationId(),
            event.login()
        );
    }

    @KafkaListener(id = "transferNotificationsListener", topics = "${kafka.topics.notifications.transfer}")
    public void onTransferNotification(TransferNotificationKafkaEvent event) {
        notificationsService.sendTransferNotification(
            event.operationId(),
            event.senderLogin(),
            event.recipientLogin(),
            event.amount()
        );
    }
}
