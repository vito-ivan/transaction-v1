package com.idm.transaction.application;

import com.idm.transaction.domain.model.Account;
import com.idm.transaction.domain.model.Transaction;
import com.idm.transaction.domain.model.TransactionStatus;
import com.idm.transaction.domain.model.TransactionType;
import com.idm.transaction.domain.port.in.CreateWithdrawalUseCase;
import com.idm.transaction.domain.port.out.AccountApiClient;
import com.idm.transaction.domain.port.out.TransactionRepository;
import com.idm.transaction.shared.error.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class CreateWithdrawalService implements CreateWithdrawalUseCase {

    private final TransactionRepository repository;
    private final AccountApiClient accountApiClient;

    @Override
    public Mono<Transaction> createWithdrawal(Transaction transaction) {
        return accountApiClient.getAccountById(transaction.getAccountId())
                .switchIfEmpty(Mono.error(AppException.of(AppException.Code.NOT_FOUND, "Account not found")))
                .flatMap(account -> validateAccount(account, transaction))
                .flatMap(account -> {
                    account.setBalance(account.getBalance().subtract(transaction.getAmount()));
                    return accountApiClient.updateAccountBalance(account);
                })
                .flatMap(_ -> {
                    transaction.setTransactionType(TransactionType.WITHDRAWAL);
                    transaction.setStatus(TransactionStatus.COMPLETED);
                    return repository.save(transaction);
                });
    }

    private Mono<Account> validateAccount(Account account, Transaction transaction) {
        if (!Boolean.TRUE.equals(account.getActive())) {
            return Mono.error(AppException.of(AppException.Code.CONFLICT, "Account is not active"));
        }
        if (account.getCurrency() != transaction.getCurrency()) {
            return Mono.error(AppException.of(AppException.Code.CONFLICT,
                    "Currency mismatch between account and transaction"));
        }
        if (account.getBalance().compareTo(transaction.getAmount()) < 0) {
            return Mono.error(AppException.of(AppException.Code.CONFLICT,
                    "Insufficient balance to perform the withdrawal"));
        }
        return Mono.just(account);
    }
}
