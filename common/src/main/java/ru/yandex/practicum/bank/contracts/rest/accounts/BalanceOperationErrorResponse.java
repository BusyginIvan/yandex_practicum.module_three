package ru.yandex.practicum.bank.contracts.rest.accounts;

public record BalanceOperationErrorResponse(
    BalanceOperationErrorCode code,
    String message
) {
    public BalanceOperationErrorResponse(BalanceOperationErrorCode code) {
        this(code, null);
    }
}
