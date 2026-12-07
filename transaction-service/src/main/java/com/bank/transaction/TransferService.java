package com.bank.transaction;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TransferService {

    private static final Logger log = LoggerFactory.getLogger(TransferService.class);

    private final AccountServiceClient accounts;
    private final TransactionRepository repository;

    public TransferService(AccountServiceClient accounts, TransactionRepository repository) {
        this.accounts = accounts;
        this.repository = repository;
    }

    /**
     * Transfer flow:
     *  1. ask account-service whether the SOURCE account exists (required check)
     *  2. ask account-service whether the DESTINATION account exists
     *  3. check source is ACTIVE and has enough balance
     *  4. debit source, credit destination (refund source if credit fails)
     * Every attempt is stored in table "transactions" as SUCCESS or FAILED.
     */
    public Transaction transfer(TransferRequest req) {
        String requestId = UUID.randomUUID().toString();
        Transaction tx = new Transaction(requestId, req);
        log.info("[{}] Transfer request: {} -> {} amount={}", requestId,
                req.sourceAccountNumber(), req.destinationAccountNumber(), req.amount());
        try {
            if (req.sourceAccountNumber().equals(req.destinationAccountNumber())) {
                throw reject(HttpStatus.BAD_REQUEST, "Source and destination must be different");
            }

            // 1. Source account must exist (HTTP call to account-service)
            AccountDto source = accounts.findAccount(req.sourceAccountNumber(), requestId)
                    .orElseThrow(() -> reject(HttpStatus.NOT_FOUND, "Source account " + req.sourceAccountNumber() + " not found"));

            // 2. Destination account must exist
            accounts.findAccount(req.destinationAccountNumber(), requestId)
                    .orElseThrow(() -> reject(HttpStatus.NOT_FOUND, "Destination account " + req.destinationAccountNumber() + " not found"));

            // 3. Business checks
            if (!"ACTIVE".equals(source.status())) {
                throw reject(HttpStatus.CONFLICT, "Source account is " + source.status());
            }
            if (source.balance().compareTo(req.amount()) < 0) {
                throw reject(HttpStatus.CONFLICT, "Insufficient balance: " + source.balance() + " < " + req.amount());
            }

            // 4. Move the money
            accounts.adjust(req.sourceAccountNumber(), "debit", req.amount(), requestId);
            try {
                accounts.adjust(req.destinationAccountNumber(), "credit", req.amount(), requestId);
            } catch (RuntimeException creditFailed) {
                log.warn("[{}] credit failed -> refunding source account", requestId);
                accounts.adjust(req.sourceAccountNumber(), "credit", req.amount(), requestId);
                throw reject(HttpStatus.BAD_GATEWAY, "Credit to destination failed, source refunded");
            }

            tx.succeed();
            log.info("[{}] Transfer SUCCESS", requestId);
            return repository.save(tx);
        } catch (ResponseStatusException e) {
            tx.fail(e.getReason());
            repository.save(tx);
            log.warn("[{}] Transfer FAILED: {}", requestId, e.getReason());
            throw e;
        } catch (HttpStatusCodeException e) {
            tx.fail("account-service error " + e.getStatusCode().value());
            repository.save(tx);
            log.warn("[{}] Transfer FAILED: account-service answered {}", requestId, e.getStatusCode().value());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "account-service error " + e.getStatusCode().value());
        }
    }

    public List<Transaction> findAll() {
        return repository.findAll();
    }

    public Transaction findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found: " + id));
    }

    private static ResponseStatusException reject(HttpStatus status, String reason) {
        return new ResponseStatusException(status, reason);
    }
}
