package ru.yandex.practicum.bank.contracts.rest.cash;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import ru.yandex.practicum.bank.domain.BalanceOperationType;

public record CashOperationRequest(
    @NotNull(message = "Cash operation type must not be null")
    BalanceOperationType type,

    @Positive(message = "Amount must be greater than zero")
    int amount
) { }
