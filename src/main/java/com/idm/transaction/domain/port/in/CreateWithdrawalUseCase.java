package com.idm.transaction.domain.port.in;

import com.idm.transaction.domain.model.Transaction;
import reactor.core.publisher.Mono;

public interface CreateWithdrawalUseCase {

    Mono<Transaction> createWithdrawal(Transaction transaction);
}
