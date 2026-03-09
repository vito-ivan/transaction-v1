package com.idm.transaction.application;

import com.idm.transaction.domain.model.Account;
import com.idm.transaction.domain.model.AccountType;
import com.idm.transaction.domain.model.Currency;
import com.idm.transaction.domain.model.Transaction;
import com.idm.transaction.domain.model.TransactionStatus;
import com.idm.transaction.domain.model.TransactionType;
import com.idm.transaction.domain.port.out.AccountApiClient;
import com.idm.transaction.domain.port.out.TransactionRepository;
import com.idm.transaction.shared.error.AppException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateTransferServiceTest {

    @Mock
    private TransactionRepository repository;

    @Mock
    private AccountApiClient accountApiClient;

    @InjectMocks
    private CreateTransferService service;

    private static final UUID SOURCE_ACCOUNT_ID      = UUID.randomUUID();
    private static final UUID DESTINATION_ACCOUNT_ID = UUID.randomUUID();
    private static final UUID TRANSACTION_ID         = UUID.randomUUID();

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private Account buildSourceAccount() {
        return Account.builder()
                .accountId(SOURCE_ACCOUNT_ID)
                .customerId("CUST-10001")
                .accountNumber("1111111111")
                .accountType(AccountType.SAVINGS)
                .currency(Currency.PEN)
                .balance(new BigDecimal("1000.00"))
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private Account buildDestinationAccount() {
        return Account.builder()
                .accountId(DESTINATION_ACCOUNT_ID)
                .customerId("CUST-10002")
                .accountNumber("2222222222")
                .accountType(AccountType.SAVINGS)
                .currency(Currency.PEN)
                .balance(new BigDecimal("500.00"))
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private Transaction buildTransaction() {
        return Transaction.builder()
                .sourceAccountId(SOURCE_ACCOUNT_ID)
                .destinationAccountId(DESTINATION_ACCOUNT_ID)
                .currency(Currency.PEN)
                .amount(new BigDecimal("300.00"))
                .description("Transfer test")
                .build();
    }

    private Transaction buildSavedTransaction(Transaction transaction) {
        return Transaction.builder()
                .transactionId(TRANSACTION_ID)
                .sourceAccountId(transaction.getSourceAccountId())
                .destinationAccountId(transaction.getDestinationAccountId())
                .transactionType(TransactionType.TRANSFER)
                .currency(transaction.getCurrency())
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .status(TransactionStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // -----------------------------------------------------------------------
    // Tests
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Creates transfer successfully: subtracts from source and adds to destination")
    void createsTransferSuccessfully() {
        var source      = buildSourceAccount();
        var destination = buildDestinationAccount();
        var transaction = buildTransaction();
        var saved       = buildSavedTransaction(transaction);

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(source));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(destination));
        when(accountApiClient.updateAccountBalance(any(Account.class))).thenReturn(Mono.just(source));
        when(repository.save(any(Transaction.class))).thenReturn(Mono.just(saved));

        StepVerifier.create(service.createTransfer(transaction))
                .assertNext(tx -> {
                    assert tx.getTransactionId().equals(TRANSACTION_ID);
                    assert tx.getTransactionType() == TransactionType.TRANSFER;
                    assert tx.getStatus() == TransactionStatus.COMPLETED;
                    assert tx.getCurrency() == Currency.PEN;
                    assert tx.getAmount().compareTo(new BigDecimal("300.00")) == 0;
                })
                .expectComplete()
                .verify();

        verify(accountApiClient).getAccountById(SOURCE_ACCOUNT_ID);
        verify(accountApiClient).getAccountById(DESTINATION_ACCOUNT_ID);
        verify(accountApiClient).updateAccountBalance(argThat(acc ->
                acc.getAccountId().equals(SOURCE_ACCOUNT_ID) &&
                acc.getBalance().compareTo(new BigDecimal("700.00")) == 0));
        verify(accountApiClient).updateAccountBalance(argThat(acc ->
                acc.getAccountId().equals(DESTINATION_ACCOUNT_ID) &&
                acc.getBalance().compareTo(new BigDecimal("800.00")) == 0));
        verify(repository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Emits NOT_FOUND when source account does not exist")
    void emitsNotFoundWhenSourceAccountDoesNotExist() {
        var transaction = buildTransaction();

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.empty());
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(buildDestinationAccount()));

        StepVerifier.create(service.createTransfer(transaction))
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.NOT_FOUND;
                    assert ex.getMessage().equals("Source account not found");
                })
                .verify();

        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Emits NOT_FOUND when destination account does not exist")
    void emitsNotFoundWhenDestinationAccountDoesNotExist() {
        var transaction = buildTransaction();

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(buildSourceAccount()));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.empty());

        StepVerifier.create(service.createTransfer(transaction))
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.NOT_FOUND;
                    assert ex.getMessage().equals("Destination account not found");
                })
                .verify();

        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Emits CONFLICT when source account is not active")
    void emitsConflictWhenSourceAccountIsNotActive() {
        var source = buildSourceAccount();
        source.setActive(false);
        var transaction = buildTransaction();

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(source));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(buildDestinationAccount()));

        StepVerifier.create(service.createTransfer(transaction))
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.CONFLICT;
                    assert ex.getMessage().equals("Source account is not active");
                })
                .verify();

        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Emits CONFLICT when source account currency does not match transaction currency")
    void emitsConflictWhenSourceCurrencyMismatch() {
        var source = buildSourceAccount(); // PEN
        var transaction = buildTransaction();
        transaction.setCurrency(Currency.USD); // mismatch

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(source));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(buildDestinationAccount()));

        StepVerifier.create(service.createTransfer(transaction))
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.CONFLICT;
                    assert ex.getMessage().equals("Currency mismatch between source account and transaction");
                })
                .verify();

        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Emits CONFLICT when source account has insufficient balance")
    void emitsConflictWhenSourceHasInsufficientBalance() {
        var source = buildSourceAccount(); // balance = 1000.00
        var transaction = buildTransaction();
        transaction.setAmount(new BigDecimal("1500.00")); // amount > balance

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(source));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(buildDestinationAccount()));

        StepVerifier.create(service.createTransfer(transaction))
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.CONFLICT;
                    assert ex.getMessage().equals("Insufficient balance in source account to perform the transfer");
                })
                .verify();

        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Emits CONFLICT when destination account is not active")
    void emitsConflictWhenDestinationAccountIsNotActive() {
        var destination = buildDestinationAccount();
        destination.setActive(false);
        var transaction = buildTransaction();

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(buildSourceAccount()));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(destination));

        StepVerifier.create(service.createTransfer(transaction))
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.CONFLICT;
                    assert ex.getMessage().equals("Destination account is not active");
                })
                .verify();

        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Emits CONFLICT when destination account currency does not match transaction currency")
    void emitsConflictWhenDestinationCurrencyMismatch() {
        var destination = buildDestinationAccount();
        destination.setCurrency(Currency.USD); // PEN vs USD
        var transaction = buildTransaction(); // PEN

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(buildSourceAccount()));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(destination));

        StepVerifier.create(service.createTransfer(transaction))
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.CONFLICT;
                    assert ex.getMessage().equals("Currency mismatch between destination account and transaction");
                })
                .verify();

        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Allows transfer when source balance is exactly equal to amount")
    void allowsTransferWhenSourceBalanceEqualsAmount() {
        var source = buildSourceAccount(); // balance = 1000.00
        var destination = buildDestinationAccount();
        var transaction = buildTransaction();
        transaction.setAmount(new BigDecimal("1000.00")); // amount == balance
        var saved = buildSavedTransaction(transaction);

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(source));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(destination));
        when(accountApiClient.updateAccountBalance(any(Account.class))).thenReturn(Mono.just(source));
        when(repository.save(any(Transaction.class))).thenReturn(Mono.just(saved));

        StepVerifier.create(service.createTransfer(transaction))
                .assertNext(tx -> {
                    assert tx.getTransactionType() == TransactionType.TRANSFER;
                    assert tx.getStatus() == TransactionStatus.COMPLETED;
                })
                .expectComplete()
                .verify();

        verify(accountApiClient).updateAccountBalance(argThat(acc ->
                acc.getAccountId().equals(SOURCE_ACCOUNT_ID) &&
                acc.getBalance().compareTo(BigDecimal.ZERO) == 0));
    }

    @Test
    @DisplayName("Propagates error when updateAccountBalance throws an exception")
    void propagatesErrorWhenUpdateBalanceFails() {
        var transaction = buildTransaction();
        var updateError = new RuntimeException("Balance update failed");

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(buildSourceAccount()));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(buildDestinationAccount()));
        when(accountApiClient.updateAccountBalance(any(Account.class))).thenReturn(Mono.error(updateError));

        StepVerifier.create(service.createTransfer(transaction))
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof RuntimeException;
                    assert ex.getMessage().equals("Balance update failed");
                })
                .verify();

        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Propagates error when repository save throws an exception")
    void propagatesErrorWhenRepositorySaveFails() {
        var transaction = buildTransaction();
        var saveError = new RuntimeException("DB save failed");

        when(accountApiClient.getAccountById(SOURCE_ACCOUNT_ID)).thenReturn(Mono.just(buildSourceAccount()));
        when(accountApiClient.getAccountById(DESTINATION_ACCOUNT_ID)).thenReturn(Mono.just(buildDestinationAccount()));
        when(accountApiClient.updateAccountBalance(any(Account.class))).thenReturn(Mono.just(buildSourceAccount()));
        when(repository.save(any(Transaction.class))).thenReturn(Mono.error(saveError));

        StepVerifier.create(service.createTransfer(transaction))
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof RuntimeException;
                    assert ex.getMessage().equals("DB save failed");
                })
                .verify();

        verify(repository).save(any(Transaction.class));
    }
}

