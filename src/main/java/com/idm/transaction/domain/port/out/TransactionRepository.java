package com.idm.transaction.domain.port.out;

import com.idm.transaction.domain.model.Transaction;
import com.idm.transaction.domain.model.TransactionType;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface TransactionRepository {

    Mono<Transaction> save(Transaction transaction);

    Mono<Transaction> findById(UUID transactionId);

    Mono<Void> deleteById(UUID transactionId);

    Flux<Transaction> findAllByAccountNumber(UUID accountId);

    Flux<Transaction> findAllByAccountNumberAndType(UUID accountId, TransactionType transactionType);

}
