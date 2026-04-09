import java.util.List;

public final class RiskAnalyzer {
    private static final String[] CRITICAL_TERMS = {
        "unlimited liability", "indemnify", "indemnification", "waiver of liability",
        "liquidated damages", "non-refundable", "without prior notice",
        "without notice", "without prior consent", "not responsible for damages",
        "not responsible for any damages", "non-compete"
    };

    private static final String[] ELEVATED_TERMS = {
        "liability", "termination", "breach", "assignment", "exclusive",
        "changed at any time", "discretion of the company", "damages",
        "enter without permission", "access user property"
    };

    private static final String[] MODERATE_TERMS = {
        "governing law", "dispute resolution", "arbitration", "force majeure",
        "warranty", "representation", "amendment", "severability",
        "renewal", "service levels", "audit rights", "data retention"
    };

    private static final String[] MITIGATING_TERMS = {
        "with thirty days written notice", "with 30 days written notice", "reasonable notice",
        "written notice", "cure period", "either party may terminate", "may be terminated by either party",
        "material breach", "limited to the fees paid", "limited to fees paid", "service credits",
        "capped at the fees paid", "total liability is capped", "commercially reasonable efforts",
        "during business hours", "must be agreed in writing", "mutual", "both parties",
        "once per year", "sixty days notice", "60 days notice", "except for confidentiality breaches",
        "routine service interruptions", "payments are refundable", "refundable within",
        "responsible for any damages caused", "responsible for damages caused",
        "strict confidentiality and consent", "handled with strict confidentiality",
        "limited to the total amount paid", "limited to the amount paid", "due to negligence"
    };

    private RiskAnalyzer() {
    }

    public static final class ClauseAssessment {
        public final String displayRisk;
        public final int impactPercentage;

        public ClauseAssessment(String displayRisk, int impactPercentage) {
            this.displayRisk = displayRisk;
            this.impactPercentage = impactPercentage;
        }
    }

    public static final class RiskReport {
        public final String overallRisk;
        public final int riskPercentage;
        public final int confidencePercentage;
        public final int highCount;
        public final int mediumCount;
        public final int lowCount;
        public final String suggestedAction;
        public final String summary;

        public RiskReport(
            String overallRisk,
            int riskPercentage,
            int confidencePercentage,
            int highCount,
            int mediumCount,
            int lowCount,
            String suggestedAction,
            String summary
        ) {
            this.overallRisk = overallRisk;
            this.riskPercentage = riskPercentage;
            this.confidencePercentage = confidencePercentage;
            this.highCount = highCount;
            this.mediumCount = mediumCount;
            this.lowCount = lowCount;
            this.suggestedAction = suggestedAction;
            this.summary = summary;
        }
    }

    public static RiskReport analyze(AIClient.AnalysisResult result) {
        List<AIClient.ClauseResult> clauses = result == null ? List.of() : result.clauses;
        if (clauses == null || clauses.isEmpty()) {
            return new RiskReport(
                "LOW",
                0,
                result == null ? 0 : percent(result.confidence),
                0,
                0,
                0,
                "ACCEPT",
                "No risky clauses were identified because the AI service returned no clause analysis."
            );
        }

        int high = 0;
        int medium = 0;
        int low = 0;
        double weightedRisk = 0.0;
        int strongHighClauses = 0;

        for (AIClient.ClauseResult clause : clauses) {
            ClauseAssessment assessment = assessClause(clause);
            switch (assessment.displayRisk) {
                case "HIGH":
                    high++;
                    if (assessment.impactPercentage >= 78) {
                        strongHighClauses++;
                    }
                    break;
                case "MEDIUM":
                    medium++;
                    break;
                default:
                    low++;
                    break;
            }
            weightedRisk += assessment.impactPercentage;
        }

        int riskPercentage = (int) Math.round(weightedRisk / clauses.size());
        String overallRisk;
        if (riskPercentage >= 72 || strongHighClauses >= 2) {
            overallRisk = "HIGH";
        } else if (riskPercentage >= 36 || strongHighClauses == 1 || (medium >= 2 && riskPercentage >= 32) || (high >= 1 && medium >= 1)) {
            overallRisk = "MEDIUM";
        } else {
            overallRisk = "LOW";
        }

        String suggestedAction = overallRisk.equals("HIGH") ? "AVOID" : (overallRisk.equals("MEDIUM") ? "REVIEW" : "ACCEPT");
        String summary = buildSummary(overallRisk, riskPercentage, high, medium, low, result != null && result.truncated);

        return new RiskReport(
            overallRisk,
            riskPercentage,
            result == null ? 0 : percent(result.confidence),
            high,
            medium,
            low,
            suggestedAction,
            summary
        );
    }

    private static int percent(double value) {
        return (int) Math.round(clamp(value) * 100);
    }

    public static ClauseAssessment assessClause(AIClient.ClauseResult clause) {
        if (clause == null) {
            return new ClauseAssessment("LOW", 0);
        }

        double score = clamp(clause.score);
        int base = percent(score);
        String sourceRisk = clause.risk == null ? "LOW" : clause.risk.toUpperCase();
        String text = clause.text == null ? "" : clause.text.toLowerCase();
        int keywordFloor = keywordFloor(text);
        int mitigationCredit = mitigationCredit(text);

        int adjusted;
        switch (sourceRisk) {
            case "HIGH":
                adjusted = Math.max(keywordFloor, base + 8);
                break;
            case "MEDIUM":
                adjusted = Math.max(keywordFloor, base + 3);
                break;
            default:
                adjusted = Math.max(keywordFloor, Math.max(0, base - 8));
                break;
        }

        adjusted = Math.max(0, adjusted - mitigationCredit);
        if (mitigationCredit >= 16 && adjusted < 40) {
            adjusted = Math.min(adjusted, 32);
        }
        adjusted = Math.max(0, Math.min(100, adjusted));
        String displayRisk = adjusted >= 70 ? "HIGH" : (adjusted >= 40 ? "MEDIUM" : "LOW");
        return new ClauseAssessment(displayRisk, adjusted);
    }

    private static int keywordFloor(String text) {
        if (containsAny(text, CRITICAL_TERMS)) {
            return 82;
        }
        if (containsAny(text, ELEVATED_TERMS)) {
            return 46;
        }
        if (containsAny(text, MODERATE_TERMS)) {
            return 34;
        }
        return 0;
    }

    private static int mitigationCredit(String text) {
        int credit = 0;
        for (String term : MITIGATING_TERMS) {
            if (text.contains(term)) {
                credit += switch (term) {
                    case "responsible for any damages caused", "responsible for damages caused",
                         "strict confidentiality and consent", "handled with strict confidentiality",
                         "limited to the total amount paid", "limited to the amount paid",
                         "payments are refundable", "refundable within" -> 14;
                    case "due to negligence" -> 8;
                    default -> 10;
                };
            }
        }
        return Math.min(40, credit);
    }

    private static boolean containsAny(String text, String[] terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static String buildSummary(String overallRisk, int riskPercentage, int high, int medium, int low, boolean truncated) {
        String base;
        if ("HIGH".equals(overallRisk)) {
            base = "This contract contains material legal risk and should be escalated before acceptance.";
        } else if ("MEDIUM".equals(overallRisk)) {
            base = "This contract appears workable, but several terms deserve legal review before approval.";
        } else {
            base = "This contract appears comparatively safe, with mostly routine language and limited red flags.";
        }

        String counts = String.format(
            " Clause mix: %d high-risk, %d medium-risk, %d low-risk clauses. Overall risk score: %d%%.",
            high,
            medium,
            low,
            riskPercentage
        );

        if (truncated) {
            counts += " Very long content was processed in capped batches, so use the result as a decision aid rather than a final legal opinion.";
        }
        return base + counts;
    }
}
