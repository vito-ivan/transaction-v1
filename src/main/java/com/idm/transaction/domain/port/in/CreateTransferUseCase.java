package com.idm.transaction.domain.port.in;

import com.idm.transaction.domain.model.Transaction;
import reactor.core.publisher.Mono;

public interface CreateTransferUseCase {

    Mono<Transaction> createTransfer(Transaction transaction);
}
