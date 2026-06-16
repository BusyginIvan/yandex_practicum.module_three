package ru.yandex.practicum.bank.accounts.integration.kafka.model;

public record ProfileNotificationKafkaEvent(
    String operationId,
    String login
) { }
