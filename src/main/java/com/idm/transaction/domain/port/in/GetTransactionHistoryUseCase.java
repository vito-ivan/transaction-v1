package com.idm.transaction.domain.port.in;

import com.idm.transaction.domain.model.Transaction;
import com.idm.transaction.domain.model.TransactionType;
import reactor.core.publisher.Flux;

import java.util.UUID;

public interface GetTransactionHistoryUseCase {

    Flux<Transaction> getTransactionHistoryByAccountId(UUID accountId, TransactionType transactionType);
}
