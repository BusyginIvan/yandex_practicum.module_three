package ru.yandex.practicum.bank.contracts.rest.transfers;

public record TransferOperationErrorResponse(
    TransferOperationErrorCode code,
    String message
) {
    public TransferOperationErrorResponse(TransferOperationErrorCode code) {
        this(code, null);
    }
}
