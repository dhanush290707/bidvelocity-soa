package com.bidvelocity.wallet.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "settlement_records")
public class SettlementRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "settlement_id")
    private Long settlementId;

    @Column(name = "auction_id", nullable = false, unique = true)
    private Long auctionId;

    @Column(name = "winner_id", nullable = false)
    private Long winnerId;

    @Column(name = "seller_id", nullable = false)
    private Long sellerId;

    @Column(name = "gross_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal grossAmount;

    @Column(name = "escrow_applied_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal escrowAppliedAmount;

    @Column(name = "net_payable_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal netPayableAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private SettlementStatus status = SettlementStatus.AWAITING_PAYMENT;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "delivery_confirmed_at")
    private LocalDateTime deliveryConfirmedAt;

    @Column(name = "released_at")
    private LocalDateTime releasedAt;

    public SettlementRecord() {
    }

    public SettlementRecord(Long auctionId, Long winnerId, Long sellerId, BigDecimal grossAmount,
                            BigDecimal escrowAppliedAmount, BigDecimal netPayableAmount) {
        this.auctionId = auctionId;
        this.winnerId = winnerId;
        this.sellerId = sellerId;
        this.grossAmount = grossAmount;
        this.escrowAppliedAmount = escrowAppliedAmount;
        this.netPayableAmount = netPayableAmount;
        this.status = SettlementStatus.AWAITING_PAYMENT;
        this.createdAt = LocalDateTime.now();
    }

    public Long getSettlementId() { return settlementId; }
    public void setSettlementId(Long settlementId) { this.settlementId = settlementId; }
    public Long getAuctionId() { return auctionId; }
    public void setAuctionId(Long auctionId) { this.auctionId = auctionId; }
    public Long getWinnerId() { return winnerId; }
    public void setWinnerId(Long winnerId) { this.winnerId = winnerId; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public BigDecimal getGrossAmount() { return grossAmount; }
    public void setGrossAmount(BigDecimal grossAmount) { this.grossAmount = grossAmount; }
    public BigDecimal getEscrowAppliedAmount() { return escrowAppliedAmount; }
    public void setEscrowAppliedAmount(BigDecimal escrowAppliedAmount) { this.escrowAppliedAmount = escrowAppliedAmount; }
    public BigDecimal getNetPayableAmount() { return netPayableAmount; }
    public void setNetPayableAmount(BigDecimal netPayableAmount) { this.netPayableAmount = netPayableAmount; }
    public SettlementStatus getStatus() { return status; }
    public void setStatus(SettlementStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getDeliveryConfirmedAt() { return deliveryConfirmedAt; }
    public void setDeliveryConfirmedAt(LocalDateTime deliveryConfirmedAt) { this.deliveryConfirmedAt = deliveryConfirmedAt; }
    public LocalDateTime getReleasedAt() { return releasedAt; }
    public void setReleasedAt(LocalDateTime releasedAt) { this.releasedAt = releasedAt; }
}
