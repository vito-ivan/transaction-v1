package com.idm.transaction.infrastructure.out.persistence.r2dbc;

import com.idm.transaction.domain.model.Transaction;
import com.idm.transaction.domain.port.out.TransactionRepository;
import com.idm.transaction.infrastructure.out.persistence.r2dbc.repo.TransactionRowRepository;
import com.idm.transaction.infrastructure.out.persistence.r2dbc.row.Currency;
import com.idm.transaction.infrastructure.out.persistence.r2dbc.row.TransactionEntity;
import com.idm.transaction.infrastructure.out.persistence.r2dbc.row.TransactionStatus;
import com.idm.transaction.infrastructure.out.persistence.r2dbc.row.TransactionType;
import com.idm.transaction.shared.error.AppException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Repository
@RequiredArgsConstructor
public class R2dbcTransactionRepository implements TransactionRepository {

    private final TransactionRowRepository repository;

    @Transactional
    @Override
    public Mono<Transaction> save(Transaction transaction) {

        TransactionEntity entity = toRow(transaction);

        return repository.save(entity)
                .doOnError(th -> log.error("[DB] Error saving TransactionEntity. transactionId={}",
                        transaction.getTransactionId(), th))
                .onErrorMap(th -> AppException.of(AppException.Code.DB_ERROR,
                        "Database error while saving transaction", th))
                .map(this::toDomain);
    }

    @Override
    public Mono<Transaction> findById(UUID id) {
        return repository.findById(id)
                .doOnError(th ->
                        log.error("[DB] Error fetching TransactionEntity by id. transactionId={}", id, th))
                .onErrorMap(th -> AppException.of(AppException.Code.DB_ERROR,
                        "Database error while fetching transaction by id", th))
                .map(this::toDomain);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return repository.deleteById(id)
                .doOnError(th ->
                        log.error("[DB] Error deleting TransactionEntity by id. transactionId={}", id, th))
                .onErrorMap(th -> AppException.of(AppException.Code.DB_ERROR,
                        "Database error while deleting transaction by id", th));
    }

    @Override
    public Flux<Transaction> findAllByAccountNumber(UUID accountId) {
        return repository.findByAccountId(accountId)
                .doOnError(th ->
                        log.error("[DB] Error fetching TransactionEntities by accountId. accountId={}", accountId, th))
                .onErrorMap(th -> AppException.of(AppException.Code.DB_ERROR,
                        "Database error while fetching transactions by accountId", th))
                .map(this::toDomain);
    }

    @Override
    public Flux<Transaction> findAllByAccountNumberAndType(
            UUID accountId, com.idm.transaction.domain.model.TransactionType transactionType) {
        TransactionType entityType = TransactionType.valueOf(transactionType.name());
        return repository.findByAccountIdAndTransactionType(accountId, entityType)
                .doOnError(th ->
                        log.error("[DB] Error fetching TransactionEntities by accountId and type. accountId={}, type={}",
                                accountId, transactionType, th))
                .onErrorMap(th -> AppException.of(AppException.Code.DB_ERROR,
                        "Database error while fetching transactions by accountId and type", th))
                .map(this::toDomain);
    }

    private Transaction toDomain(TransactionEntity entity) {
        return Transaction.builder()
                .transactionId(entity.getTransactionId())
                .accountId(entity.getAccountId())
                .sourceAccountId(entity.getSourceAccountId())
                .destinationAccountId(entity.getDestinationAccountId())
                .transactionType(com.idm.transaction.domain.model.TransactionType.valueOf(entity.getTransactionType().name()))
                .currency(com.idm.transaction.domain.model.Currency.valueOf(entity.getCurrency().name()))
                .amount(entity.getAmount())
                .description(entity.getDescription())
                .status(com.idm.transaction.domain.model.TransactionStatus.valueOf(entity.getStatus().name()))
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private TransactionEntity toRow(Transaction transaction) {
        return TransactionEntity.builder()
                .transactionId(transaction.getTransactionId())
                .accountId(transaction.getAccountId())
                .sourceAccountId(transaction.getSourceAccountId())
                .destinationAccountId(transaction.getDestinationAccountId())
                .transactionType(TransactionType.valueOf(transaction.getTransactionType().name()))
                .currency(Currency.valueOf(transaction.getCurrency().name()))
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .status(TransactionStatus.valueOf(transaction.getStatus().name()))
                .createdAt(LocalDateTime.now())
                .newRecord(true)
                .build();
    }
}
