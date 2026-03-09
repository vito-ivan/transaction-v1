package com.idm.transaction.infrastructure.in.web;

import com.idm.transaction.application.CreateDepositService;
import com.idm.transaction.application.CreateTransferService;
import com.idm.transaction.application.CreateWithdrawalService;
import com.idm.transaction.application.GetTransactionHistoryService;
import com.idm.transaction.infrastructure.in.web.api.TransactionsApiDelegate;
import com.idm.transaction.infrastructure.in.web.mapper.TransactionMapper;
import com.idm.transaction.infrastructure.in.web.model.CreateDepositRequest;
import com.idm.transaction.infrastructure.in.web.model.CreateTransferRequest;
import com.idm.transaction.infrastructure.in.web.model.CreateWithdrawalRequest;
import com.idm.transaction.infrastructure.in.web.model.TransactionResponse;
import com.idm.transaction.infrastructure.in.web.model.TransactionType;
import com.idm.transaction.infrastructure.in.web.model.TransferResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionsApiDelegateImpl implements TransactionsApiDelegate {

    private final GetTransactionHistoryService getTransactionHistoryService;
    private final CreateDepositService createDepositService;
    private final CreateWithdrawalService createWithdrawalService;
    private final CreateTransferService createTransferService;

    @Override
    public Mono<ResponseEntity<TransactionResponse>> createDeposit(Mono<CreateDepositRequest> createDepositRequest,
                                                                   ServerWebExchange exchange) {
        return createDepositRequest
                .map(TransactionMapper::toDomain)
                .flatMap(createDepositService::createDeposit)
                .map(TransactionMapper::toApi)
                .map(body -> ResponseEntity.status(HttpStatus.CREATED).body(body));
    }

    @Override
    public Mono<ResponseEntity<TransferResponse>> createTransfer(Mono<CreateTransferRequest> createTransferRequest,
                                                                 ServerWebExchange exchange) {
        return createTransferRequest
                .map(TransactionMapper::toDomain)
                .flatMap(createTransferService::createTransfer)
                .map(TransactionMapper::toApiTransfer)
                .map(body -> ResponseEntity.status(HttpStatus.CREATED).body(body));
    }

    @Override
    public Mono<ResponseEntity<TransactionResponse>> createWithdrawal(
            Mono<CreateWithdrawalRequest> createWithdrawalRequest, ServerWebExchange exchange) {
        return createWithdrawalRequest
                .map(TransactionMapper::toDomain)
                .flatMap(createWithdrawalService::createWithdrawal)
                .map(TransactionMapper::toApi)
                .map(body -> ResponseEntity.status(HttpStatus.CREATED).body(body));
    }

    @Override
    public Mono<ResponseEntity<Flux<TransactionResponse>>> getTransactionHistory(UUID accountId,
                                                                                 TransactionType transactionType,
                                                                                 ServerWebExchange exchange) {
        com.idm.transaction.domain.model.TransactionType domainType = transactionType != null
                ? com.idm.transaction.domain.model.TransactionType.valueOf(transactionType.name())
                : null;

        Flux<TransactionResponse> response = getTransactionHistoryService
                .getTransactionHistoryByAccountId(accountId, domainType)
                .map(TransactionMapper::toApi);

        return Mono.just(ResponseEntity.ok(response));

    }
}


