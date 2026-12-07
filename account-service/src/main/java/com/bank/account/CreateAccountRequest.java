package com.bank.account;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of POST /api/accounts. */
public record CreateAccountRequest(
        @NotBlank @Size(max = 100) String ownerName,
        @NotBlank @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String citizenId,
        @NotNull Account.Type accountType,
        @NotNull @DecimalMin(value = "0", message = "must be >= 0") BigDecimal initialDeposit) {
}
