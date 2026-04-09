public final class Explainer {
    private Explainer() {
    }

    public static String explainClause(String clauseText, String risk, double score) {
        String normalizedRisk = risk == null ? "LOW" : risk.toUpperCase();
        String confidenceHint = score >= 0.8 ? "strongly" : (score >= 0.55 ? "moderately" : "lightly");

        switch (normalizedRisk) {
            case "HIGH":
                return "This clause " + confidenceHint + " signals one-sided obligations, financial exposure, or restrictive legal terms.";
            case "MEDIUM":
                return "This clause introduces obligations or ambiguity that should be checked before signature.";
            default:
                return "This clause looks comparatively standard and carries limited visible risk.";
        }
    }

    public static String shortenClause(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= maxLength) {
            return normalized;
        }
        return normalized.substring(0, Math.max(0, maxLength - 3)).trim() + "...";
    }

    public static String explainEffectiveClause(AIClient.ClauseResult clause) {
        RiskAnalyzer.ClauseAssessment assessment = RiskAnalyzer.assessClause(clause);
        switch (assessment.displayRisk) {
            case "HIGH":
                return "This clause has a strong enough risk signal to deserve immediate legal review.";
            case "MEDIUM":
                return "This clause has some meaningful risk indicators and should be reviewed before signing.";
            default:
                return "This clause shows only limited risk signal in the current analysis.";
        }
    }
}
