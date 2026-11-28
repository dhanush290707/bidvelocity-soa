package com.bidvelocity.wallet.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class AuctionClosedEventRequest {

    @NotNull
    private Long auctionId;

    @NotNull
    private Long sellerId;

    private Long winnerId;
    private BigDecimal winningAmount;
    private boolean reserveMet;

    public AuctionClosedEventRequest() {
    }

    public AuctionClosedEventRequest(Long auctionId, Long sellerId, Long winnerId, BigDecimal winningAmount, boolean reserveMet) {
        this.auctionId = auctionId;
        this.sellerId = sellerId;
        this.winnerId = winnerId;
        this.winningAmount = winningAmount;
        this.reserveMet = reserveMet;
    }

    public Long getAuctionId() { return auctionId; }
    public void setAuctionId(Long auctionId) { this.auctionId = auctionId; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public Long getWinnerId() { return winnerId; }
    public void setWinnerId(Long winnerId) { this.winnerId = winnerId; }
    public BigDecimal getWinningAmount() { return winningAmount; }
    public void setWinningAmount(BigDecimal winningAmount) { this.winningAmount = winningAmount; }
    public boolean isReserveMet() { return reserveMet; }
    public void setReserveMet(boolean reserveMet) { this.reserveMet = reserveMet; }
}
