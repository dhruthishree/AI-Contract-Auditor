import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.border.AbstractBorder;

public final class UIComponents {
    private UIComponents() {
    }

    public static Color adjustColor(Color color, int delta) {
        int red = Math.max(0, Math.min(255, color.getRed() + delta));
        int green = Math.max(0, Math.min(255, color.getGreen() + delta));
        int blue = Math.max(0, Math.min(255, color.getBlue() + delta));
        return new Color(red, green, blue);
    }

    public static final class StyledButton extends JButton {
        private Color baseColor;
        private Color hoverColor;
        private Color textColor = Color.WHITE;

        public StyledButton(String text, Color baseColor) {
            super(text);
            this.baseColor = baseColor;
            this.hoverColor = adjustColor(baseColor, 18);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 13));
            setBorder(BorderFactory.createCompoundBorder(new RoundedBorder(14), BorderFactory.createEmptyBorder(11, 16, 11, 16)));
            setContentAreaFilled(false);
            setOpaque(false);
            setForeground(textColor);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    repaint();
                }
            });
        }

        public void setPalette(Color baseColor, Color hoverColor, Color textColor) {
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            this.textColor = textColor;
            setForeground(textColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D graphics2D = (Graphics2D) graphics.create();
            graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = !isEnabled() ? new Color(160, 168, 178) : (getModel().isRollover() ? hoverColor : baseColor);
            graphics2D.setColor(fill);
            graphics2D.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            graphics2D.dispose();
            super.paintComponent(graphics);
        }
    }

    public static class RoundedPanel extends JPanel {
        private final int radius;

        public RoundedPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D graphics2D = (Graphics2D) graphics.create();
            graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics2D.setColor(getBackground());
            graphics2D.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            graphics2D.dispose();
            super.paintComponent(graphics);
        }
    }

    public static final class RoundedBorder extends AbstractBorder {
        private final int radius;

        public RoundedBorder(int radius) {
            this.radius = radius;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D graphics2D = (Graphics2D) graphics.create();
            graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics2D.setColor(new Color(190, 196, 204));
            graphics2D.setStroke(new BasicStroke(1f));
            graphics2D.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            graphics2D.dispose();
        }

        @Override
        public Insets getBorderInsets(Component component) {
            return new Insets(1, 1, 1, 1);
        }
    }

    public static final class PillBorder extends AbstractBorder {
        private final Color color;

        public PillBorder(Color color) {
            this.color = color;
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D graphics2D = (Graphics2D) graphics.create();
            graphics2D.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics2D.setColor(color);
            graphics2D.setStroke(new BasicStroke(1.2f));
            graphics2D.drawRoundRect(x, y, width - 1, height - 1, height - 1, height - 1);
            graphics2D.dispose();
        }
    }

    public static final class ThemePalette {
        public final Color background;
        public final Color surface;
        public final Color card;
        public final Color viewerBackground;
        public final Color hero;
        public final Color text;
        public final Color mutedText;
        public final Color accent;
        public final Color buttonPrimary;
        public final Color buttonSuccess;
        public final Color buttonSecondary;
        public final Color success;
        public final Color warning;
        public final Color danger;
        public final Color progressTrack;
        public final Color keywordHighlight;
        public final Color border;

        private ThemePalette(
            Color background,
            Color surface,
            Color card,
            Color viewerBackground,
            Color hero,
            Color text,
            Color mutedText,
            Color accent,
            Color buttonPrimary,
            Color buttonSuccess,
            Color buttonSecondary,
            Color success,
            Color warning,
            Color danger,
            Color progressTrack,
            Color keywordHighlight,
            Color border
        ) {
            this.background = background;
            this.surface = surface;
            this.card = card;
            this.viewerBackground = viewerBackground;
            this.hero = hero;
            this.text = text;
            this.mutedText = mutedText;
            this.accent = accent;
            this.buttonPrimary = buttonPrimary;
            this.buttonSuccess = buttonSuccess;
            this.buttonSecondary = buttonSecondary;
            this.success = success;
            this.warning = warning;
            this.danger = danger;
            this.progressTrack = progressTrack;
            this.keywordHighlight = keywordHighlight;
            this.border = border;
        }

        public static ThemePalette light() {
            return new ThemePalette(
                new Color(240, 244, 248),
                new Color(255, 255, 255),
                new Color(248, 250, 252),
                new Color(252, 253, 255),
                new Color(15, 37, 64),
                new Color(28, 35, 43),
                new Color(103, 116, 131),
                new Color(26, 95, 180),
                new Color(16, 107, 163),
                new Color(16, 135, 90),
                new Color(52, 96, 178),
                new Color(33, 145, 88),
                new Color(214, 135, 34),
                new Color(196, 62, 62),
                new Color(222, 228, 235),
                new Color(255, 238, 186),
                new Color(205, 212, 220)
            );
        }

        public static ThemePalette dark() {
            return new ThemePalette(
                new Color(20, 24, 32),
                new Color(29, 35, 45),
                new Color(36, 43, 55),
                new Color(23, 28, 37),
                new Color(12, 28, 50),
                new Color(232, 238, 245),
                new Color(163, 176, 189),
                new Color(74, 144, 226),
                new Color(42, 125, 196),
                new Color(34, 161, 109),
                new Color(72, 106, 166),
                new Color(54, 201, 130),
                new Color(241, 165, 59),
                new Color(241, 98, 98),
                new Color(53, 61, 75),
                new Color(122, 92, 30),
                new Color(72, 82, 97)
            );
        }
    }
}
