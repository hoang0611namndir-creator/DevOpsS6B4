package com.bank.account;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {

    private static final String BANK_PREFIX = "1903";   // first 4 digits of every account number
    private final SecureRandom random = new SecureRandom();
    private final AccountRepository repository;

    public AccountService(AccountRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Account create(CreateAccountRequest req) {
        Account account = new Account();
        account.setAccountNumber(newAccountNumber());
        account.setOwnerName(req.ownerName().trim());
        account.setCitizenId(req.citizenId());
        account.setAccountType(req.accountType());
        account.setBalance(req.initialDeposit());
        return repository.save(account);
    }

    @Transactional(readOnly = true)
    public List<Account> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Account findById(Long id) {
        return repository.findById(id).orElseThrow(() -> notFound("id=" + id));
    }

    @Transactional(readOnly = true)
    public Account findByNumber(String accountNumber) {
        return repository.findByAccountNumber(accountNumber).orElseThrow(() -> notFound("number=" + accountNumber));
    }

    /** Subtract money from an ACTIVE account; 409 if the balance is not enough. */
    @Transactional
    public Account debit(String accountNumber, BigDecimal amount) {
        Account account = activeAccount(accountNumber);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Insufficient balance: " + account.getBalance() + " < " + amount);
        }
        account.setBalance(account.getBalance().subtract(amount));
        return account;
    }

    /** Add money to an ACTIVE account. */
    @Transactional
    public Account credit(String accountNumber, BigDecimal amount) {
        Account account = activeAccount(accountNumber);
        account.setBalance(account.getBalance().add(amount));
        return account;
    }

    private Account activeAccount(String accountNumber) {
        Account account = repository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> notFound("number=" + accountNumber));
        if (account.getStatus() != Account.Status.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account is " + account.getStatus());
        }
        return account;
    }

    /** 12-digit number: 4-digit bank prefix + 8 random digits, retried until unique. */
    private String newAccountNumber() {
        String number;
        do {
            number = BANK_PREFIX + String.format("%08d", random.nextInt(100_000_000));
        } while (repository.existsByAccountNumber(number));
        return number;
    }

    private static ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found: " + what);
    }
}
