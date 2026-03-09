package com.idm.transaction.infrastructure.out.account;

import com.idm.transaction.domain.model.Account;
import com.idm.transaction.domain.port.out.AccountApiClient;
import com.idm.transaction.infrastructure.out.account.api.AccountsApi;
import com.idm.transaction.infrastructure.out.account.model.AccountResponse;
import com.idm.transaction.infrastructure.out.account.model.UpdateBalanceRequest;
import com.idm.transaction.shared.error.AppException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Slf4j
@Repository
@RequiredArgsConstructor
public class AccountClient implements AccountApiClient {

    private final AccountsApi accountsApi;

    @Override
    public Mono<Account> getAccountById(UUID accountId) {
        return accountsApi
                .getAccountById(accountId)
                .doOnError(th -> log.error("Error retrieving account by id. accountId={}", accountId, th))
                .onErrorMap(th -> AppException.of(AppException.Code.ACCOUNT_API_ERROR,
                        "Error retrieving account by id", th))
                .map(this::toDomain);
    }

    private Account toDomain(AccountResponse accountResponse) {

        return Account.builder()
                .accountId(accountResponse.getAccountId())
                .customerId(accountResponse.getCustomerId())
                .accountNumber(accountResponse.getAccountNumber())
                .accountType(com.idm.transaction.domain.model.AccountType.valueOf(accountResponse.getAccountType()))
                .currency(com.idm.transaction.domain.model.Currency.valueOf(accountResponse.getCurrency()))
                .balance(accountResponse.getBalance())
                .active(accountResponse.getActive())
                .createdAt(accountResponse.getCreatedAt())
                .build();
    }

    @Override
    public Mono<Account> updateAccountBalance(Account account) {

        var updateBalanceRequest = new UpdateBalanceRequest()
                .balance(account.getBalance());

        return accountsApi
                .updateAccountBalance(account.getAccountId(), updateBalanceRequest)
                .doOnError(th -> log.error("Error updating account balance. accountId={}, balance={}",
                        account.getAccountId(), account.getBalance(), th))
                .onErrorMap(th -> AppException.of(AppException.Code.ACCOUNT_API_ERROR,
                        "Error updating account balance", th))
                .then(Mono.just(account));
    }

}
