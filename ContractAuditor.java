import java.io.*;
import java.util.*;

public class ContractAuditor {

    static String[] redFlags = {
        "terminate without notice",
        "no refund",
        "enter without permission",
        "not responsible",
        "unlimited liability",
        "penalty",
        "non-refundable"
    };

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("=== AI Contract Auditor ===");
            System.out.print("Enter contract file name: ");
            String filePath = scanner.nextLine();

            String contractText = readFile(filePath);

            if (contractText.isEmpty()) {
                System.out.println("Error reading file.");
                return;
            }

            System.out.println("\n--- Analyzing Contract ---\n");

            analyzeContract(contractText);
        }
    }

    public static String readFile(String path) {
        StringBuilder content = new StringBuilder();
        try {
            BufferedReader br = new BufferedReader(new FileReader(path));
            String line;

            while ((line = br.readLine()) != null) {
                content.append(line.toLowerCase()).append("\n");
            }

            br.close();
        } catch (IOException e) {
            return "";
        }
        return content.toString();
    }

    public static void analyzeContract(String text) {
        boolean found = false;

        for (String flag : redFlags) {
            if (text.contains(flag)) {
                found = true;
                System.out.println("⚠ RED FLAG: " + flag);
                explain(flag);
                System.out.println();
            }
        }

        if (!found) {
            System.out.println("No major risks detected.");
        }
    }

    public static void explain(String flag) {
        switch (flag) {
            case "terminate without notice":
                System.out.println("→ They can end the contract anytime without telling you.");
                break;

            case "no refund":
            case "non-refundable":
                System.out.println("→ You will not get your money back.");
                break;

            case "enter without permission":
                System.out.println("→ They can enter your place without asking.");
                break;

            case "unlimited liability":
                System.out.println("→ You may have to pay unlimited money.");
                break;

            case "penalty":
                System.out.println("→ Extra charges may apply.");
                break;

            case "not responsible":
                System.out.println("→ They are avoiding responsibility.");
                break;

            default:
                System.out.println("→ Risky clause.");
        }
    }
}