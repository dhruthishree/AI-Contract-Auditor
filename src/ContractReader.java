import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ContractReader {
    private ContractReader() {
    }

    public static final class ContractData {
        private final File file;
        private final String text;
        private final String fileType;
        private final int pageCount;
        private final int characterCount;
        private final List<String> warnings;

        public ContractData(File file, String text, String fileType, int pageCount, List<String> warnings) {
            this.file = file;
            this.text = text;
            this.fileType = fileType;
            this.pageCount = pageCount;
            this.characterCount = text.length();
            this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
        }

        public File getFile() {
            return file;
        }

        public String getText() {
            return text;
        }

        public String getFileType() {
            return fileType;
        }

        public int getPageCount() {
            return pageCount;
        }

        public int getCharacterCount() {
            return characterCount;
        }

        public List<String> getWarnings() {
            return warnings;
        }
    }

    public static ContractData readContract(File file) throws IOException {
        if (file == null || !file.exists() || !file.isFile()) {
            throw new IOException("The selected file could not be found.");
        }

        String name = file.getName().toLowerCase();
        if (name.endsWith(".pdf")) {
            return readPdf(file);
        }
        if (name.endsWith(".txt")) {
            return readTextFile(file);
        }
        throw new IOException("Unsupported file format. Please upload a PDF or TXT contract.");
    }

    private static ContractData readTextFile(File file) throws IOException {
        String raw = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        String cleaned = cleanText(raw);
        if (cleaned.isBlank()) {
            throw new IOException("The selected text document is empty.");
        }

        List<String> warnings = new ArrayList<>();
        if (cleaned.length() > 30000) {
            warnings.add("Large contract detected. Analysis may be processed in batches.");
        }
        return new ContractData(file, cleaned, "TXT", 1, warnings);
    }

    private static ContractData readPdf(File file) throws IOException {
        Object document = null;
        try {
            configurePdfBoxFontCache(file);
            Class<?> documentClass = Class.forName("org.apache.pdfbox.pdmodel.PDDocument");
            document = loadPdfDocument(file, documentClass);

            Method getNumberOfPages = documentClass.getMethod("getNumberOfPages");
            int pageCount = ((Number) getNumberOfPages.invoke(document)).intValue();
            if (pageCount <= 0) {
                throw new IOException("The selected PDF does not contain any pages.");
            }

            Class<?> stripperClass = Class.forName("org.apache.pdfbox.text.PDFTextStripper");
            Object stripper = stripperClass.getDeclaredConstructor().newInstance();
            invokeIfPresent(stripperClass, stripper, "setSortByPosition", boolean.class, true);

            StringBuilder extracted = new StringBuilder(Math.max(8192, pageCount * 1200));
            for (int page = 1; page <= pageCount; page++) {
                invokeIfPresent(stripperClass, stripper, "setStartPage", int.class, page);
                invokeIfPresent(stripperClass, stripper, "setEndPage", int.class, page);
                Method getText = stripperClass.getMethod("getText", documentClass);
                extracted.append((String) getText.invoke(stripper, document));
                extracted.append(System.lineSeparator()).append(System.lineSeparator());
            }

            String cleaned = cleanText(extracted.toString());
            if (cleaned.isBlank()) {
                throw new IOException("No readable text was found in this PDF. It may be image-based or empty.");
            }

            List<String> warnings = new ArrayList<>();
            if (pageCount > 25 || cleaned.length() > 30000) {
                warnings.add("Large PDF detected. The AI request will be safely batched.");
            }
            return new ContractData(file, cleaned, "PDF", pageCount, warnings);
        } catch (ClassNotFoundException ex) {
            throw new IOException(
                "PDF support is not available because Apache PDFBox is missing from the runtime classpath. " +
                "Run the app with either `src\\pdfbox-app-2.0.36.jar` or the full PDFBox 3 dependency set."
            );
        } catch (NoClassDefFoundError ex) {
            String missing = ex.getMessage() == null ? "a required PDFBox dependency" : ex.getMessage().replace('/', '.');
            throw new IOException(
                "PDF support is installed but incomplete. Missing runtime dependency: " + missing +
                ". The simplest fix is to run with `src\\pdfbox-app-2.0.36.jar` on the classpath."
            );
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            String message = cause == null ? ex.getMessage() : cause.getMessage();
            String normalized = message == null ? "" : message.toLowerCase();
            if (normalized.contains("password")) {
                throw new IOException("This PDF is password-protected and cannot be analyzed.");
            }
            if (normalized.contains("header") || normalized.contains("trailer") || normalized.contains("xref")) {
                throw new IOException("The PDF appears to be corrupted or unreadable.");
            }
            throw new IOException("Unable to extract text from the PDF: " + (message == null ? "unknown error" : message), cause);
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IOException("Unable to extract text from the PDF: " + ex.getMessage(), ex);
        } finally {
            closeQuietly(document);
        }
    }

    private static void configurePdfBoxFontCache(File file) {
        if (System.getProperty("pdfbox.fontcache") != null) {
            return;
        }
        try {
            File baseDir = file.getAbsoluteFile().getParentFile();
            File cacheDir = new File(baseDir, ".pdfbox-cache");
            if (!cacheDir.exists()) {
                cacheDir.mkdirs();
            }
            System.setProperty("pdfbox.fontcache", cacheDir.getAbsolutePath());
        } catch (Exception ignored) {
        }
    }

    private static Object loadPdfDocument(File file, Class<?> documentClass) throws Exception {
        try {
            Class<?> loaderClass = Class.forName("org.apache.pdfbox.Loader");
            Method loadPdf = loaderClass.getMethod("loadPDF", File.class);
            return loadPdf.invoke(null, file);
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
            Method legacyLoad = documentClass.getMethod("load", File.class);
            return legacyLoad.invoke(null, file);
        }
    }

    private static void invokeIfPresent(Class<?> type, Object target, String methodName, Class<?> parameterType, Object argument) {
        try {
            Method method = type.getMethod(methodName, parameterType);
            method.invoke(target, argument);
        } catch (Exception ignored) {
        }
    }

    private static void closeQuietly(Object document) {
        if (document == null) {
            return;
        }
        try {
            Method close = document.getClass().getMethod("close");
            close.invoke(document);
        } catch (Exception ignored) {
        }
    }

    private static String cleanText(String raw) {
        if (raw == null) {
            return "";
        }

        String normalized = raw.replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\u00A0', ' ')
            .replace('\u2007', ' ')
            .replace('\u202F', ' ')
            .replace('\f', '\n');

        normalized = normalized.replaceAll("[\\p{Cntrl}&&[^\n\t]]", " ");
        normalized = normalized.replaceAll("[ \t]+", " ");
        normalized = normalized.replaceAll("\\n{3,}", "\n\n");
        normalized = normalized.replaceAll("(?m)^\\s+", "");
        normalized = normalized.replaceAll("(?m)\\s+$", "");
        return normalized.trim();
    }
}
