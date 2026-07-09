package ru.yandex.practicum.bank.notifications.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.bank.domain.BalanceOperationType;
import ru.yandex.practicum.bank.notifications.persistence.repository.ProcessedNotificationRepository;

import static net.logstash.logback.argument.StructuredArguments.keyValue;

@Service
public class NotificationsService {
    private static final Logger log = LoggerFactory.getLogger(NotificationsService.class);

    private final ProcessedNotificationRepository processedNotificationRepository;
    private final NotificationMetrics notificationMetrics;

    public NotificationsService(
        ProcessedNotificationRepository processedNotificationRepository,
        NotificationMetrics notificationMetrics
    ) {
        this.processedNotificationRepository = processedNotificationRepository;
        this.notificationMetrics = notificationMetrics;
    }

    public void sendCashOperationNotification(
        String operationId,
        String login,
        BalanceOperationType type,
        int amount
    ) {
        try {
            if (processedNotificationRepository.createIfMissing(operationId) == 0) return;

            log.info(
                "Notification for user {}: {} {} rubles.",
                login,
                type == BalanceOperationType.DEPOSIT ? "deposited" : "withdrew",
                amount,
                keyValue("operationId", operationId),
                keyValue("login", login)
            );
        } catch (RuntimeException ex) {
            notificationMetrics.incrementFailedNotifications(login);
            throw ex;
        }
    }

    public void sendProfileUpdateNotification(String operationId, String login) {
        try {
            if (processedNotificationRepository.createIfMissing(operationId) == 0) return;

            log.info(
                "Notification for user {}: profile details were updated.",
                login,
                keyValue("operationId", operationId),
                keyValue("login", login)
            );
        } catch (RuntimeException ex) {
            notificationMetrics.incrementFailedNotifications(login);
            throw ex;
        }
    }

    public void sendTransferNotification(
        String operationId,
        String senderLogin,
        String recipientLogin,
        int amount
    ) {
        try {
            if (processedNotificationRepository.createIfMissing(operationId) == 0) return;

            log.info(
                "Notification for user {}: transferred {} rubles to user {}.",
                senderLogin,
                amount,
                recipientLogin,
                keyValue("operationId", operationId),
                keyValue("login", senderLogin)
            );
        } catch (RuntimeException ex) {
            notificationMetrics.incrementFailedNotifications(senderLogin);
            throw ex;
        }
    }
}
