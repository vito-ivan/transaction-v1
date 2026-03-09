package com.idm.transaction.application;

import com.idm.transaction.domain.model.Transaction;
import com.idm.transaction.domain.model.TransactionType;
import com.idm.transaction.domain.port.in.GetTransactionHistoryUseCase;
import com.idm.transaction.domain.port.out.TransactionRepository;
import com.idm.transaction.shared.error.AppException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GetTransactionHistoryService implements GetTransactionHistoryUseCase {

    private final TransactionRepository repository;

    @Override
    public Flux<Transaction> getTransactionHistoryByAccountId(UUID accountId, TransactionType transactionType) {
        Flux<Transaction> transactions = (transactionType != null)
                ? repository.findAllByAccountNumberAndType(accountId, transactionType)
                : repository.findAllByAccountNumber(accountId);

        return transactions
                .switchIfEmpty(Mono.error(AppException.of(AppException.Code.NOT_FOUND,
                        "No transactions found for this account")));
    }
}
