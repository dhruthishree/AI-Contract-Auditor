import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.SwingWorker;

public final class AIClient {
    private static final String AI_SERVER_URL = "http://localhost:5000/analyze";
    private static final int TIMEOUT_MS = 30000;
    private static final int MAX_BATCH_CHARS = 12000;
    private static final int MAX_BATCH_COUNT = 5;

    private AIClient() {
    }

    public interface AnalysisCallback {
        void onSuccess(AnalysisResult result);
        void onError(String message);
    }

    public static final class ClauseResult {
        public final String text;
        public final String risk;
        public final double score;
        public final String explanation;

        public ClauseResult(String text, String risk, double score, String explanation) {
            this.text = text;
            this.risk = risk;
            this.score = score;
            this.explanation = explanation;
        }
    }

    public static final class AnalysisResult {
        public final List<ClauseResult> clauses;
        public final String overallRisk;
        public final double confidence;
        public final boolean truncated;
        public final int processedCharacters;
        public final int originalCharacters;

        public AnalysisResult(
            List<ClauseResult> clauses,
            String overallRisk,
            double confidence,
            boolean truncated,
            int processedCharacters,
            int originalCharacters
        ) {
            this.clauses = clauses;
            this.overallRisk = overallRisk;
            this.confidence = confidence;
            this.truncated = truncated;
            this.processedCharacters = processedCharacters;
            this.originalCharacters = originalCharacters;
        }
    }

    public static void analyzeAsync(String contractText, AnalysisCallback callback) {
        new SwingWorker<AnalysisResult, Void>() {
            @Override
            protected AnalysisResult doInBackground() throws Exception {
                return analyze(contractText);
            }

            @Override
            protected void done() {
                try {
                    callback.onSuccess(get());
                } catch (Exception ex) {
                    String message = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    callback.onError(message == null ? "Unknown analysis error." : message);
                }
            }
        }.execute();
    }

    public static AnalysisResult analyze(String contractText) throws IOException {
        String normalized = normalize(contractText);
        if (normalized.isBlank()) {
            throw new IOException("Contract text is empty.");
        }

        List<String> batches = createBatches(normalized);
        if (batches.isEmpty()) {
            throw new IOException("No analyzable text was found in the contract.");
        }

        List<ClauseResult> allClauses = new ArrayList<>();
        double weightedConfidence = 0.0;
        int processedCharacters = 0;
        boolean truncated = false;
        String highestRisk = "LOW";

        for (int index = 0; index < batches.size(); index++) {
            if (index >= MAX_BATCH_COUNT) {
                truncated = true;
                break;
            }

            String batch = batches.get(index);
            BatchResult batchResult = analyzeBatch(batch);
            processedCharacters += batch.length();
            weightedConfidence += batchResult.confidence * batch.length();
            highestRisk = pickHigherRisk(highestRisk, batchResult.overallRisk);
            allClauses.addAll(batchResult.clauses);
        }

        if (allClauses.isEmpty()) {
            throw new IOException("The AI service returned no clause analysis.");
        }

        double confidence = processedCharacters == 0 ? 0.0 : weightedConfidence / processedCharacters;
        return new AnalysisResult(
            allClauses,
            highestRisk,
            confidence,
            truncated || processedCharacters < normalized.length(),
            processedCharacters,
            normalized.length()
        );
    }

    private static BatchResult analyzeBatch(String batchText) throws IOException {
        String jsonInput = "{\"text\":" + jsonEscape(batchText) + "}";
        HttpURLConnection connection = null;

        try {
            URL url = new URL(AI_SERVER_URL);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setDoOutput(true);

            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(jsonInput.getBytes(StandardCharsets.UTF_8));
            }

            int responseCode = connection.getResponseCode();
            String body = responseCode >= 400 ? readStream(connection.getErrorStream()) : readStream(connection.getInputStream());
            if (responseCode != HttpURLConnection.HTTP_OK) {
                if (body.contains("\"error\"")) {
                    throw new IOException(extractTopLevelString(body, "error"));
                }
                throw new IOException("AI server request failed with HTTP " + responseCode + ".");
            }
            return parseResponse(body);
        } catch (IOException ex) {
            String message = ex.getMessage() == null ? "" : ex.getMessage();
            if (message.isBlank()) {
                throw new IOException("Unable to reach the AI analysis server on localhost:5000.");
            }
            throw ex;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static BatchResult parseResponse(String json) throws IOException {
        String overallRisk = extractTopLevelString(json, "overall_risk");
        double confidence = extractTopLevelDouble(json, "confidence");
        List<ClauseResult> clauses = new ArrayList<>();

        for (String clauseJson : extractClauseObjects(json)) {
            String text = extractTopLevelString(clauseJson, "text");
            String risk = extractTopLevelString(clauseJson, "risk");
            double score = extractTopLevelDouble(clauseJson, "score");
            if (text == null || risk == null) {
                continue;
            }
            String normalizedRisk = risk.toUpperCase(Locale.ENGLISH);
            clauses.add(new ClauseResult(text, normalizedRisk, score, Explainer.explainClause(text, normalizedRisk, score)));
        }

        return new BatchResult(clauses, overallRisk == null ? "LOW" : overallRisk.toUpperCase(Locale.ENGLISH), confidence);
    }

    private static List<String> extractClauseObjects(String json) {
        List<String> objects = new ArrayList<>();
        int clausesIndex = json.indexOf("\"clauses\"");
        if (clausesIndex < 0) {
            return objects;
        }

        int arrayStart = json.indexOf('[', clausesIndex);
        if (arrayStart < 0) {
            return objects;
        }

        int depth = 0;
        int objectStart = -1;
        boolean inString = false;
        boolean escaped = false;

        for (int index = arrayStart + 1; index < json.length(); index++) {
            char ch = json.charAt(index);

            if (escaped) {
                escaped = false;
                continue;
            }
            if (ch == '\\') {
                escaped = true;
                continue;
            }
            if (ch == '"') {
                inString = !inString;
                continue;
            }
            if (inString) {
                continue;
            }

            if (ch == '{') {
                if (depth == 0) {
                    objectStart = index;
                }
                depth++;
            } else if (ch == '}') {
                depth--;
                if (depth == 0 && objectStart >= 0) {
                    objects.add(json.substring(objectStart, index + 1));
                    objectStart = -1;
                }
            } else if (ch == ']' && depth == 0) {
                break;
            }
        }

        return objects;
    }

    private static List<String> createBatches(String normalizedText) {
        String[] paragraphs = normalizedText.split("\\n\\s*\\n");
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String paragraph : paragraphs) {
            String candidate = paragraph.trim();
            if (candidate.isEmpty()) {
                continue;
            }

            if (candidate.length() > MAX_BATCH_CHARS) {
                flushCurrentChunk(chunks, current);
                splitOversizedParagraph(candidate, chunks);
                continue;
            }

            if (current.length() + candidate.length() + 2 > MAX_BATCH_CHARS) {
                flushCurrentChunk(chunks, current);
            }

            if (current.length() > 0) {
                current.append("\n\n");
            }
            current.append(candidate);
        }

        flushCurrentChunk(chunks, current);
        return chunks;
    }

    private static void splitOversizedParagraph(String paragraph, List<String> chunks) {
        String[] sentences = paragraph.split("(?<=[.!?])\\s+");
        StringBuilder current = new StringBuilder();

        for (String sentence : sentences) {
            String cleaned = sentence.trim();
            if (cleaned.isEmpty()) {
                continue;
            }

            if (cleaned.length() > MAX_BATCH_CHARS) {
                flushCurrentChunk(chunks, current);
                int start = 0;
                while (start < cleaned.length()) {
                    int end = Math.min(start + MAX_BATCH_CHARS, cleaned.length());
                    chunks.add(cleaned.substring(start, end));
                    start = end;
                }
                continue;
            }

            if (current.length() + cleaned.length() + 1 > MAX_BATCH_CHARS) {
                flushCurrentChunk(chunks, current);
            }

            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(cleaned);
        }

        flushCurrentChunk(chunks, current);
    }

    private static void flushCurrentChunk(List<String> chunks, StringBuilder current) {
        if (current.length() == 0) {
            return;
        }
        chunks.add(current.toString());
        current.setLength(0);
    }

    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\r\n", "\n")
            .replace('\r', '\n')
            .replaceAll("[ \t]+", " ")
            .replaceAll("\\n{3,}", "\n\n")
            .trim();
    }

    private static String readStream(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
            return builder.toString();
        }
    }

    private static String extractTopLevelString(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? unescapeJson(matcher.group(1)) : null;
    }

    private static double extractTopLevelDouble(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*([-0-9.]+)");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? safeParseDouble(matcher.group(1)) : 0.0;
    }

    private static double safeParseDouble(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (Exception ex) {
            return 0.0;
        }
    }

    private static String unescapeJson(String value) {
        return value
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")
            .replace("\\/", "/");
    }

    private static String jsonEscape(String value) {
        String escaped = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t");
        return "\"" + escaped + "\"";
    }

    private static String pickHigherRisk(String left, String right) {
        return riskRank(right) > riskRank(left) ? right : left;
    }

    private static int riskRank(String risk) {
        if ("HIGH".equalsIgnoreCase(risk)) {
            return 3;
        }
        if ("MEDIUM".equalsIgnoreCase(risk)) {
            return 2;
        }
        return 1;
    }

    private static final class BatchResult {
        private final List<ClauseResult> clauses;
        private final String overallRisk;
        private final double confidence;

        private BatchResult(List<ClauseResult> clauses, String overallRisk, double confidence) {
            this.clauses = clauses;
            this.overallRisk = overallRisk;
            this.confidence = confidence;
        }
    }
}
