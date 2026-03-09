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
class CreateWithdrawalServiceTest {

    @Mock
    private TransactionRepository repository;

    @Mock
    private AccountApiClient accountApiClient;

    @InjectMocks
    private CreateWithdrawalService service;

    private static final UUID ACCOUNT_ID = UUID.randomUUID();
    private static final UUID TRANSACTION_ID = UUID.randomUUID();

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private Account buildAccount() {
        return Account.builder()
                .accountId(ACCOUNT_ID)
                .customerId("CUST-10001")
                .accountNumber("4756123400")
                .accountType(AccountType.SAVINGS)
                .currency(Currency.PEN)
                .balance(new BigDecimal("1000.00"))
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private Transaction buildTransaction() {
        return Transaction.builder()
                .accountId(ACCOUNT_ID)
                .currency(Currency.PEN)
                .amount(new BigDecimal("500.00"))
                .description("Cash withdrawal")
                .build();
    }

    private Transaction buildSavedTransaction(Transaction transaction) {
        return Transaction.builder()
                .transactionId(TRANSACTION_ID)
                .accountId(transaction.getAccountId())
                .currency(transaction.getCurrency())
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .transactionType(TransactionType.WITHDRAWAL)
                .status(TransactionStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // -----------------------------------------------------------------------
    // Tests
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("Creates withdrawal successfully and subtracts amount from account balance")
    void createsWithdrawalSuccessfully() {
        var account = buildAccount();
        var transaction = buildTransaction();
        var savedTransaction = buildSavedTransaction(transaction);

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.just(account));
        when(accountApiClient.updateAccountBalance(any(Account.class))).thenReturn(Mono.just(account));
        when(repository.save(any(Transaction.class))).thenReturn(Mono.just(savedTransaction));

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .assertNext(saved -> {
                    assert saved.getTransactionId().equals(TRANSACTION_ID);
                    assert saved.getAccountId().equals(ACCOUNT_ID);
                    assert saved.getTransactionType() == TransactionType.WITHDRAWAL;
                    assert saved.getStatus() == TransactionStatus.COMPLETED;
                    assert saved.getCurrency() == Currency.PEN;
                    assert saved.getAmount().compareTo(new BigDecimal("500.00")) == 0;
                })
                .expectComplete()
                .verify();

        verify(accountApiClient).getAccountById(ACCOUNT_ID);
        verify(accountApiClient).updateAccountBalance(any(Account.class));
        verify(repository).save(any(Transaction.class));
    }

    @Test
    @DisplayName("Balance is correctly decreased before updating account")
    void balanceIsCorrectlyDecreasedBeforeUpdatingAccount() {
        var account = buildAccount(); // balance = 1000.00
        var transaction = buildTransaction(); // amount = 500.00
        var savedTransaction = buildSavedTransaction(transaction);

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.just(account));
        when(accountApiClient.updateAccountBalance(any(Account.class)))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(repository.save(any(Transaction.class))).thenReturn(Mono.just(savedTransaction));

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .assertNext(saved -> {
                    assert saved.getTransactionType() == TransactionType.WITHDRAWAL;
                    assert saved.getStatus() == TransactionStatus.COMPLETED;
                })
                .expectComplete()
                .verify();

        verify(accountApiClient).updateAccountBalance(
                argThat(acc -> acc.getBalance().compareTo(new BigDecimal("500.00")) == 0)
        );
    }

    @Test
    @DisplayName("Emits NOT_FOUND when account does not exist")
    void emitsNotFoundWhenAccountDoesNotExist() {
        var transaction = buildTransaction();

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.empty());

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.NOT_FOUND;
                    assert ex.getMessage().equals("Account not found");
                })
                .verify();

        verify(accountApiClient).getAccountById(ACCOUNT_ID);
        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Emits CONFLICT when account is not active")
    void emitsConflictWhenAccountIsNotActive() {
        var account = buildAccount();
        account.setActive(false);
        var transaction = buildTransaction();

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.just(account));

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.CONFLICT;
                    assert ex.getMessage().equals("Account is not active");
                })
                .verify();

        verify(accountApiClient).getAccountById(ACCOUNT_ID);
        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Emits CONFLICT when currency of account and transaction do not match")
    void emitsConflictWhenCurrencyMismatch() {
        var account = buildAccount(); // currency = PEN
        var transaction = buildTransaction();
        transaction.setCurrency(Currency.USD); // mismatch

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.just(account));

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.CONFLICT;
                    assert ex.getMessage().equals("Currency mismatch between account and transaction");
                })
                .verify();

        verify(accountApiClient).getAccountById(ACCOUNT_ID);
        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Emits CONFLICT when balance is less than withdrawal amount")
    void emitsConflictWhenInsufficientBalance() {
        var account = buildAccount(); // balance = 1000.00
        var transaction = buildTransaction();
        transaction.setAmount(new BigDecimal("1500.00")); // amount > balance

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.just(account));

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof AppException;
                    assert ((AppException) ex).getCode() == AppException.Code.CONFLICT;
                    assert ex.getMessage().equals("Insufficient balance to perform the withdrawal");
                })
                .verify();

        verify(accountApiClient).getAccountById(ACCOUNT_ID);
        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Allows withdrawal when balance is exactly equal to withdrawal amount")
    void allowsWithdrawalWhenBalanceEqualsAmount() {
        var account = buildAccount(); // balance = 1000.00
        var transaction = buildTransaction();
        transaction.setAmount(new BigDecimal("1000.00")); // amount == balance
        var savedTransaction = buildSavedTransaction(transaction);

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.just(account));
        when(accountApiClient.updateAccountBalance(any(Account.class))).thenReturn(Mono.just(account));
        when(repository.save(any(Transaction.class))).thenReturn(Mono.just(savedTransaction));

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .assertNext(saved -> {
                    assert saved.getTransactionType() == TransactionType.WITHDRAWAL;
                    assert saved.getStatus() == TransactionStatus.COMPLETED;
                })
                .expectComplete()
                .verify();

        verify(accountApiClient).updateAccountBalance(
                argThat(acc -> acc.getBalance().compareTo(BigDecimal.ZERO) == 0)
        );
    }

    @Test
    @DisplayName("Propagates error when getAccountById throws an exception")
    void propagatesErrorWhenGetAccountByIdFails() {
        var transaction = buildTransaction();
        var apiError = new RuntimeException("Account API unavailable");

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.error(apiError));

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof RuntimeException;
                    assert ex.getMessage().equals("Account API unavailable");
                })
                .verify();

        verify(accountApiClient).getAccountById(ACCOUNT_ID);
        verify(accountApiClient, never()).updateAccountBalance(any());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Propagates error when updateAccountBalance throws an exception")
    void propagatesErrorWhenUpdateBalanceFails() {
        var account = buildAccount();
        var transaction = buildTransaction();
        var updateError = new RuntimeException("Balance update failed");

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.just(account));
        when(accountApiClient.updateAccountBalance(any(Account.class))).thenReturn(Mono.error(updateError));

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof RuntimeException;
                    assert ex.getMessage().equals("Balance update failed");
                })
                .verify();

        verify(accountApiClient).getAccountById(ACCOUNT_ID);
        verify(accountApiClient).updateAccountBalance(any(Account.class));
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Propagates error when repository save throws an exception")
    void propagatesErrorWhenRepositorySaveFails() {
        var account = buildAccount();
        var transaction = buildTransaction();
        var saveError = new RuntimeException("DB save failed");

        when(accountApiClient.getAccountById(ACCOUNT_ID)).thenReturn(Mono.just(account));
        when(accountApiClient.updateAccountBalance(any(Account.class))).thenReturn(Mono.just(account));
        when(repository.save(any(Transaction.class))).thenReturn(Mono.error(saveError));

        var result = service.createWithdrawal(transaction);

        StepVerifier.create(result)
                .expectErrorSatisfies(ex -> {
                    assert ex instanceof RuntimeException;
                    assert ex.getMessage().equals("DB save failed");
                })
                .verify();

        verify(accountApiClient).getAccountById(ACCOUNT_ID);
        verify(accountApiClient).updateAccountBalance(any(Account.class));
        verify(repository).save(any(Transaction.class));
    }
}

