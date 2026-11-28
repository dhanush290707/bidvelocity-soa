package com.bidvelocity.bidding.service;

import com.bidvelocity.bidding.entity.BidRiskLevel;
import java.util.List;

/**
 * Explainable first-line shill-bidding detection. It flags unusual repeated
 * escalation by the same user in one lot without rejecting a legitimate bid.
 */
public final class BidRiskEvaluator {

    private BidRiskEvaluator() {
    }

    public static BidRiskAssessment evaluate(int recentBidCount) {
        if (recentBidCount >= 3) {
            return new BidRiskAssessment(75, BidRiskLevel.HIGH,
                    "Four or more bids by the same bidder within two minutes");
        }
        if (recentBidCount == 2) {
            return new BidRiskAssessment(45, BidRiskLevel.MEDIUM,
                    "Three bids by the same bidder within two minutes");
        }
        if (recentBidCount == 1) {
            return new BidRiskAssessment(20, BidRiskLevel.LOW,
                    "Repeated bid by the same bidder within two minutes");
        }
        return new BidRiskAssessment(0, BidRiskLevel.LOW, "No rapid-repeat pattern detected");
    }
}
