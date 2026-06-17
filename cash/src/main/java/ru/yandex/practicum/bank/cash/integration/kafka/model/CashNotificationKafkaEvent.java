package ru.yandex.practicum.bank.cash.integration.kafka.model;

import ru.yandex.practicum.bank.cash.domain.BalanceOperationType;

public record CashNotificationKafkaEvent(
    String operationId,
    String login,
    BalanceOperationType type,
    int amount
) { }
