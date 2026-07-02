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

    public NotificationsService(ProcessedNotificationRepository processedNotificationRepository) {
        this.processedNotificationRepository = processedNotificationRepository;
    }

    public void sendCashOperationNotification(
        String operationId,
        String login,
        BalanceOperationType type,
        int amount
    ) {
        if (processedNotificationRepository.createIfMissing(operationId) == 0) return;

        log.info(
            "Notification for user {}: {} {} rubles.",
            login,
            type == BalanceOperationType.DEPOSIT ? "deposited" : "withdrew",
            amount,
            keyValue("operationId", operationId),
            keyValue("login", login)
        );
    }

    public void sendProfileUpdateNotification(String operationId, String login) {
        if (processedNotificationRepository.createIfMissing(operationId) == 0) return;

        log.info(
            "Notification for user {}: profile details were updated.",
            login,
            keyValue("operationId", operationId),
            keyValue("login", login)
        );
    }

    public void sendTransferNotification(
        String operationId,
        String senderLogin,
        String recipientLogin,
        int amount
    ) {
        if (processedNotificationRepository.createIfMissing(operationId) == 0) return;

        log.info(
            "Notification for user {}: transferred {} rubles to user {}.",
            senderLogin,
            amount,
            recipientLogin,
            keyValue("operationId", operationId),
            keyValue("login", senderLogin)
        );
    }
}
