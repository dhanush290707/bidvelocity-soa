package com.bidvelocity.wallet.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class EscrowLockRequest {

    @NotNull(message = "Auction ID is required")
    private Long auctionId;

    @NotNull(message = "Escrow deposit amount is required")
    @DecimalMin(value = "1.00", message = "Minimum escrow deposit is 1.00")
    private BigDecimal amount;

    private String idempotencyKey;

    public EscrowLockRequest() {
    }

    public EscrowLockRequest(Long auctionId, BigDecimal amount, String idempotencyKey) {
        this.auctionId = auctionId;
        this.amount = amount;
        this.idempotencyKey = idempotencyKey;
    }

    public Long getAuctionId() { return auctionId; }
    public void setAuctionId(Long auctionId) { this.auctionId = auctionId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
