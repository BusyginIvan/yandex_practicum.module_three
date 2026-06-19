package ru.yandex.practicum.bank.contracts.rest.cash;

public record CashOperationErrorResponse(
    CashOperationErrorCode code,
    String message
) {
    public CashOperationErrorResponse(CashOperationErrorCode code) {
        this(code, null);
    }
}
