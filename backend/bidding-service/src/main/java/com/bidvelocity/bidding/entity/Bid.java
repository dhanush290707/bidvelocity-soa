package com.bidvelocity.bidding.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bids", indexes = {
        @Index(name = "idx_bids_auction_id", columnList = "auction_id"),
        @Index(name = "idx_bids_user_id", columnList = "user_id")
})
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bid_id")
    private Long bidId;

    @Column(name = "bid_request_id", nullable = false, unique = true, length = 100)
    private String bidRequestId;

    @Column(name = "auction_id", nullable = false)
    private Long auctionId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "bid_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal bidAmount;

    @Column(name = "bid_time", nullable = false)
    private LocalDateTime bidTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private BidStatus status = BidStatus.ACCEPTED;

    @Column(name = "risk_score", nullable = false)
    private int riskScore = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", nullable = false, length = 20)
    private BidRiskLevel riskLevel = BidRiskLevel.LOW;

    @Column(name = "risk_reasons", nullable = false, length = 500)
    private String riskReasons = "No rapid-repeat pattern detected";

    public Bid() {
    }

    public Bid(String bidRequestId, Long auctionId, Long userId, BigDecimal bidAmount, BidStatus status) {
        this.bidRequestId = bidRequestId;
        this.auctionId = auctionId;
        this.userId = userId;
        this.bidAmount = bidAmount;
        this.bidTime = LocalDateTime.now();
        this.status = status != null ? status : BidStatus.ACCEPTED;
    }

    public Long getBidId() {
        return bidId;
    }

    public void setBidId(Long bidId) {
        this.bidId = bidId;
    }

    public String getBidRequestId() {
        return bidRequestId;
    }

    public void setBidRequestId(String bidRequestId) {
        this.bidRequestId = bidRequestId;
    }

    public Long getAuctionId() {
        return auctionId;
    }

    public void setAuctionId(Long auctionId) {
        this.auctionId = auctionId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public BigDecimal getBidAmount() {
        return bidAmount;
    }

    public void setBidAmount(BigDecimal bidAmount) {
        this.bidAmount = bidAmount;
    }

    public LocalDateTime getBidTime() {
        return bidTime;
    }

    public void setBidTime(LocalDateTime bidTime) {
        this.bidTime = bidTime;
    }

    public BidStatus getStatus() {
        return status;
    }

    public void setStatus(BidStatus status) {
        this.status = status;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(int riskScore) {
        this.riskScore = riskScore;
    }

    public BidRiskLevel getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(BidRiskLevel riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getRiskReasons() {
        return riskReasons;
    }

    public void setRiskReasons(String riskReasons) {
        this.riskReasons = riskReasons;
    }
}
