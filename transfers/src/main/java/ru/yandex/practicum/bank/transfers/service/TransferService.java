package ru.yandex.practicum.bank.transfers.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.bank.domain.BalanceOperationType;
import ru.yandex.practicum.bank.transfers.domain.BalanceOperationResult;
import ru.yandex.practicum.bank.transfers.domain.TransferOperationResult;
import ru.yandex.practicum.bank.transfers.domain.TransferOperationStage;
import ru.yandex.practicum.bank.transfers.integration.accounts.AccountsClient;
import ru.yandex.practicum.bank.transfers.integration.kafka.NotificationsKafkaProducer;
import ru.yandex.practicum.bank.transfers.persistence.entity.TransferOperationEntity;
import ru.yandex.practicum.bank.transfers.persistence.repository.TransferOperationRepository;

import java.util.UUID;
import java.util.function.Function;

import static net.logstash.logback.argument.StructuredArguments.keyValue;

@Service
public class TransferService {
    private static final Logger log = LoggerFactory.getLogger(TransferService.class);

    private final AccountsClient accountsClient;
    private final NotificationsKafkaProducer notificationsKafkaProducer;
    private final TransferOperationRepository transferOperationRepository;
    private final CurrentAccountService currentAccountService;
    private final TransferMetrics transferMetrics;

    public TransferService(
        AccountsClient accountsClient,
        NotificationsKafkaProducer notificationsKafkaProducer,
        TransferOperationRepository transferOperationRepository,
        CurrentAccountService currentAccountService,
        TransferMetrics transferMetrics
    ) {
        this.accountsClient = accountsClient;
        this.notificationsKafkaProducer = notificationsKafkaProducer;
        this.transferOperationRepository = transferOperationRepository;
        this.currentAccountService = currentAccountService;
        this.transferMetrics = transferMetrics;
    }

    public TransferOperationResult performTransfer(int amount, String recipientLogin) {
        String senderLogin = currentAccountService.getCurrentLogin();
        String operationId = UUID.randomUUID().toString();

        TransferOperationEntity operation = new TransferOperationEntity(
            operationId,
            senderLogin,
            recipientLogin,
            amount,
            UUID.randomUUID().toString(),
            UUID.randomUUID().toString(),
            TransferOperationStage.NEW
        );
        transferOperationRepository.save(operation);

        return processOperation(operation);
    }

    public TransferOperationResult processOperation(TransferOperationEntity operation) {
        return withMdcContext(operation, this::doProcessOperation);
    }

    private TransferOperationResult doProcessOperation(TransferOperationEntity operation) {
        if (operation.getStage() == TransferOperationStage.NEW) {
            BalanceOperationResult withdrawResult = accountsClient.performBalanceOperation(
                operation.getWithdrawOperationId(),
                operation.getSenderLogin(),
                operation.getAmount(),
                BalanceOperationType.WITHDRAW
            );
            if (withdrawResult == BalanceOperationResult.ERROR) {
                return TransferOperationResult.ERROR;
            }
            try {
                if (withdrawResult == BalanceOperationResult.INSUFFICIENT_FUNDS) {
                    operation.setStage(TransferOperationStage.REJECTED_INSUFFICIENT_FUNDS);
                    transferOperationRepository.save(operation);
                    transferMetrics.incrementInsufficientFunds(
                        operation.getSenderLogin(),
                        operation.getRecipientLogin()
                    );
                    return TransferOperationResult.INSUFFICIENT_FUNDS;
                } else {
                    operation.setStage(TransferOperationStage.WITHDRAW_SUCCEEDED);
                    transferOperationRepository.save(operation);
                }
            } catch (Exception ex) {
                log.error("Failed to persist withdraw stage, operationId={}", operation.getOperationId(), ex);
                return TransferOperationResult.ERROR;
            }
        }

        if (operation.getStage() == TransferOperationStage.WITHDRAW_SUCCEEDED) {
            BalanceOperationResult depositResult = accountsClient.performBalanceOperation(
                operation.getDepositOperationId(),
                operation.getRecipientLogin(),
                operation.getAmount(),
                BalanceOperationType.DEPOSIT
            );
            if (depositResult != BalanceOperationResult.SUCCESS) {
                return TransferOperationResult.ERROR;
            }

            try {
                operation.setStage(TransferOperationStage.NOTIFICATION_PENDING);
                transferOperationRepository.save(operation);
                log.info(
                    "Transfer succeeded",
                    keyValue("amount", operation.getAmount())
                );
                return TransferOperationResult.SUCCESS;
            } catch (Exception ex) {
                log.error("Failed to persist transfer stage, operationId={}", operation.getOperationId(), ex);
                return TransferOperationResult.ERROR;
            }
        }

        throw new IllegalStateException(
            "Cannot process transfer operation: unexpected stage '%s' for operationId=%s"
                .formatted(operation.getStage(), operation.getOperationId())
        );
    }

    public boolean sendNotification(TransferOperationEntity operation) {
        return withMdcContext(operation, this::doSendNotification);
    }

    private boolean doSendNotification(TransferOperationEntity operation) {
        if (operation.getStage() != TransferOperationStage.NOTIFICATION_PENDING) {
            throw new IllegalStateException(
                "Cannot send notification for transfer operation: unexpected stage '%s' for operationId=%s"
                    .formatted(operation.getStage(), operation.getOperationId())
            );
        }

        if (notificationsKafkaProducer.sendTransferNotification(
            operation.getOperationId(),
            operation.getSenderLogin(),
            operation.getRecipientLogin(),
            operation.getAmount()
        )) {
            try {
                operation.setStage(TransferOperationStage.COMPLETED);
                transferOperationRepository.save(operation);
                return true;
            } catch (Exception ex) {
                log.error("Failed to persist transfer stage, operationId={}", operation.getOperationId(), ex);
            }
        }
        return false;
    }

    private <T> T withMdcContext(TransferOperationEntity operation, Function<TransferOperationEntity, T> action) {
        MDC.put("operationId", operation.getOperationId());
        MDC.put("login", operation.getSenderLogin());
        MDC.put("recipientLogin", operation.getRecipientLogin());
        try {
            return action.apply(operation);
        } finally {
            MDC.remove("operationId");
            MDC.remove("login");
            MDC.remove("recipientLogin");
        }
    }
}
