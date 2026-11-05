/* شرح الملف: ينسّق شاشة التشغيل بكروت وأزرار موحدة وخطوط واضحة، مع دعم العربية ولوحة المفاتيح. */
package SuiteSupport;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.*;

final class DesktopTheme {
    static final Color BACKGROUND = new Color(245, 246, 250),
            INK = new Color(25, 32, 54),
            MUTED = new Color(112, 121, 144),
            PURPLE = new Color(108, 76, 235),
            LINE = new Color(229, 232, 241),
            NAVY = new Color(18, 24, 45),
            SOFT = new Color(241, 237, 255),
            GREEN = new Color(24, 137, 110);

    private DesktopTheme() {}

    static void install() throws Exception {
        UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        var font = new javax.swing.plaf.FontUIResource("Segoe UI", Font.PLAIN, 14);
        for (Object key : UIManager.getDefaults().keySet().toArray())
            if (key.toString().endsWith(".font")) UIManager.put(key, font);
        UIManager.put("ComboBox.background", Color.WHITE);
        UIManager.put("ComboBox.selectionBackground", SOFT);
        UIManager.put("ComboBox.selectionForeground", PURPLE);
        UIManager.put("ScrollBar.width", 9);
    }

    static JPanel transparent(LayoutManager layout) {
        var panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static JLabel label(String value, int size, Color color, boolean bold) {
        var text = new JLabel(value);
        text.setForeground(color);
        text.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        return text;
    }

    static class Card extends JPanel {
        private final Color color;

        Card(LayoutManager layout, Color color) {
            super(layout);
            this.color = color;
            setOpaque(false);
            setBorder(new EmptyBorder(16, 22, 16, 22));
            setAlignmentX(Component.RIGHT_ALIGNMENT);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            var g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
            if (color.equals(Color.WHITE)) {
                g.setColor(LINE);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 24, 24);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    static Card card(String title, String number) {
        var card = new Card(new BorderLayout(0, 12), Color.WHITE);
        var header = transparent(new BorderLayout(10, 0));
        header.add(label(title, 16, INK, true), BorderLayout.CENTER);
        var badge = label(number, 13, PURPLE, true);
        badge.setBorder(new EmptyBorder(0, 8, 0, 0));
        header.add(badge, BorderLayout.LINE_START);
        card.add(header, BorderLayout.NORTH);
        return card;
    }

    static JButton button(String title, boolean primary) {
        var button = new JButton(title);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorder(new EmptyBorder(12, 20, 12, 20));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setForeground(primary ? Color.WHITE : INK);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setUI(
                new BasicButtonUI() {
                    @Override
                    public void paint(Graphics graphics, JComponent component) {
                        var g = (Graphics2D) graphics.create();
                        g.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        Color fill = primary ? PURPLE : Color.WHITE;
                        if (!button.isEnabled())
                            fill = primary ? new Color(177, 165, 223) : new Color(243, 244, 248);
                        else if (button.getModel().isRollover())
                            fill = primary ? new Color(89, 59, 210) : SOFT;
                        if (Boolean.TRUE.equals(button.getClientProperty("nav")))
                            fill =
                                    Boolean.TRUE.equals(button.getClientProperty("navSelected"))
                                            ? new Color(61, 51, 113)
                                            : button.getModel().isRollover()
                                                    ? new Color(42, 49, 78)
                                                    : new Color(25, 33, 58);
                        g.setColor(fill);
                        g.fillRoundRect(0, 0, button.getWidth(), button.getHeight(), 14, 14);
                        if (!primary && !Boolean.TRUE.equals(button.getClientProperty("nav"))) {
                            g.setColor(LINE);
                            g.drawRoundRect(
                                    0, 0, button.getWidth() - 1, button.getHeight() - 1, 14, 14);
                        }
                        if (button.hasFocus()) {
                            g.setColor(new Color(178, 157, 255));
                            g.setStroke(new BasicStroke(2));
                            g.drawRoundRect(
                                    2, 2, button.getWidth() - 5, button.getHeight() - 5, 12, 12);
                        }
                        g.dispose();
                        super.paint(graphics, component);
                    }
                });
        return button;
    }

    static void input(JComponent control) {
        control.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        control.setForeground(INK);
        control.setBackground(Color.WHITE);
        control.setBorder(
                BorderFactory.createCompoundBorder(
                        new LineBorder(LINE, 1, true), new EmptyBorder(7, 10, 7, 10)));
        control.setPreferredSize(new Dimension(180, 36));
        if (control instanceof JComboBox<?> combo)
            combo.setUI(
                    new BasicComboBoxUI() {
                        @Override
                        protected JButton createArrowButton() {
                            var arrow =
                                    new JButton("") {
                                        @Override
                                        protected void paintComponent(Graphics graphics) {
                                            super.paintComponent(graphics);
                                            var g = (Graphics2D) graphics.create();
                                            g.setRenderingHint(
                                                    RenderingHints.KEY_ANTIALIASING,
                                                    RenderingHints.VALUE_ANTIALIAS_ON);
                                            g.setColor(MUTED);
                                            g.setStroke(new BasicStroke(1.5f));
                                            int x = getWidth() / 2, y = getHeight() / 2;
                                            g.drawLine(x - 4, y - 2, x, y + 2);
                                            g.drawLine(x, y + 2, x + 4, y - 2);
                                            g.dispose();
                                        }
                                    };
                            arrow.setBorder(null);
                            arrow.setBackground(Color.WHITE);
                            arrow.setForeground(MUTED);
                            arrow.setFocusable(false);
                            return arrow;
                        }
                    });
        if (control instanceof JCheckBox box) {
            box.setOpaque(false);
            box.setBorder(new EmptyBorder(5, 0, 5, 0));
        }
    }

    static JPanel field(String title, JComponent control) {
        input(control);
        var panel = transparent(new BorderLayout(0, 4));
        var label = label(title, 13, MUTED, false);
        label.setLabelFor(control);
        panel.add(label, BorderLayout.NORTH);
        panel.add(control, BorderLayout.CENTER);
        return panel;
    }

    static JTextArea copy(String value) {
        var text = new JTextArea(value);
        text.setEditable(false);
        text.setOpaque(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setRows(2);
        text.setForeground(MUTED);
        text.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        text.setBorder(null);
        return text;
    }

    static JScrollPane scroll(Component content) {
        var scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        return scroll;
    }
}
