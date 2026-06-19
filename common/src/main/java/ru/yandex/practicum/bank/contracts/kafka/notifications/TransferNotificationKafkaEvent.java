package ru.yandex.practicum.bank.contracts.kafka.notifications;

public record TransferNotificationKafkaEvent(
    String operationId,
    String senderLogin,
    String recipientLogin,
    int amount
) { }
