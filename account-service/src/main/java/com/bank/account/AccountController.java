package com.bank.account;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    /** Create a new bank account -> 201 Created + Location header. */
    @PostMapping
    public ResponseEntity<Account> create(@Valid @RequestBody CreateAccountRequest request) {
        Account created = service.create(request);
        return ResponseEntity.created(URI.create("/api/accounts/" + created.getId())).body(created);
    }

    @GetMapping
    public List<Account> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Account findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/number/{accountNumber}")
    public Account findByNumber(@PathVariable String accountNumber) {
        return service.findByNumber(accountNumber);
    }

    /** Internal API used by transaction-service: subtract money. */
    @PostMapping("/number/{accountNumber}/debit")
    public Account debit(@PathVariable String accountNumber, @RequestParam BigDecimal amount) {
        return service.debit(accountNumber, amount);
    }

    /** Internal API used by transaction-service: add money. */
    @PostMapping("/number/{accountNumber}/credit")
    public Account credit(@PathVariable String accountNumber, @RequestParam BigDecimal amount) {
        return service.credit(accountNumber, amount);
    }
}
