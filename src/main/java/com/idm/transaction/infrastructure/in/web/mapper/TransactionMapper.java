package com.idm.transaction.infrastructure.in.web.mapper;

import com.idm.transaction.domain.model.Transaction;
import com.idm.transaction.infrastructure.in.web.model.CreateDepositRequest;
import com.idm.transaction.infrastructure.in.web.model.CreateTransferRequest;
import com.idm.transaction.infrastructure.in.web.model.CreateWithdrawalRequest;
import com.idm.transaction.infrastructure.in.web.model.Currency;
import com.idm.transaction.infrastructure.in.web.model.TransactionResponse;
import com.idm.transaction.infrastructure.in.web.model.TransactionStatus;
import com.idm.transaction.infrastructure.in.web.model.TransactionType;
import com.idm.transaction.infrastructure.in.web.model.TransferResponse;
import lombok.experimental.UtilityClass;

@UtilityClass
public class TransactionMapper {

    public static TransactionResponse toApi(Transaction transaction) {
        return new TransactionResponse()
                .transactionId(transaction.getTransactionId())
                .accountId(transaction.getAccountId())
                .transactionType(TransactionType.valueOf(transaction.getTransactionType().name()))
                .currency(Currency.valueOf(transaction.getCurrency().name()))
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .status(TransactionStatus.valueOf(transaction.getStatus().name()))
                .createdAt(transaction.getCreatedAt());
    }

    public static Transaction toDomain(CreateDepositRequest req) {

        return Transaction.builder()
                .accountId(req.getAccountId())
                .currency(com.idm.transaction.domain.model.Currency.valueOf(req.getCurrency().name()))
                .amount(req.getAmount())
                .description(req.getDescription())
                .build();
    }

    public static Transaction toDomain(CreateWithdrawalRequest req) {

        return Transaction.builder()
                .accountId(req.getAccountId())
                .currency(com.idm.transaction.domain.model.Currency.valueOf(req.getCurrency().name()))
                .amount(req.getAmount())
                .description(req.getDescription())
                .build();
    }

    public static Transaction toDomain(CreateTransferRequest req) {
        return Transaction.builder()
                .currency(com.idm.transaction.domain.model.Currency.valueOf(req.getCurrency().name()))
                .amount(req.getAmount())
                .description(req.getDescription())
                .build();
    }

    public static TransferResponse toApiTransfer(Transaction transaction) {

        return new TransferResponse()
                .transactionId(transaction.getTransactionId())
                .transactionType(TransactionType.valueOf(transaction.getTransactionType().name()))
                .currency(Currency.valueOf(transaction.getCurrency().name()))
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .status(TransactionStatus.valueOf(transaction.getStatus().name()))
                .createdAt(transaction.getCreatedAt());
    }
}
