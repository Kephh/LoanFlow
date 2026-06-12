package com.loanflow.underwriting.service;

import com.loanflow.common.event.LoanSentToUnderwritingEvent;
import com.loanflow.underwriting.dto.UnderwritingResult;
import com.loanflow.underwriting.enums.Decision;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class UnderwritingEngineTest {

    private UnderwritingEngine underwritingEngine;

    @BeforeEach
    void setUp() {
        underwritingEngine = new UnderwritingEngine();
    }

    @Test
    void testEvaluate_ApprovedIdeal() {
        LoanSentToUnderwritingEvent event = new LoanSentToUnderwritingEvent(
                1L,
                "LF-20260613-0001",
                "John Doe",
                new BigDecimal("15000.00"), // 15% DTI
                new BigDecimal("100000.00"),
                760, // 40 points
                "EMPLOYED", // 25 points
                "PERSONAL"
        );

        // Risk score should be: 40 (credit) + 35 (DTI <= 0.20) + 25 (employed) = 100
        UnderwritingResult result = underwritingEngine.evaluate(event);
        assertEquals(Decision.APPROVED, result.decision());
        assertEquals(100, result.riskScore());
        assertEquals(0, result.dtiRatio().compareTo(new BigDecimal("0.1500")));
        assertTrue(result.reason().contains("approved"));
    }

    @Test
    void testEvaluate_ApprovedBorderline() {
        LoanSentToUnderwritingEvent event = new LoanSentToUnderwritingEvent(
                2L,
                "LF-20260613-0002",
                "Jane Smith",
                new BigDecimal("35000.00"), // 35% DTI
                new BigDecimal("100000.00"),
                700, // 30 points
                "EMPLOYED", // 25 points
                "PERSONAL"
        );

        // Risk score should be: 30 (credit) + 25 (DTI <= 0.35) + 25 (employed) = 80
        // Meets all approval thresholds: riskScore >= 75, creditScore >= 700, DTI <= 0.43
        UnderwritingResult result = underwritingEngine.evaluate(event);
        assertEquals(Decision.APPROVED, result.decision());
        assertEquals(80, result.riskScore());
        assertEquals(0, result.dtiRatio().compareTo(new BigDecimal("0.3500")));
        assertTrue(result.reason().contains("approved"));
    }

    @Test
    void testEvaluate_DeniedLowCredit() {
        LoanSentToUnderwritingEvent event = new LoanSentToUnderwritingEvent(
                3L,
                "LF-20260613-0003",
                "Bob Johnson",
                new BigDecimal("10000.00"),
                new BigDecimal("100000.00"),
                550, // Below 580 denial threshold
                "EMPLOYED",
                "PERSONAL"
        );

        UnderwritingResult result = underwritingEngine.evaluate(event);
        assertEquals(Decision.DENIED, result.decision());
        assertTrue(result.reason().contains("below minimum threshold"));
    }

    @Test
    void testEvaluate_DeniedHighDTI() {
        LoanSentToUnderwritingEvent event = new LoanSentToUnderwritingEvent(
                4L,
                "LF-20260613-0004",
                "Alice Brown",
                new BigDecimal("62000.00"), // 62% DTI -> exceeds 60% denial ceiling
                new BigDecimal("100000.00"),
                750,
                "EMPLOYED",
                "PERSONAL"
        );

        UnderwritingResult result = underwritingEngine.evaluate(event);
        assertEquals(Decision.DENIED, result.decision());
        assertTrue(result.reason().contains("exceeds maximum limit"));
    }

    @Test
    void testEvaluate_ReferredLowRiskScore() {
        LoanSentToUnderwritingEvent event = new LoanSentToUnderwritingEvent(
                5L,
                "LF-20260613-0005",
                "Charlie Davis",
                new BigDecimal("10000.00"), // 10% DTI -> 35 points
                new BigDecimal("100000.00"),
                680, // 20 points
                "RETIRED", // 10 points
                "PERSONAL"
        );

        // Risk score: 20 (credit) + 35 (DTI) + 10 (retired) = 65 (Below 75 approval threshold)
        // Not denied (credit >= 580 and DTI <= 0.60)
        // Should be REFERRED
        UnderwritingResult result = underwritingEngine.evaluate(event);
        assertEquals(Decision.REFERRED, result.decision());
        assertEquals(65, result.riskScore());
        assertTrue(result.reason().contains("manual review"));
    }

    @Test
    void testEvaluate_ReferredModerateDTI() {
        LoanSentToUnderwritingEvent event = new LoanSentToUnderwritingEvent(
                6L,
                "LF-20260613-0006",
                "Diana Prince",
                new BigDecimal("48000.00"), // 48% DTI -> exceeds 43% approval threshold
                new BigDecimal("100000.00"),
                750,
                "EMPLOYED",
                "PERSONAL"
        );

        // Risk score: 40 (credit) + 5 (DTI) + 25 (employed) = 70
        // Not approved because DTI > 0.43 and riskScore < 75
        // Not denied because DTI <= 0.60
        // Should be REFERRED
        UnderwritingResult result = underwritingEngine.evaluate(event);
        assertEquals(Decision.REFERRED, result.decision());
        assertTrue(result.reason().contains("Borderline metrics"));
    }

    @Test
    void testCalculateRiskScore_DifferentScenarios() {
        // Credit scores
        assertEquals(40, underwritingEngine.calculateRiskScore(750, new BigDecimal("0.55"), "UNEMPLOYED"));
        assertEquals(30, underwritingEngine.calculateRiskScore(700, new BigDecimal("0.55"), "UNEMPLOYED"));
        assertEquals(20, underwritingEngine.calculateRiskScore(650, new BigDecimal("0.55"), "UNEMPLOYED"));
        assertEquals(10, underwritingEngine.calculateRiskScore(600, new BigDecimal("0.55"), "UNEMPLOYED"));
        assertEquals(0, underwritingEngine.calculateRiskScore(580, new BigDecimal("0.55"), "UNEMPLOYED"));

        // DTI ratios
        assertEquals(35, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.20"), "UNEMPLOYED"));
        assertEquals(25, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.35"), "UNEMPLOYED"));
        assertEquals(15, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.43"), "UNEMPLOYED"));
        assertEquals(5, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.50"), "UNEMPLOYED"));
        assertEquals(0, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.51"), "UNEMPLOYED"));

        // Employment statuses
        assertEquals(25, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.55"), "EMPLOYED"));
        assertEquals(20, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.55"), "SELF_EMPLOYED"));
        assertEquals(15, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.55"), "PART_TIME"));
        assertEquals(10, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.55"), "RETIRED"));
        assertEquals(0, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.55"), "UNEMPLOYED"));
        assertEquals(0, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.55"), null));
        assertEquals(0, underwritingEngine.calculateRiskScore(500, new BigDecimal("0.55"), "UNKNOWN"));
    }
}
