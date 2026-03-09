package com.idm.transaction.domain.port.out;

import com.idm.transaction.domain.model.Account;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface AccountApiClient {

    Mono<Account> getAccountById(UUID accountId);

    Mono<Account> updateAccountBalance(Account account);


}
