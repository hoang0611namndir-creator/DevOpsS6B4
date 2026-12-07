package com.bank.transaction;

import java.math.BigDecimal;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

/**
 * HTTP client for account-service.
 * Base URL = http://account-service:8080 -> "account-service" is the container/service name,
 * resolved by Docker's internal DNS on banking-network (no localhost, no static IP).
 */
@Component
public class AccountServiceClient {

    private static final Logger log = LoggerFactory.getLogger(AccountServiceClient.class);

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public AccountServiceClient(RestTemplate restTemplate, @Value("${account-service.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    /** GET /api/accounts/number/{n} -> account, or empty if account-service answers 404. */
    public Optional<AccountDto> findAccount(String accountNumber, String requestId) {
        String url = baseUrl + "/api/accounts/number/" + accountNumber;
        log.info("[{}] --> GET {}", requestId, url);
        try {
            AccountDto account = restTemplate.exchange(url, HttpMethod.GET, entity(requestId), AccountDto.class).getBody();
            log.info("[{}] <-- 200 account {} found (owner={}, balance={}, status={})",
                    requestId, accountNumber, account.ownerName(), account.balance(), account.status());
            return Optional.of(account);
        } catch (HttpClientErrorException.NotFound e) {
            log.warn("[{}] <-- 404 account {} does not exist", requestId, accountNumber);
            return Optional.empty();
        } catch (ResourceAccessException e) {
            log.error("[{}] account-service unreachable at {}: {}", requestId, baseUrl, e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "account-service is unavailable");
        }
    }

    /** POST /api/accounts/number/{n}/debit|credit?amount=... */
    public AccountDto adjust(String accountNumber, String operation, BigDecimal amount, String requestId) {
        String url = baseUrl + "/api/accounts/number/" + accountNumber + "/" + operation + "?amount=" + amount.toPlainString();
        log.info("[{}] --> POST {}", requestId, url);
        AccountDto account = restTemplate.exchange(url, HttpMethod.POST, entity(requestId), AccountDto.class).getBody();
        log.info("[{}] <-- 200 {} ok, new balance of {} = {}", requestId, operation, accountNumber, account.balance());
        return account;
    }

    /** Propagate a request id and the caller name so account-service logs can be matched. */
    private static HttpEntity<Void> entity(String requestId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Request-Id", requestId);
        headers.set("X-Caller", "transaction-service");
        return new HttpEntity<>(headers);
    }
}
