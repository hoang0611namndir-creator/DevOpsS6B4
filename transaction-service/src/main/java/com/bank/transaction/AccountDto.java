package com.bank.transaction;

import java.math.BigDecimal;

/** Account as returned by account-service (only the fields we need). */
public record AccountDto(Long id, String accountNumber, String ownerName, BigDecimal balance, String status) {
}
