package com.bidvelocity.wallet.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class PaymentClearedEventRequest {

    @NotNull
    private Long auctionId;

    @NotNull
    private Long paymentId;

    @NotNull
    private Long winnerId;

    @NotNull
    private BigDecimal paidAmount;

    public PaymentClearedEventRequest() {
    }

    public PaymentClearedEventRequest(Long auctionId, Long paymentId, Long winnerId, BigDecimal paidAmount) {
        this.auctionId = auctionId;
        this.paymentId = paymentId;
        this.winnerId = winnerId;
        this.paidAmount = paidAmount;
    }

    public Long getAuctionId() { return auctionId; }
    public void setAuctionId(Long auctionId) { this.auctionId = auctionId; }
    public Long getPaymentId() { return paymentId; }
    public void setPaymentId(Long paymentId) { this.paymentId = paymentId; }
    public Long getWinnerId() { return winnerId; }
    public void setWinnerId(Long winnerId) { this.winnerId = winnerId; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; }
}
