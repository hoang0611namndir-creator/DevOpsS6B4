package com.bank.transaction;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/transactions/transfer. */
public record TransferRequest(
        @NotBlank String sourceAccountNumber,
        @NotBlank String destinationAccountNumber,
        @NotNull @DecimalMin(value = "1000", message = "must be >= 1000") BigDecimal amount,
        @Size(max = 255) String description) {
}
