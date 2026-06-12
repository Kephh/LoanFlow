package com.loanflow.underwriting.service;

import com.loanflow.common.event.LoanSentToUnderwritingEvent;
import com.loanflow.underwriting.dto.UnderwritingResult;
import com.loanflow.underwriting.enums.Decision;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Rule-based loan underwriting engine.
 *
 * Evaluates loan applications based on three factors:
 * 1. Credit score (0-40 points)
 * 2. Debt-to-income ratio (0-35 points)
 * 3. Employment status (0-25 points)
 *
 * Total risk score: 0-100. Higher is better.
 *
 * Decision thresholds:
 * - APPROVED: risk score >= 75 AND credit score >= 700 AND DTI <= 0.43
 * - DENIED:   credit score < 580 OR DTI > 0.60
 * - REFERRED: everything else (borderline — needs manual review)
 */
@Service
public class UnderwritingEngine {

    private static final Logger log = LoggerFactory.getLogger(UnderwritingEngine.class);

    private static final BigDecimal DTI_APPROVAL_CEILING = new BigDecimal("0.43");
    private static final BigDecimal DTI_DENIAL_CEILING = new BigDecimal("0.60");
    private static final int CREDIT_SCORE_APPROVAL_FLOOR = 700;
    private static final int CREDIT_SCORE_DENIAL_FLOOR = 580;
    private static final int RISK_SCORE_APPROVAL_FLOOR = 75;

    public UnderwritingResult evaluate(LoanSentToUnderwritingEvent event) {
        log.info("Evaluating loan application: trackingNumber={}, creditScore={}, requestedAmount={}, annualIncome={}",
                event.trackingNumber(), event.creditScore(), event.requestedAmount(), event.annualIncome());

        BigDecimal dtiRatio = event.requestedAmount()
                .divide(event.annualIncome(), 4, RoundingMode.HALF_UP);

        int riskScore = calculateRiskScore(event.creditScore(), dtiRatio, event.employmentStatus());

        log.info("Risk assessment for {}: dtiRatio={}, riskScore={}", event.trackingNumber(), dtiRatio, riskScore);

        // Apply decision rules
        if (riskScore >= RISK_SCORE_APPROVAL_FLOOR
                && event.creditScore() >= CREDIT_SCORE_APPROVAL_FLOOR
                && dtiRatio.compareTo(DTI_APPROVAL_CEILING) <= 0) {

            return new UnderwritingResult(Decision.APPROVED, riskScore, dtiRatio,
                    buildApprovalReason(event.creditScore(), dtiRatio, riskScore));
        }

        if (event.creditScore() < CREDIT_SCORE_DENIAL_FLOOR
                || dtiRatio.compareTo(DTI_DENIAL_CEILING) > 0) {

            return new UnderwritingResult(Decision.DENIED, riskScore, dtiRatio,
                    buildDenialReason(event.creditScore(), dtiRatio));
        }

        return new UnderwritingResult(Decision.REFERRED, riskScore, dtiRatio,
                buildReferralReason(event.creditScore(), dtiRatio, riskScore));
    }

    /**
     * Calculates a composite risk score (0-100) from three weighted components.
     */
    int calculateRiskScore(int creditScore, BigDecimal dtiRatio, String employmentStatus) {
        int score = 0;

        // Credit score component: 0-40 points
        if (creditScore >= 750) {
            score += 40;
        } else if (creditScore >= 700) {
            score += 30;
        } else if (creditScore >= 650) {
            score += 20;
        } else if (creditScore >= 600) {
            score += 10;
        }
        // Below 600: 0 points

        // DTI ratio component: 0-35 points (lower DTI = more points)
        if (dtiRatio.compareTo(new BigDecimal("0.20")) <= 0) {
            score += 35;
        } else if (dtiRatio.compareTo(new BigDecimal("0.35")) <= 0) {
            score += 25;
        } else if (dtiRatio.compareTo(new BigDecimal("0.43")) <= 0) {
            score += 15;
        } else if (dtiRatio.compareTo(new BigDecimal("0.50")) <= 0) {
            score += 5;
        }
        // Above 0.50: 0 points

        // Employment component: 0-25 points
        switch (employmentStatus != null ? employmentStatus : "") {
            case "EMPLOYED" -> score += 25;
            case "SELF_EMPLOYED" -> score += 20;
            case "PART_TIME" -> score += 15;
            case "RETIRED" -> score += 10;
            default -> { /* UNEMPLOYED or unknown: 0 points */ }
        }

        return score;
    }

    private String buildApprovalReason(int creditScore, BigDecimal dtiRatio, int riskScore) {
        return String.format(
                "Application approved. Credit score %d meets minimum threshold of %d. " +
                "DTI ratio %.2f is within acceptable limit of %.2f. Risk score %d/%d.",
                creditScore, CREDIT_SCORE_APPROVAL_FLOOR,
                dtiRatio, DTI_APPROVAL_CEILING,
                riskScore, 100);
    }

    private String buildDenialReason(int creditScore, BigDecimal dtiRatio) {
        List<String> reasons = new ArrayList<>();

        if (creditScore < CREDIT_SCORE_DENIAL_FLOOR) {
            reasons.add(String.format("Credit score %d is below minimum threshold of %d",
                    creditScore, CREDIT_SCORE_DENIAL_FLOOR));
        }

        if (dtiRatio.compareTo(DTI_DENIAL_CEILING) > 0) {
            reasons.add(String.format("DTI ratio %.2f exceeds maximum limit of %.2f",
                    dtiRatio, DTI_DENIAL_CEILING));
        }

        return "Application denied. " + String.join(". ", reasons) + ".";
    }

    private String buildReferralReason(int creditScore, BigDecimal dtiRatio, int riskScore) {
        List<String> concerns = new ArrayList<>();

        if (creditScore < CREDIT_SCORE_APPROVAL_FLOOR) {
            concerns.add(String.format("credit score %d below preferred %d", creditScore, CREDIT_SCORE_APPROVAL_FLOOR));
        }
        if (dtiRatio.compareTo(DTI_APPROVAL_CEILING) > 0) {
            concerns.add(String.format("DTI ratio %.2f above preferred %.2f", dtiRatio, DTI_APPROVAL_CEILING));
        }
        if (riskScore < RISK_SCORE_APPROVAL_FLOOR) {
            concerns.add(String.format("risk score %d below threshold %d", riskScore, RISK_SCORE_APPROVAL_FLOOR));
        }

        return "Referred for manual review. Borderline metrics: " + String.join("; ", concerns) + ".";
    }
}
