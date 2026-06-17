package ru.yandex.practicum.bank.transfers.integration.kafka.model;

public record TransferNotificationKafkaEvent(
    String operationId,
    String senderLogin,
    String recipientLogin,
    int amount
) { }
