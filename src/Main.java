import java.io.File;

public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            GUIApp.main(args);
            return;
        }

        File file = new File(args[0]);
        ContractReader.ContractData contract = ContractReader.readContract(file);
        AIClient.AnalysisResult result = AIClient.analyze(contract.getText());
        RiskAnalyzer.RiskReport report = RiskAnalyzer.analyze(result);

        System.out.println("Application: AI Contract Auditor");
        System.out.println("File: " + contract.getFile().getName());
        System.out.println("Overall Risk: " + report.overallRisk + " (" + report.riskPercentage + "%)");
        System.out.println("Confidence: " + report.confidencePercentage + "%");
        System.out.println("Suggested Action: " + report.suggestedAction);
        System.out.println();
        for (AIClient.ClauseResult clause : result.clauses) {
            RiskAnalyzer.ClauseAssessment assessment = RiskAnalyzer.assessClause(clause);
            System.out.printf("[%s] %d%% %s%n", assessment.displayRisk, assessment.impactPercentage, Explainer.shortenClause(clause.text, 120));
            System.out.println("  " + Explainer.explainEffectiveClause(clause));
        }
    }
}
