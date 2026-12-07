package com.bank.transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;

/** A money transfer, stored in table "transactions". */
@Entity
@Table(name = "transactions")
public class Transaction {

    public enum Status { SUCCESS, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, length = 36)
    private String requestId;

    @Column(name = "source_account", nullable = false, length = 20)
    private String sourceAccount;

    @Column(name = "destination_account", nullable = false, length = 20)
    private String destinationAccount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() { this.createdAt = LocalDateTime.now(); }

    protected Transaction() { }

    public Transaction(String requestId, TransferRequest req) {
        this.requestId = requestId;
        this.sourceAccount = req.sourceAccountNumber();
        this.destinationAccount = req.destinationAccountNumber();
        this.amount = req.amount();
        this.description = req.description();
    }

    public void succeed() { this.status = Status.SUCCESS; this.failureReason = null; }
    public void fail(String reason) { this.status = Status.FAILED; this.failureReason = reason; }

    public Long getId() { return id; }
    public String getRequestId() { return requestId; }
    public String getSourceAccount() { return sourceAccount; }
    public String getDestinationAccount() { return destinationAccount; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public Status getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
