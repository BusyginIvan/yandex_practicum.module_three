package ru.yandex.practicum.bank.notifications.integration.kafka.model;

import ru.yandex.practicum.bank.notifications.domain.CashOperationType;

public record CashNotificationKafkaEvent(
    String operationId,
    String login,
    CashOperationType type,
    int amount
) { }
