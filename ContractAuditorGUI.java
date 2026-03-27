import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;

public class ContractAuditorGUI {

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

        JFrame frame = new JFrame("AI Contract Auditor");
        frame.setSize(600, 500);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton uploadBtn = new JButton("Upload Contract");
        JTextArea outputArea = new JTextArea();
        outputArea.setEditable(false);

        JScrollPane scroll = new JScrollPane(outputArea);

        uploadBtn.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {

                JFileChooser fileChooser = new JFileChooser();
                int result = fileChooser.showOpenDialog(frame);

                if (result == JFileChooser.APPROVE_OPTION) {
                    File file = fileChooser.getSelectedFile();
                    String text = readFile(file);

                    outputArea.setText("Analyzing: " + file.getName() + "\n\n");
                    analyze(text, outputArea);
                }
            }
        });

        frame.setLayout(new BorderLayout());
        frame.add(uploadBtn, BorderLayout.NORTH);
        frame.add(scroll, BorderLayout.CENTER);

        frame.setVisible(true);
    }

    public static String readFile(File file) {
        StringBuilder content = new StringBuilder();

        try {
            BufferedReader br = new BufferedReader(new FileReader(file));
            String line;

            while ((line = br.readLine()) != null) {
                content.append(line.toLowerCase()).append("\n");
            }

            br.close();
        } catch (Exception e) {
            return "";
        }

        return content.toString();
    }

    public static void analyze(String text, JTextArea output) {
        boolean found = false;

        for (String flag : redFlags) {
            if (text.contains(flag)) {
                found = true;
                output.append("⚠ RED FLAG: " + flag + "\n");
                output.append(explain(flag) + "\n\n");
            }
        }

        if (!found) {
            output.append("No major risks detected.");
        }
    }

    public static String explain(String flag) {
        switch (flag) {
            case "terminate without notice":
                return "→ Contract can end anytime without warning.";

            case "no refund":
            case "non-refundable":
                return "→ You will not get money back.";

            case "enter without permission":
                return "→ Someone can enter your property without asking.";

            case "unlimited liability":
                return "→ You may have to pay unlimited damages.";

            case "penalty":
                return "→ Extra charges may be applied.";

            case "not responsible":
                return "→ They avoid responsibility.";

            default:
                return "→ Risky clause.";
        }
    }
}