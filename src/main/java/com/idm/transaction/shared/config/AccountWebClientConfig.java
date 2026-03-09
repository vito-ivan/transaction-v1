package com.idm.transaction.shared.config;

import com.idm.transaction.infrastructure.out.account.api.AccountsApi;
import com.idm.transaction.infrastructure.out.account.invoker.ApiClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class AccountWebClientConfig {

    @Bean
    public AccountsApi accountsApi(
            @Value("${clients.account.base-url:http://localhost:8080}") String baseUrl) {

        WebClient webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();

        ApiClient apiClient = new ApiClient(webClient);
        apiClient.setBasePath(baseUrl);

        return new AccountsApi(apiClient);
    }
}

