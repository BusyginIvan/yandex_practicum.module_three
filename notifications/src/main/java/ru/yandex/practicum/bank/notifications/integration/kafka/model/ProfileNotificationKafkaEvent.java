package ru.yandex.practicum.bank.notifications.integration.kafka.model;

public record ProfileNotificationKafkaEvent(
    String operationId,
    String login
) { }
