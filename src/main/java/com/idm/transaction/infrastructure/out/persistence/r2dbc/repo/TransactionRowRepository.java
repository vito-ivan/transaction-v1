package com.idm.transaction.infrastructure.out.persistence.r2dbc.repo;

import com.idm.transaction.infrastructure.out.persistence.r2dbc.row.TransactionEntity;
import com.idm.transaction.infrastructure.out.persistence.r2dbc.row.TransactionType;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

import java.util.UUID;

public interface TransactionRowRepository extends ReactiveCrudRepository<TransactionEntity, UUID> {

    Flux<TransactionEntity> findByAccountId(UUID accountId);

    Flux<TransactionEntity> findByAccountIdAndTransactionType(UUID accountId, TransactionType transactionType);
}
