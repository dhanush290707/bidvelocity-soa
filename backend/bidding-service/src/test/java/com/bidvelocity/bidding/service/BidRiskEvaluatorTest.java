package com.bidvelocity.bidding.service;

import com.bidvelocity.bidding.entity.BidRiskLevel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BidRiskEvaluatorTest {

    @Test
    void flagsRapidFourthBidAsHighRisk() {
        BidRiskAssessment assessment = BidRiskEvaluator.evaluate(3);

        assertEquals(75, assessment.score());
        assertEquals(BidRiskLevel.HIGH, assessment.level());
    }

    @Test
    void treatsFirstBidAsLowRisk() {
        BidRiskAssessment assessment = BidRiskEvaluator.evaluate(0);

        assertEquals(0, assessment.score());
        assertEquals(BidRiskLevel.LOW, assessment.level());
    }
}
