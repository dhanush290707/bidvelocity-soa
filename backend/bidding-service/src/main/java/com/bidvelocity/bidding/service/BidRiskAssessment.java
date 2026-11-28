package com.bidvelocity.bidding.service;

import com.bidvelocity.bidding.entity.BidRiskLevel;

public record BidRiskAssessment(int score, BidRiskLevel level, String reasons) {
}
