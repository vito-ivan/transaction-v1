package com.idm.transaction.application;

import com.idm.transaction.domain.model.Account;
import com.idm.transaction.domain.model.Transaction;
import com.idm.transaction.domain.model.TransactionStatus;
import com.idm.transaction.domain.model.TransactionType;
import com.idm.transaction.domain.port.in.CreateTransferUseCase;
import com.idm.transaction.domain.port.out.AccountApiClient;
import com.idm.transaction.domain.port.out.TransactionRepository;
import com.idm.transaction.shared.error.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class CreateTransferService implements CreateTransferUseCase {

    private final TransactionRepository repository;
    private final AccountApiClient accountApiClient;

    @Override
    public Mono<Transaction> createTransfer(Transaction transaction) {
        return Mono.zip(
                        accountApiClient.getAccountById(transaction.getSourceAccountId())
                                .switchIfEmpty(Mono.error(AppException.of(AppException.Code.NOT_FOUND,
                                        "Source account not found"))),
                        accountApiClient.getAccountById(transaction.getDestinationAccountId())
                                .switchIfEmpty(Mono.error(AppException.of(AppException.Code.NOT_FOUND,
                                        "Destination account not found")))
                )
                .flatMap(tuple -> {
                    Account source = tuple.getT1();
                    Account destination = tuple.getT2();
                    return validateSourceAccount(source, transaction)
                            .then(validateDestinationAccount(destination, transaction))
                            .thenReturn(tuple);
                })
                .flatMap(tuple -> {
                    Account source = tuple.getT1();
                    Account destination = tuple.getT2();
                    source.setBalance(source.getBalance().subtract(transaction.getAmount()));
                    destination.setBalance(destination.getBalance().add(transaction.getAmount()));
                    return accountApiClient.updateAccountBalance(source)
                            .then(accountApiClient.updateAccountBalance(destination));
                })
                .flatMap(_ -> {
                    transaction.setTransactionType(TransactionType.TRANSFER);
                    transaction.setStatus(TransactionStatus.COMPLETED);
                    return repository.save(transaction);
                });
    }

    private Mono<Void> validateSourceAccount(Account account, Transaction transaction) {
        if (!Boolean.TRUE.equals(account.getActive())) {
            return Mono.error(AppException.of(AppException.Code.CONFLICT, "Source account is not active"));
        }
        if (account.getCurrency() != transaction.getCurrency()) {
            return Mono.error(AppException.of(AppException.Code.CONFLICT,
                    "Currency mismatch between source account and transaction"));
        }
        if (account.getBalance().compareTo(transaction.getAmount()) < 0) {
            return Mono.error(AppException.of(AppException.Code.CONFLICT,
                    "Insufficient balance in source account to perform the transfer"));
        }
        return Mono.empty();
    }

    private Mono<Void> validateDestinationAccount(Account account, Transaction transaction) {
        if (!Boolean.TRUE.equals(account.getActive())) {
            return Mono.error(AppException.of(AppException.Code.CONFLICT, "Destination account is not active"));
        }
        if (account.getCurrency() != transaction.getCurrency()) {
            return Mono.error(AppException.of(AppException.Code.CONFLICT,
                    "Currency mismatch between destination account and transaction"));
        }
        return Mono.empty();
    }
}
