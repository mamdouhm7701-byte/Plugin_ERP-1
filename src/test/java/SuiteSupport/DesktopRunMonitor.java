/* شرح الملف: يعرض تقدم التشغيل بعبارات مفهومة وعدادات فعلية، ويفصل التفاصيل الطويلة في سجل مستقل. */
package SuiteSupport;

import java.awt.*;
import java.time.*;
import javax.swing.*;

final class DesktopRunMonitor extends JPanel {
    final JButton open = DesktopTheme.button("افتح ملفات التشغيل", false);
    private final JLabel headline =
            DesktopTheme.label("مفيش تشغيل بدأ من الشاشة دي لسه", 22, DesktopTheme.INK, true);
    private final JTextArea current =
            DesktopTheme.copy("اختار الحزمة والإعدادات، وهتلاقي متابعة التشغيل هنا.");
    private final JLabel passed = DesktopTheme.label("0", 32, DesktopTheme.GREEN, true),
            failed = DesktopTheme.label("0", 32, new Color(194, 65, 88), true),
            skipped = DesktopTheme.label("0", 32, new Color(190, 126, 35), true);
    private final JLabel elapsed = DesktopTheme.label("00:00", 15, DesktopTheme.MUTED, false);
    private final JTextArea log = new JTextArea();
    private final DefaultListModel<String> events = new DefaultListModel<>();
    private final JProgressBar progress = new JProgressBar();
    private final JTabbedPane tabs = new JTabbedPane();
    private final DesktopLiveView live = new DesktopLiveView();
    private Instant started;
    private int passedCount, failedCount, skippedCount;
    private final Timer clock;

    DesktopRunMonitor() {
        super(new BorderLayout(0, 18));
        setOpaque(false);
        var top = new DesktopTheme.Card(new BorderLayout(0, 12), Color.WHITE);
        top.add(headline, BorderLayout.NORTH);
        current.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        current.setRows(2);
        top.add(current, BorderLayout.CENTER);
        top.add(elapsed, BorderLayout.LINE_END);
        progress.setBorderPainted(false);
        progress.setForeground(DesktopTheme.PURPLE);
        progress.setBackground(DesktopTheme.SOFT);
        progress.setPreferredSize(new Dimension(100, 5));
        top.add(progress, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        var middle = DesktopTheme.transparent(new BorderLayout(0, 18));
        var counters = DesktopTheme.transparent(new GridLayout(1, 3, 16, 0));
        counters.add(metric("نجحت", passed));
        counters.add(metric("فشلت", failed));
        counters.add(metric("لم تُنفّذ", skipped));
        middle.add(counters, BorderLayout.NORTH);
        tabs.addTab("المتصفحات مباشرة", live);
        var recent = new JList<>(events);
        recent.setFixedCellHeight(43);
        recent.setBackground(Color.WHITE);
        recent.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        recent.setCellRenderer(
                new DefaultListCellRenderer() {
                    @Override
                    public Component getListCellRendererComponent(
                            JList<?> list,
                            Object value,
                            int index,
                            boolean selected,
                            boolean focused) {
                        var label =
                                (JLabel)
                                        super.getListCellRendererComponent(
                                                list, value, index, selected, focused);
                        String text = value.toString();
                        label.setText(text);
                        label.setForeground(
                                text.startsWith("[نجحت]")
                                        ? DesktopTheme.GREEN
                                        : text.startsWith("[فشلت")
                                                ? new Color(194, 65, 88)
                                                : DesktopTheme.INK);
                        label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                        return label;
                    }
                });
        tabs.addTab("آخر النتائج", DesktopTheme.scroll(recent));
        log.setEditable(false);
        log.setFont(new Font("Consolas", Font.PLAIN, 12));
        log.setBackground(DesktopTheme.NAVY);
        log.setForeground(new Color(220, 225, 240));
        log.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        log.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        tabs.addTab("السجل التفصيلي", DesktopTheme.scroll(log));
        middle.add(tabs, BorderLayout.CENTER);
        add(middle, BorderLayout.CENTER);
        open.setEnabled(false);
        var actions = DesktopTheme.transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.add(open);
        add(actions, BorderLayout.SOUTH);
        clock =
                new Timer(
                        1000,
                        event -> {
                            if (started != null) {
                                long seconds = Duration.between(started, Instant.now()).toSeconds();
                                elapsed.setText(
                                        String.format("%02d:%02d", seconds / 60, seconds % 60));
                            }
                        });
    }

    private JPanel metric(String title, JLabel value) {
        var card = new DesktopTheme.Card(new BorderLayout(0, 8), Color.WHITE);
        card.add(DesktopTheme.label(title, 14, DesktopTheme.MUTED, false), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    void start(boolean remote, String summary) {
        live.reset();
        tabs.setEnabledAt(0, remote);
        tabs.setSelectedIndex(remote ? 0 : 1);
        passedCount = failedCount = skippedCount = 0;
        passed.setText(remote ? "—" : "0");
        failed.setText(remote ? "—" : "0");
        skipped.setText(remote ? "—" : "0");
        events.clear();
        log.setText("");
        headline.setText(remote ? "جاري إرسال التشغيل إلى GitHub" : "جاري تجهيز تجربة الاختبار");
        current.setText(summary);
        started = Instant.now();
        elapsed.setText("00:00");
        progress.setIndeterminate(true);
        clock.start();
    }

    void line(String line) {
        log.append(line + "\n");
        if (log.getDocument().getLength() > 220000) log.replaceRange("", 0, 60000);
        log.setCaretPosition(log.getDocument().getLength());
        if (line.startsWith("[بدأت الحالة")) {
            headline.setText("جاري تجربة الحالات");
            current.setText(line.substring(line.indexOf(']') + 1).strip());
        }
        if (line.startsWith("[جاري]")) current.setText(line.substring(7));
        if (line.startsWith("[نجحت]")) {
            passed.setText(Integer.toString(++passedCount));
            addEvent(line);
        } else if (line.startsWith("[فشلت")) {
            failed.setText(Integer.toString(++failedCount));
            addEvent(line);
        } else if (line.startsWith("[لم تنفذ]")) {
            skipped.setText(Integer.toString(++skippedCount));
            addEvent(line);
        }
    }

    private void addEvent(String value) {
        events.add(0, value);
        if (events.size() > 150) events.remove(events.size() - 1);
    }

    void remote(DesktopGitHubClient.Progress state) {
        headline.setText(
                state.completed()
                        ? "انتهى تشغيل GitHub"
                        : state.status().equals("waiting")
                                ? "في انتظار موافقة على GitHub"
                                : state.status().equals("in_progress")
                                        ? "التشغيل جاري على GitHub"
                                        : "GitHub في انتظار بدء التشغيل");
        current.setText(
                state.completed()
                        ? "النتيجة: "
                                + DesktopGitHubClient.resultLabel(state.conclusion())
                                + " — افتح تشغيل GitHub للتقرير والملفات"
                        : state.step());
        if (state.completed()) stop();
    }

    void preview(DesktopLiveSnapshot snapshot) {
        live.showSnapshot(snapshot);
        var state = snapshot.state();
        passed.setText(Integer.toString(state.optInt("passed")));
        failed.setText(Integer.toString(state.optInt("failed")));
        skipped.setText(Integer.toString(state.optInt("skipped")));
        String message = state.optString("problem");
        if (message.isBlank()) message = state.optString("phase");
        var active = state.optJSONArray("active");
        if (active != null && !active.isEmpty())
            message += "\n" + active.getJSONObject(0).optString("label");
        current.setText(message);
    }

    void acceptedWithoutIdentity() {
        headline.setText("اترسل طلب التشغيل");
        current.setText(
                "GitHub لم يرجّع رقم تشغيل مؤكد. افتح صفحة التشغيل للمتابعة، وراجعها قبل إرسال طلب آخر.");
        stop();
    }

    void finish(int exit) {
        headline.setText(
                exit == 0
                        ? "اكتمل التشغيل والتنظيف"
                        : exit == 1
                                ? "انتهى التشغيل وفيه حالات فاشلة"
                                : "التشغيل غير مكتمل أو التنظيف محتاج مراجعة");
        current.setText(
                exit == 0
                        ? "النتائج وملفات التشغيل جاهزة للمراجعة."
                        : "راجع النتائج والسجل؛ احتفظ بملفات الاسترجاع لو التنظيف لم يكتمل.");
        stop();
    }

    void error(String message) {
        headline.setText("التشغيل محتاج مراجعة");
        current.setText(message);
        line(message);
        stop();
    }

    void updateError(String message) {
        current.setText("تعذر تحديث GitHub؛ التشغيل قد يكون لسه جاريًا. " + message);
    }

    void stop() {
        progress.setIndeterminate(false);
        clock.stop();
    }
}
