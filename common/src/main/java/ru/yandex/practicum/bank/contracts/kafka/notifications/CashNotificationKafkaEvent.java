package ru.yandex.practicum.bank.contracts.kafka.notifications;

import ru.yandex.practicum.bank.domain.BalanceOperationType;

public record CashNotificationKafkaEvent(
    String operationId,
    String login,
    BalanceOperationType type,
    int amount
) { }
