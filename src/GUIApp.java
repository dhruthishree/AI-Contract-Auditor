import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

public class GUIApp extends JFrame {
    private static final String APP_NAME = "AI Contract Auditor";
    private static final String TAGLINE = "AI-powered legal risk analysis";
    private static final String[] KEYWORDS = {
        "indemnify", "indemnification", "penalty", "non-refundable", "liability",
        "termination", "exclusive", "non-compete", "confidentiality", "assignment",
        "arbitration", "force majeure", "warranty"
    };

    private boolean darkMode;
    private ContractReader.ContractData currentContract;
    private AIClient.AnalysisResult lastAnalysisResult;

    private JPanel rootPanel;
    private JPanel headerPanel;
    private JPanel toolbarPanel;
    private JPanel leftPanel;
    private JPanel rightPanel;
    private JTextPane contractViewer;
    private JScrollPane contractScrollPane;
    private JLabel fileNameLabel;
    private JLabel documentMetaLabel;
    private JLabel statusLabel;
    private JProgressBar loadingBar;
    private UIComponents.StyledButton uploadButton;
    private UIComponents.StyledButton analyzeButton;
    private UIComponents.StyledButton themeButton;
    private JLabel overallRiskValue;
    private JProgressBar riskBar;
    private JLabel confidenceValue;
    private JLabel actionValue;
    private JLabel summaryValue;
    private JLabel clauseCountLabel;
    private JPanel overviewCard;
    private JPanel confidenceCard;
    private JPanel actionCard;
    private JPanel summaryCard;
    private JPanel clauseContainer;
    private JScrollPane clauseScrollPane;
    private final List<ClauseCard> clauseCards = new ArrayList<>();

    public GUIApp() {
        setTitle(APP_NAME);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1280, 820));
        setSize(1360, 860);
        setLocationRelativeTo(null);
        buildUI();
        applyTheme();
        renderEmptyState();
    }

    private void buildUI() {
        rootPanel = new JPanel(new BorderLayout(0, 18));
        rootPanel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        setContentPane(rootPanel);

        rootPanel.add(buildTopSection(), BorderLayout.NORTH);
        rootPanel.add(buildMainSection(), BorderLayout.CENTER);
    }

    private JComponent buildTopSection() {
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        headerPanel = new UIComponents.RoundedPanel(26);
        headerPanel.setLayout(new BorderLayout(18, 0));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JPanel brandPanel = new JPanel();
        brandPanel.setOpaque(false);
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));

        JLabel titleLabel = new JLabel(APP_NAME);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 30));
        JLabel taglineLabel = new JLabel(TAGLINE);
        taglineLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        taglineLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        brandPanel.add(titleLabel);
        brandPanel.add(taglineLabel);

        themeButton = new UIComponents.StyledButton("Light Mode", new Color(52, 96, 178));
        themeButton.addActionListener(event -> {
            darkMode = !darkMode;
            applyTheme();
        });

        headerPanel.add(brandPanel, BorderLayout.WEST);
        headerPanel.add(themeButton, BorderLayout.EAST);

        toolbarPanel = new UIComponents.RoundedPanel(22);
        toolbarPanel.setLayout(new BorderLayout(16, 0));
        toolbarPanel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        buttonRow.setOpaque(false);
        uploadButton = new UIComponents.StyledButton("Upload Contract", new Color(16, 107, 163));
        analyzeButton = new UIComponents.StyledButton("Analyze", new Color(16, 135, 90));
        analyzeButton.setEnabled(false);
        uploadButton.addActionListener(event -> uploadContract());
        analyzeButton.addActionListener(event -> analyzeContract());
        buttonRow.add(uploadButton);
        buttonRow.add(analyzeButton);

        JPanel infoPanel = new JPanel();
        infoPanel.setOpaque(false);
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        fileNameLabel = new JLabel("No contract selected");
        fileNameLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        documentMetaLabel = new JLabel("Upload a PDF or TXT contract to begin.");
        documentMetaLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        infoPanel.add(fileNameLabel);
        infoPanel.add(Box.createVerticalStrut(4));
        infoPanel.add(documentMetaLabel);

        JPanel loadingPanel = new JPanel();
        loadingPanel.setOpaque(false);
        loadingPanel.setLayout(new BoxLayout(loadingPanel, BoxLayout.Y_AXIS));
        statusLabel = new JLabel("Ready");
        statusLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        loadingBar = new JProgressBar();
        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.setPreferredSize(new Dimension(170, 10));
        loadingPanel.add(statusLabel);
        loadingPanel.add(Box.createVerticalStrut(8));
        loadingPanel.add(loadingBar);

        toolbarPanel.add(buttonRow, BorderLayout.WEST);
        toolbarPanel.add(infoPanel, BorderLayout.CENTER);
        toolbarPanel.add(loadingPanel, BorderLayout.EAST);

        stack.add(headerPanel);
        stack.add(Box.createVerticalStrut(14));
        stack.add(toolbarPanel);
        return stack;
    }

    private JComponent buildMainSection() {
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setBorder(null);
        splitPane.setDividerSize(10);
        splitPane.setResizeWeight(0.53);
        splitPane.setOpaque(false);
        splitPane.setLeftComponent(buildViewerPanel());
        splitPane.setRightComponent(buildDashboardPanel());
        return splitPane;
    }

    private JComponent buildViewerPanel() {
        leftPanel = new UIComponents.RoundedPanel(24);
        leftPanel.setLayout(new BorderLayout(0, 14));
        leftPanel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        leftPanel.add(createSectionHeader("Contract Viewer", "Extracted contract text with keyword cues for faster review."), BorderLayout.NORTH);

        contractViewer = new JTextPane();
        contractViewer.setEditable(false);
        contractViewer.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        contractViewer.setMargin(new Insets(18, 18, 18, 18));
        contractViewer.putClientProperty("JTextPane.honorDisplayProperties", Boolean.TRUE);

        contractScrollPane = new JScrollPane(contractViewer);
        contractScrollPane.setBorder(new UIComponents.RoundedBorder(20));
        contractScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        leftPanel.add(contractScrollPane, BorderLayout.CENTER);
        return leftPanel;
    }

    private JComponent buildDashboardPanel() {
        rightPanel = new UIComponents.RoundedPanel(24);
        rightPanel.setLayout(new BorderLayout(0, 14));
        rightPanel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        rightPanel.add(createSectionHeader("Analysis Dashboard", "Risk signal, confidence, summary, and clause-level commentary."), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);

        JPanel metrics = new JPanel(new java.awt.GridLayout(1, 3, 12, 0));
        metrics.setOpaque(false);
        overviewCard = createMetricCard("Overall Risk");
        confidenceCard = createMetricCard("Confidence");
        actionCard = createMetricCard("Suggested Action");

        overallRiskValue = createMetricValue("Awaiting analysis", 24);
        overallRiskValue.setToolTipText("Green means lower risk, orange medium risk, red higher risk.");
        riskBar = new JProgressBar(0, 100);
        riskBar.setStringPainted(true);
        riskBar.setValue(0);
        riskBar.setBorder(BorderFactory.createEmptyBorder());

        confidenceValue = createMetricValue("0%", 26);
        actionValue = createMetricValue("Review", 26);

        overviewCard.add(overallRiskValue);
        overviewCard.add(Box.createVerticalStrut(12));
        overviewCard.add(riskBar);
        confidenceCard.add(confidenceValue);
        confidenceCard.add(Box.createVerticalGlue());
        actionCard.add(actionValue);
        actionCard.add(Box.createVerticalGlue());

        metrics.add(overviewCard);
        metrics.add(confidenceCard);
        metrics.add(actionCard);

        summaryCard = new UIComponents.RoundedPanel(22);
        summaryCard.setLayout(new BoxLayout(summaryCard, BoxLayout.Y_AXIS));
        summaryCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel summaryTitle = new JLabel("Summary");
        summaryTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        summaryValue = new JLabel();
        summaryValue.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        summaryValue.setVerticalAlignment(SwingConstants.TOP);
        summaryCard.add(summaryTitle);
        summaryCard.add(Box.createVerticalStrut(10));
        summaryCard.add(summaryValue);

        JPanel clauseSection = new JPanel(new BorderLayout(0, 10));
        clauseSection.setOpaque(false);
        clauseCountLabel = new JLabel("Clause-by-clause breakdown will appear here.");
        clauseCountLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        clauseContainer = new JPanel();
        clauseContainer.setOpaque(false);
        clauseContainer.setLayout(new BoxLayout(clauseContainer, BoxLayout.Y_AXIS));
        clauseScrollPane = new JScrollPane(clauseContainer);
        clauseScrollPane.setBorder(new UIComponents.RoundedBorder(20));
        clauseScrollPane.getVerticalScrollBar().setUnitIncrement(16);
        clauseSection.add(clauseCountLabel, BorderLayout.NORTH);
        clauseSection.add(clauseScrollPane, BorderLayout.CENTER);

        JPanel lower = new JPanel(new BorderLayout(0, 14));
        lower.setOpaque(false);
        lower.add(summaryCard, BorderLayout.NORTH);
        lower.add(clauseSection, BorderLayout.CENTER);

        content.add(metrics, BorderLayout.NORTH);
        content.add(lower, BorderLayout.CENTER);
        rightPanel.add(content, BorderLayout.CENTER);
        return rightPanel;
    }

    private JPanel createMetricCard(String title) {
        UIComponents.RoundedPanel panel = new UIComponents.RoundedPanel(20);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel label = new JLabel(title);
        label.setFont(new Font("Segoe UI", Font.BOLD, 14));
        panel.add(label);
        panel.add(Box.createVerticalStrut(10));
        return panel;
    }

    private JLabel createMetricValue(String text, int fontSize) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, fontSize));
        return label;
    }

    private JComponent createSectionHeader(String title, String subtitle) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(6));
        panel.add(subtitleLabel);
        return panel;
    }

    private void uploadContract() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Contract");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("Contract documents (*.pdf, *.txt)", "pdf", "txt"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File selectedFile = chooser.getSelectedFile();
        setBusy(true, "Loading contract...");
        analyzeButton.setEnabled(false);

        new javax.swing.SwingWorker<ContractReader.ContractData, Void>() {
            @Override
            protected ContractReader.ContractData doInBackground() throws Exception {
                return ContractReader.readContract(selectedFile);
            }

            @Override
            protected void done() {
                try {
                    currentContract = get();
                    fileNameLabel.setText(currentContract.getFile().getName());
                    documentMetaLabel.setText(String.format(
                        "%s document | %d pages | %,d characters",
                        currentContract.getFileType(),
                        currentContract.getPageCount(),
                        currentContract.getCharacterCount()
                    ));
                    populateContractViewer(currentContract.getText());
                    analyzeButton.setEnabled(true);
                    statusLabel.setText("Contract ready for analysis");
                    renderEmptyState();

                    if (!currentContract.getWarnings().isEmpty()) {
                        JOptionPane.showMessageDialog(
                            GUIApp.this,
                            String.join("\n", currentContract.getWarnings()),
                            "Document Notice",
                            JOptionPane.INFORMATION_MESSAGE
                        );
                    }
                } catch (Exception ex) {
                    currentContract = null;
                    fileNameLabel.setText("No contract selected");
                    documentMetaLabel.setText("Upload a PDF or TXT contract to begin.");
                    populateContractViewer("");
                    renderEmptyState();
                    statusLabel.setText("Upload failed");
                    JOptionPane.showMessageDialog(
                        GUIApp.this,
                        ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage(),
                        "File Read Error",
                        JOptionPane.ERROR_MESSAGE
                    );
                } finally {
                    setBusy(false, null);
                }
            }
        }.execute();
    }

    private void analyzeContract() {
        if (currentContract == null || currentContract.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Please upload a non-empty contract before running analysis.", "Empty Input", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setBusy(true, "Analyzing contract...");
        AIClient.analyzeAsync(currentContract.getText(), new AIClient.AnalysisCallback() {
            @Override
            public void onSuccess(AIClient.AnalysisResult result) {
                SwingUtilities.invokeLater(() -> {
                    renderAnalysis(result);
                    setBusy(false, null);
                });
            }

            @Override
            public void onError(String message) {
                SwingUtilities.invokeLater(() -> {
                    setBusy(false, null);
                    JOptionPane.showMessageDialog(
                        GUIApp.this,
                        message + "\n\nMake sure `ai_server.py` is running on port 5000 before analyzing.",
                        "AI Server Failure",
                        JOptionPane.ERROR_MESSAGE
                    );
                });
            }
        });
    }

    private void setBusy(boolean busy, String message) {
        uploadButton.setEnabled(!busy);
        analyzeButton.setEnabled(!busy && currentContract != null && !currentContract.getText().isBlank());
        loadingBar.setVisible(busy);
        if (busy) {
            statusLabel.setText(message == null ? "Working..." : message);
        } else if (message != null) {
            statusLabel.setText(message);
        }
    }

    private void populateContractViewer(String text) {
        contractViewer.setText(text);
        contractViewer.setCaretPosition(0);
        StyledDocument document = contractViewer.getStyledDocument();
        SimpleAttributeSet attrs = new SimpleAttributeSet();
        StyleConstants.setLineSpacing(attrs, 0.18f);
        StyleConstants.setFontFamily(attrs, "Segoe UI");
        StyleConstants.setFontSize(attrs, 15);
        document.setParagraphAttributes(0, document.getLength(), attrs, false);
        highlightKeywords(text);
    }

    private void highlightKeywords(String text) {
        contractViewer.getHighlighter().removeAllHighlights();
        String lowercase = text.toLowerCase();
        UIComponents.ThemePalette palette = theme();
        for (String keyword : KEYWORDS) {
            int index = lowercase.indexOf(keyword.toLowerCase());
            while (index >= 0) {
                try {
                    contractViewer.getHighlighter().addHighlight(
                        index,
                        index + keyword.length(),
                        new DefaultHighlighter.DefaultHighlightPainter(palette.keywordHighlight)
                    );
                } catch (BadLocationException ignored) {
                }
                index = lowercase.indexOf(keyword.toLowerCase(), index + keyword.length());
            }
        }
    }

    private void renderEmptyState() {
        lastAnalysisResult = null;
        overallRiskValue.setText("Awaiting analysis");
        overallRiskValue.setForeground(theme().mutedText);
        riskBar.setValue(0);
        riskBar.setString("0%");
        confidenceValue.setText("0%");
        actionValue.setText("Review");
        summaryValue.setText(htmlWrap("Upload a contract and run analysis to receive an AI-generated summary, a suggested action, and clause-level guidance."));
        clauseCountLabel.setText("Clause-by-clause breakdown will appear here.");
        clauseContainer.removeAll();
        clauseCards.clear();
        clauseContainer.add(createEmptyClauseMessage());
        clauseContainer.revalidate();
        clauseContainer.repaint();
    }

    private JComponent createEmptyClauseMessage() {
        UIComponents.RoundedPanel panel = new UIComponents.RoundedPanel(18);
        panel.setLayout(new BorderLayout());
        panel.setBackground(theme().card);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JLabel label = new JLabel("No clauses to display yet.");
        label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        label.setForeground(theme().mutedText);
        panel.add(label, BorderLayout.CENTER);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        return panel;
    }

    private void renderAnalysis(AIClient.AnalysisResult result) {
        lastAnalysisResult = result;
        RiskAnalyzer.RiskReport report = RiskAnalyzer.analyze(result);
        Color riskColor = riskColor(report.overallRisk);

        overallRiskValue.setText(report.overallRisk + " RISK");
        overallRiskValue.setForeground(riskColor);
        riskBar.setValue(report.riskPercentage);
        riskBar.setString(report.riskPercentage + "%");
        riskBar.setForeground(riskColor);
        confidenceValue.setText(report.confidencePercentage + "%");
        actionValue.setText(report.suggestedAction);
        actionValue.setForeground(riskColor);
        summaryValue.setText(htmlWrap(report.summary));
        clauseCountLabel.setText(String.format(
            "%d clauses reviewed | %d high | %d medium | %d low",
            result.clauses.size(),
            report.highCount,
            report.mediumCount,
            report.lowCount
        ));

        clauseContainer.removeAll();
        clauseCards.clear();
        for (int index = 0; index < result.clauses.size(); index++) {
            ClauseCard card = new ClauseCard(index + 1, result.clauses.get(index));
            clauseCards.add(card);
            clauseContainer.add(card);
            clauseContainer.add(Box.createVerticalStrut(10));
        }

        if (result.truncated) {
            JLabel note = new JLabel("Long-document safeguard applied: analysis used capped batches for stability.");
            note.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            note.setForeground(theme().mutedText);
            clauseContainer.add(note);
        }

        statusLabel.setText(result.truncated ? "Analysis complete with batching safeguards" : "Analysis complete");
        clauseContainer.revalidate();
        clauseContainer.repaint();
        clauseScrollPane.getVerticalScrollBar().setValue(0);
    }

    private void applyTheme() {
        UIComponents.ThemePalette palette = theme();
        themeButton.setText(darkMode ? "Dark Mode" : "Light Mode");

        rootPanel.setBackground(palette.background);
        headerPanel.setBackground(palette.hero);
        toolbarPanel.setBackground(palette.surface);
        leftPanel.setBackground(palette.surface);
        rightPanel.setBackground(palette.surface);
        overviewCard.setBackground(palette.card);
        confidenceCard.setBackground(palette.card);
        actionCard.setBackground(palette.card);
        summaryCard.setBackground(palette.card);
        contractViewer.setBackground(palette.viewerBackground);
        contractViewer.setForeground(palette.text);
        contractScrollPane.getViewport().setBackground(palette.viewerBackground);
        clauseScrollPane.getViewport().setBackground(palette.surface);
        clauseContainer.setBackground(palette.surface);
        loadingBar.setForeground(palette.accent);
        riskBar.setBackground(palette.progressTrack);

        uploadButton.setPalette(palette.buttonPrimary, UIComponents.adjustColor(palette.buttonPrimary, 18), Color.WHITE);
        analyzeButton.setPalette(palette.buttonSuccess, UIComponents.adjustColor(palette.buttonSuccess, 18), Color.WHITE);
        themeButton.setPalette(palette.buttonSecondary, UIComponents.adjustColor(palette.buttonSecondary, 18), Color.WHITE);

        styleLabels(rootPanel, palette);
        for (ClauseCard card : clauseCards) {
            card.applyTheme(palette);
        }
        highlightKeywords(contractViewer.getText());
        if (lastAnalysisResult != null) {
            renderAnalysis(lastAnalysisResult);
        }
        repaint();
    }

    private void styleLabels(Component component, UIComponents.ThemePalette palette) {
        if (component instanceof JLabel) {
            ((JLabel) component).setForeground(palette.text);
        }
        if (component instanceof JProgressBar) {
            ((JProgressBar) component).setBackground(palette.progressTrack);
        }
        if (component instanceof JComponent) {
            for (Component child : ((JComponent) component).getComponents()) {
                styleLabels(child, palette);
            }
        }
        fileNameLabel.setForeground(palette.text);
        documentMetaLabel.setForeground(palette.mutedText);
        statusLabel.setForeground(palette.mutedText);
        clauseCountLabel.setForeground(palette.mutedText);
        summaryValue.setForeground(palette.text);
    }

    private UIComponents.ThemePalette theme() {
        return darkMode ? UIComponents.ThemePalette.dark() : UIComponents.ThemePalette.light();
    }

    private Color riskColor(String risk) {
        UIComponents.ThemePalette palette = theme();
        if ("HIGH".equalsIgnoreCase(risk)) {
            return palette.danger;
        }
        if ("MEDIUM".equalsIgnoreCase(risk)) {
            return palette.warning;
        }
        return palette.success;
    }

    private String htmlWrap(String text) {
        return "<html><div style='width: 420px; line-height: 1.5;'>" + escapeHtml(text) + "</div></html>";
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new GUIApp().setVisible(true);
        });
    }

    private final class ClauseCard extends UIComponents.RoundedPanel {
        private final JLabel titleLabel;
        private final JLabel badgeLabel;
        private final JLabel scoreLabel;
        private final JLabel clauseTextLabel;
        private final JLabel explanationLabel;

        private ClauseCard(int index, AIClient.ClauseResult clause) {
            super(18);
            setLayout(new BorderLayout(0, 10));
            setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 175));
            RiskAnalyzer.ClauseAssessment assessment = RiskAnalyzer.assessClause(clause);

            JPanel header = new JPanel(new BorderLayout());
            header.setOpaque(false);
            titleLabel = new JLabel("Clause " + index);
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));

            JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            rightHeader.setOpaque(false);
            scoreLabel = new JLabel(String.format("Impact %d%%", assessment.impactPercentage));
            scoreLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
            badgeLabel = new JLabel(assessment.displayRisk, SwingConstants.CENTER);
            badgeLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badgeLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            rightHeader.add(scoreLabel);
            rightHeader.add(badgeLabel);

            clauseTextLabel = new JLabel(htmlWrap(Explainer.shortenClause(clause.text, 210)));
            clauseTextLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            explanationLabel = new JLabel(htmlWrap(Explainer.explainEffectiveClause(clause)));
            explanationLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));

            header.add(titleLabel, BorderLayout.WEST);
            header.add(rightHeader, BorderLayout.EAST);
            add(header, BorderLayout.NORTH);
            add(clauseTextLabel, BorderLayout.CENTER);
            add(explanationLabel, BorderLayout.SOUTH);

            applyTheme(theme());
        }

        private void applyTheme(UIComponents.ThemePalette palette) {
            Color riskColor = riskColor(badgeLabel.getText());
            setBackground(palette.card);
            titleLabel.setForeground(palette.text);
            scoreLabel.setForeground(palette.mutedText);
            clauseTextLabel.setForeground(palette.text);
            explanationLabel.setForeground(palette.mutedText);
            badgeLabel.setForeground(riskColor);
            badgeLabel.setBorder(BorderFactory.createCompoundBorder(
                new UIComponents.PillBorder(riskColor),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
            ));
        }
    }
}
