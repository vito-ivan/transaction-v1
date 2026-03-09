package com.idm.transaction.application;

import com.idm.transaction.domain.model.Currency;
import com.idm.transaction.domain.model.Transaction;
import com.idm.transaction.domain.model.TransactionStatus;
import com.idm.transaction.domain.model.TransactionType;
import com.idm.transaction.domain.port.out.TransactionRepository;
import com.idm.transaction.shared.error.AppException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetTransactionHistoryServiceTest {

    @Mock
    private TransactionRepository repository;

    @InjectMocks
    private GetTransactionHistoryService service;

    private static final UUID ACCOUNT_ID = UUID.randomUUID();

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private Transaction buildTransaction(UUID transactionId, TransactionType type) {
        return Transaction.builder()
                .transactionId(transactionId)
                .accountId(ACCOUNT_ID)
                .transactionType(type)
                .currency(Currency.PEN)
                .amount(new BigDecimal("200.00"))
                .description("Test transaction")
                .status(TransactionStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // -----------------------------------------------------------------------
    // Tests — sin filtro por tipo (transactionType == null)
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Returns all transactions when transactionType is null")
    void returnsAllTransactionsWhenTypeIsNull() {
        var t1 = buildTransaction(UUID.randomUUID(), TransactionType.DEPOSIT);
        var t2 = buildTransaction(UUID.randomUUID(), TransactionType.WITHDRAWAL);

        when(repository.findAllByAccountNumber(ACCOUNT_ID)).thenReturn(Flux.just(t1, t2));

        var result = service.getTransactionHistoryByAccountId(ACCOUNT_ID, null);

        StepVerifier.create(result)
                .assertNext(tx -> {
                    assert tx.getAccountId().equals(ACCOUNT_ID);
                    assert tx.getTransactionType() == TransactionType.DEPOSIT;
                    assert tx.getCurrency() == Currency.PEN;
                    assert tx.getStatus() == TransactionStatus.COMPLETED;
                })
                .assertNext(tx -> {
                    assert tx.getAccountId().equals(ACCOUNT_ID);
                    assert tx.getTransactionType() == TransactionType.WITHDRAWAL;
                })
                .expectComplete()
                .verify();

        verify(repository).findAllByAccountNumber(ACCOUNT_ID);
        verify(repository, never()).findAllByAccountNumberAndType(ACCOUNT_ID, null);
    }

    @Test
    @DisplayName("Returns single transaction when transactionType is null and only one exists")
    void returnsSingleTransactionWhenTypeIsNull() {
        var t1 = buildTransaction(UUID.randomUUID(), TransactionType.TRANSFER);

        when(repository.findAllByAccountNumber(ACCOUNT_ID)).thenReturn(Flux.just(t1));

        var result = service.getTransactionHistoryByAccountId(ACCOUNT_ID, null);

        StepVerifier.create(result)
                .assertNext(tx -> {
                    assert tx.getAccountId().equals(ACCOUNT_ID);
                    assert tx.getTransactionType() == TransactionType.TRANSFER;
                })
                .expectComplete()
                .verify();

        verify(repository).findAllByAccountNumber(ACCOUNT_ID);
    }

    @Test
    @DisplayName("Emits NOT_FOUND when no transactions exist and transactionType is null")
    void emitsNotFoundWhenNoTransactionsAndTypeIsNull() {
        when(repository.findAllByAccountNumber(ACCOUNT_ID)).thenReturn(Flux.empty());

        var result = service.getTransactionHistoryByAccountId(ACCOUNT_ID, null);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.NOT_FOUND;
                    assert ex.getMessage().equals("No transactions found for this account");
                })
                .verify();

        verify(repository).findAllByAccountNumber(ACCOUNT_ID);
        verify(repository, never()).findAllByAccountNumberAndType(ACCOUNT_ID, null);
    }

    @Test
    @DisplayName("Propagates error when findAllByAccountNumber throws an exception")
    void propagatesErrorWhenFindAllByAccountNumberFails() {
        var dbError = new RuntimeException("DB unavailable");

        when(repository.findAllByAccountNumber(ACCOUNT_ID)).thenReturn(Flux.error(dbError));

        var result = service.getTransactionHistoryByAccountId(ACCOUNT_ID, null);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof RuntimeException;
                    assert ex.getMessage().equals("DB unavailable");
                })
                .verify();

        verify(repository).findAllByAccountNumber(ACCOUNT_ID);
    }

    // -----------------------------------------------------------------------
    // Tests — con filtro por tipo (transactionType != null)
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Returns only DEPOSIT transactions when transactionType is DEPOSIT")
    void returnsDepositTransactionsWhenTypeIsDeposit() {
        var t1 = buildTransaction(UUID.randomUUID(), TransactionType.DEPOSIT);
        var t2 = buildTransaction(UUID.randomUUID(), TransactionType.DEPOSIT);

        when(repository.findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.DEPOSIT))
                .thenReturn(Flux.just(t1, t2));

        var result = service.getTransactionHistoryByAccountId(ACCOUNT_ID, TransactionType.DEPOSIT);

        StepVerifier.create(result)
                .assertNext(tx -> {
                    assert tx.getAccountId().equals(ACCOUNT_ID);
                    assert tx.getTransactionType() == TransactionType.DEPOSIT;
                })
                .assertNext(tx -> {
                    assert tx.getTransactionType() == TransactionType.DEPOSIT;
                })
                .expectComplete()
                .verify();

        verify(repository).findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.DEPOSIT);
        verify(repository, never()).findAllByAccountNumber(ACCOUNT_ID);
    }

    @Test
    @DisplayName("Returns only WITHDRAWAL transactions when transactionType is WITHDRAWAL")
    void returnsWithdrawalTransactionsWhenTypeIsWithdrawal() {
        var t1 = buildTransaction(UUID.randomUUID(), TransactionType.WITHDRAWAL);

        when(repository.findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.WITHDRAWAL))
                .thenReturn(Flux.just(t1));

        var result = service.getTransactionHistoryByAccountId(ACCOUNT_ID, TransactionType.WITHDRAWAL);

        StepVerifier.create(result)
                .assertNext(tx -> {
                    assert tx.getTransactionType() == TransactionType.WITHDRAWAL;
                    assert tx.getAccountId().equals(ACCOUNT_ID);
                })
                .expectComplete()
                .verify();

        verify(repository).findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.WITHDRAWAL);
        verify(repository, never()).findAllByAccountNumber(ACCOUNT_ID);
    }

    @Test
    @DisplayName("Returns only TRANSFER transactions when transactionType is TRANSFER")
    void returnsTransferTransactionsWhenTypeIsTransfer() {
        var t1 = buildTransaction(UUID.randomUUID(), TransactionType.TRANSFER);

        when(repository.findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.TRANSFER))
                .thenReturn(Flux.just(t1));

        var result = service.getTransactionHistoryByAccountId(ACCOUNT_ID, TransactionType.TRANSFER);

        StepVerifier.create(result)
                .assertNext(tx -> {
                    assert tx.getTransactionType() == TransactionType.TRANSFER;
                })
                .expectComplete()
                .verify();

        verify(repository).findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.TRANSFER);
        verify(repository, never()).findAllByAccountNumber(ACCOUNT_ID);
    }

    @Test
    @DisplayName("Emits NOT_FOUND when no transactions match the given type filter")
    void emitsNotFoundWhenNoTransactionsMatchTypeFilter() {
        when(repository.findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.DEPOSIT))
                .thenReturn(Flux.empty());

        var result = service.getTransactionHistoryByAccountId(ACCOUNT_ID, TransactionType.DEPOSIT);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.NOT_FOUND;
                    assert ex.getMessage().equals("No transactions found for this account");
                })
                .verify();

        verify(repository).findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.DEPOSIT);
        verify(repository, never()).findAllByAccountNumber(ACCOUNT_ID);
    }

    @Test
    @DisplayName("Propagates error when findAllByAccountNumberAndType throws an exception")
    void propagatesErrorWhenFindAllByTypeFilterFails() {
        var dbError = new RuntimeException("DB unavailable");

        when(repository.findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.WITHDRAWAL))
                .thenReturn(Flux.error(dbError));

        var result = service.getTransactionHistoryByAccountId(ACCOUNT_ID, TransactionType.WITHDRAWAL);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof RuntimeException;
                    assert ex.getMessage().equals("DB unavailable");
                })
                .verify();

        verify(repository).findAllByAccountNumberAndType(ACCOUNT_ID, TransactionType.WITHDRAWAL);
        verify(repository, never()).findAllByAccountNumber(ACCOUNT_ID);
    }
}

