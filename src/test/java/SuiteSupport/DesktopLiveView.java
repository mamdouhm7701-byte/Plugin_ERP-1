/* شرح الملف: يعرض صور المتصفحات المتجددة، واسم الحالة الجارية ووقت آخر تحديث، داخل شاشة متابعة GitHub. */
package SuiteSupport;

import java.awt.*;
import java.time.*;
import javax.swing.*;

final class DesktopLiveView extends JPanel {
    private final JLabel updated =
            DesktopTheme.label(
                    "المعاينة هتظهر بعد تجهيز المتصفح ورفع أول تحديث",
                    14,
                    DesktopTheme.MUTED,
                    false);
    private final JPanel frames = DesktopTheme.transparent(new GridLayout(0, 2, 12, 12));

    DesktopLiveView() {
        super(new BorderLayout(0, 10));
        setOpaque(false);
        add(updated, BorderLayout.NORTH);
        add(DesktopTheme.scroll(frames), BorderLayout.CENTER);
    }

    void reset() {
        frames.removeAll();
        updated.setText("في انتظار أول تحديث مرئي من GitHub بعد تجهيز الدخول");
        frames.revalidate();
        frames.repaint();
    }

    void showSnapshot(DesktopLiveSnapshot snapshot) {
        frames.removeAll();
        var state = snapshot.state();
        String time = state.optString("updatedAt", "");
        try {
            time =
                    Instant.parse(time)
                            .atZone(ZoneId.systemDefault())
                            .toLocalTime()
                            .withNano(0)
                            .toString();
        } catch (java.time.DateTimeException unavailable) {
            time = "غير محدد";
        }
        updated.setText("آخر تحديث " + time + " — المعاينة تتجدد كل حوالي ١٥–٢٠ ثانية");
        for (var frame : snapshot.frames()) {
            var card = new JPanel(new BorderLayout(0, 8));
            card.setBackground(Color.WHITE);
            String title = "آخر لقطة لهذا المتصفح";
            var active = state.optJSONArray("active");
            if (active != null)
                for (Object item : active) {
                    var current = (org.json.JSONObject) item;
                    if (frame.worker().equals(Long.toString(current.optLong("thread"))))
                        title = current.optString("label");
                }
            card.add(DesktopTheme.label(title, 13, DesktopTheme.INK, true), BorderLayout.NORTH);
            card.add(
                    DesktopTheme.label(
                            "وقت الصورة " + frame.capturedAt(), 11, DesktopTheme.MUTED, false),
                    BorderLayout.SOUTH);
            card.add(new FramePanel(frame.image()), BorderLayout.CENTER);
            frames.add(card);
        }
        if (snapshot.frames().isEmpty())
            frames.add(
                    DesktopTheme.copy(
                            "جاري تجهيز جلسة الدخول والمتصفحات. أول صورة هتظهر بعد اكتمال الدخول."));
        frames.revalidate();
        frames.repaint();
    }

    private static final class FramePanel extends JPanel {
        private final java.awt.image.BufferedImage image;

        FramePanel(java.awt.image.BufferedImage image) {
            this.image = image;
            setPreferredSize(new Dimension(460, 285));
            setBackground(DesktopTheme.SOFT);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            double scale =
                    Math.min(
                            (double) getWidth() / image.getWidth(),
                            (double) getHeight() / image.getHeight());
            int width = (int) (image.getWidth() * scale),
                    height = (int) (image.getHeight() * scale);
            graphics.drawImage(
                    image,
                    (getWidth() - width) / 2,
                    (getHeight() - height) / 2,
                    width,
                    height,
                    null);
        }
    }
}
