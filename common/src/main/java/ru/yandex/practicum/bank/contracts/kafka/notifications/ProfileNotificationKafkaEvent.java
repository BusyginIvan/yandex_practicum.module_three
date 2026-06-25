package ru.yandex.practicum.bank.contracts.kafka.notifications;

public record ProfileNotificationKafkaEvent(
    String operationId,
    String login
) { }
