/* شرح الملف: يلخص الاختيارات قبل التشغيل بوضوح، ويعرض مكان التنفيذ والحزمة والمتصفحات والبيزنس بدون تفاصيل الدخول. */
package SuiteSupport;

import java.awt.*;
import javax.swing.*;

final class DesktopRunSummary extends DesktopTheme.Card {
    final JButton start = DesktopTheme.button("ابدأ على جهازي  ←", true);
    final JButton open = DesktopTheme.button("افتح ملفات التشغيل", false);
    private final JLabel scope = DesktopTheme.label("Smoke", 24, Color.WHITE, true);
    private final JTextArea details = DesktopTheme.copy("");
    private final JLabel destination =
            DesktopTheme.label("على جهازي", 13, new Color(193, 180, 255), true);
    private final JTextArea state =
            DesktopTheme.copy("كل تشغيل يبدأ ببياناته وينتهي بالتنظيف المعتاد.");

    DesktopRunSummary() {
        super(new BorderLayout(0, 20), DesktopTheme.NAVY);
        setPreferredSize(new Dimension(294, 530));
        var heading = DesktopTheme.transparent(new BorderLayout(0, 12));
        heading.add(
                DesktopTheme.label("ملخص اختيارك", 14, new Color(163, 173, 198), false),
                BorderLayout.NORTH);
        heading.add(scope, BorderLayout.CENTER);
        heading.add(destination, BorderLayout.SOUTH);
        add(heading, BorderLayout.NORTH);
        details.setForeground(new Color(225, 229, 242));
        details.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        details.setRows(9);
        add(details, BorderLayout.CENTER);
        var footer = DesktopTheme.transparent(new BorderLayout(0, 12));
        state.setForeground(new Color(174, 185, 210));
        state.setRows(3);
        footer.add(state, BorderLayout.NORTH);
        var buttons = DesktopTheme.transparent(new GridLayout(0, 1, 0, 9));
        start.setPreferredSize(new Dimension(240, 48));
        buttons.add(start);
        buttons.add(open);
        footer.add(buttons, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);
        open.setEnabled(false);
    }

    void update(DesktopSuitePicker picker, DesktopRunForm form, boolean remote) {
        scope.setText(shortLabel(picker.path()));
        scope.setToolTipText(picker.label());
        destination.setText(remote ? "GitHub Actions  /  هيدلس" : "على جهازي  /  تشغيل محلي");
        start.setText(remote ? "شغّل على GitHub" : "ابدأ على جهازي");
        try {
            var draft = form.draft();
            details.setText(
                    (picker.path().startsWith("suites/levels/") ? "" : picker.label() + "\n\n")
                            + draft.environment()
                            + "  /  "
                            + draft.tenant()
                            + "\n\n"
                            + form.businessSummary()
                            + "\n"
                            + form.policySummary()
                            + "\n\n"
                            + "المطلوب: "
                            + draft.workers()
                            + " متصفحات · "
                            + (remote || draft.headless() ? "هيدلس" : "مرئية")
                            + (draft.business().additionalTax()
                                    ? "\nالضريبة الإضافية مفعّلة"
                                    : ""));
        } catch (IllegalArgumentException invalid) {
            details.setText(invalid.getMessage());
        }
    }

    private String shortLabel(String path) {
        return switch (path) {
            case "suites/levels/smoke-testng.xml" -> "Smoke";
            case "suites/levels/sanity-testng.xml" -> "Sanity";
            case "suites/levels/e2e-testng.xml" -> "E2E";
            case "suites/levels/regression-testng.xml" -> "Regression";
            case XmlSuiteCatalog.SALES_POLICY_REVIEW -> "مراجعة الفواتير";
            default -> "مراجعة شاشة";
        };
    }

    void status(String value) {
        state.setText(value);
    }
}
