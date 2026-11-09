/* شرح الملف: يعرض الحزم الرئيسية بكروت واضحة، ويتيح البحث في الشاشات والأقسام مع شرح الاختيار الحالي. */
package SuiteSupport;

import java.awt.*;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.*;

final class DesktopSuitePicker extends DesktopTheme.Card {
    private final List<XmlSuiteCatalog.Entry> catalog = XmlSuiteCatalog.load(Path.of(""));
    private final DefaultListModel<XmlSuiteCatalog.Entry> entries = new DefaultListModel<>();
    private final JList<XmlSuiteCatalog.Entry> list = new JList<>(entries);
    private final JTextField search = new JTextField();
    private final JComboBox<String> module = new JComboBox<>();
    private final JCheckBox advanced = new JCheckBox("إظهار الملفات المتقدمة");
    private final JLabel empty =
            DesktopTheme.label(
                    "مفيش ملفات مطابقة — الاختيار الحالي لم يتغير", 12, DesktopTheme.MUTED, false);
    private final JTextArea description = DesktopTheme.copy("");
    private final Map<String, JButton> cards = new LinkedHashMap<>();
    private XmlSuiteCatalog.Entry selected;
    private boolean remote;
    private Runnable changed = () -> {};

    DesktopSuitePicker() {
        super(new BorderLayout(0, 14), Color.WHITE);
        add(
                DesktopTheme.label("01   اختار نطاق التجربة", 17, DesktopTheme.INK, true),
                BorderLayout.NORTH);
        var body = DesktopTheme.transparent(new BorderLayout(0, 12));
        var quick = DesktopTheme.transparent(new GridLayout(1, 4, 12, 0));
        String[][] types = {
            {"smoke", "Smoke", "الأساسيات السريعة"},
            {"sanity", "Sanity", "مراجعة مركزة"},
            {"e2e", "E2E", "رحلة عمل كاملة"},
            {"regression", "Regression", "المراجعة الشاملة"}
        };
        for (var type : types) {
            String path = "suites/levels/" + type[0] + "-testng.xml";
            var button =
                    DesktopTheme.button(
                            "<html><div style='text-align:center'><b>"
                                    + type[1]
                                    + "</b><br><span style='font-size:10px'>"
                                    + type[2]
                                    + "</span></div></html>",
                            false);
            button.setPreferredSize(new Dimension(140, 72));
            button.addActionListener(
                    event ->
                            choose(
                                    catalog.stream()
                                            .filter(entry -> entry.path().equals(path))
                                            .findFirst()
                                            .orElseThrow()));
            cards.put(path, button);
            quick.add(button);
        }
        var shortcuts = DesktopTheme.transparent(new BorderLayout(0, 8));
        shortcuts.add(quick, BorderLayout.NORTH);
        var invoiceReview = DesktopTheme.button("مراجعة الفواتير · ٦ تركيبات ضريبة وخصم", false);
        invoiceReview.addActionListener(
                event ->
                        catalog.stream()
                                .filter(
                                        entry ->
                                                entry.path()
                                                        .equals(
                                                                XmlSuiteCatalog
                                                                        .SALES_POLICY_REVIEW))
                                .findFirst()
                                .ifPresent(this::choose));
        cards.put(XmlSuiteCatalog.SALES_POLICY_REVIEW, invoiceReview);
        shortcuts.add(invoiceReview, BorderLayout.CENTER);
        body.add(shortcuts, BorderLayout.NORTH);
        var details = DesktopTheme.transparent(new BorderLayout(0, 10));
        description.setRows(2);
        description.setPreferredSize(new Dimension(300, 34));
        details.add(description, BorderLayout.NORTH);
        var browse = DesktopTheme.button("ابحث عن شاشة أو ملف محدد   +", false);
        var about = DesktopTheme.button("شرح الحزمة", false);
        about.addActionListener(
                event -> {
                    var text = DesktopTheme.copy(selected.description() + "\n\n" + selected.path());
                    text.setRows(10);
                    text.setColumns(48);
                    var pane = new JScrollPane(text);
                    pane.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                    JOptionPane.showMessageDialog(
                            this, pane, selected.label(), JOptionPane.INFORMATION_MESSAGE);
                });
        var choices = DesktopTheme.transparent(new BorderLayout(10, 0));
        choices.add(browse, BorderLayout.CENTER);
        choices.add(about, BorderLayout.LINE_END);
        details.add(choices, BorderLayout.CENTER);
        var browser = DesktopTheme.transparent(new BorderLayout(0, 10));
        browser.setVisible(false);
        var filters = DesktopTheme.transparent(new BorderLayout(10, 0));
        DesktopTheme.input(search);
        search.setToolTipText("ابحث بالعربي أو باسم الملف");
        DesktopTheme.input(module);
        module.addItem("كل الأقسام");
        catalog.stream()
                .map(XmlSuiteCatalog.Entry::module)
                .distinct()
                .sorted()
                .forEach(module::addItem);
        filters.add(DesktopTheme.field("ابحث بالاسم أو الملف", search), BorderLayout.CENTER);
        filters.add(DesktopTheme.field("القسم", module), BorderLayout.LINE_END);
        browser.add(filters, BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(4);
        list.setFixedCellHeight(46);
        list.setBackground(Color.WHITE);
        list.setCellRenderer(
                new DefaultListCellRenderer() {
                    @Override
                    public Component getListCellRendererComponent(
                            JList<?> source,
                            Object value,
                            int index,
                            boolean active,
                            boolean focused) {
                        var label =
                                (JLabel)
                                        super.getListCellRendererComponent(
                                                source, value, index, active, focused);
                        var entry = (XmlSuiteCatalog.Entry) value;
                        label.setText(entry.label() + "  /  " + entry.module());
                        label.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
                        label.setBackground(active ? DesktopTheme.SOFT : Color.WHITE);
                        label.setForeground(active ? DesktopTheme.PURPLE : DesktopTheme.INK);
                        label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                        label.setToolTipText(entry.path());
                        return label;
                    }
                });
        var results = DesktopTheme.transparent(new BorderLayout(0, 7));
        results.add(empty, BorderLayout.NORTH);
        results.add(new JScrollPane(list), BorderLayout.CENTER);
        browser.add(results, BorderLayout.CENTER);
        DesktopTheme.input(advanced);
        browser.add(advanced, BorderLayout.SOUTH);
        var center = DesktopTheme.transparent(new BorderLayout(0, 10));
        center.add(details, BorderLayout.NORTH);
        center.add(browser, BorderLayout.CENTER);
        body.add(center, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        browse.addActionListener(
                event -> {
                    browser.setVisible(!browser.isVisible());
                    browse.setText(
                            browser.isVisible()
                                    ? "إخفاء قائمة الشاشات   −"
                                    : "ابحث عن شاشة أو ملف محدد   +");
                    revalidate();
                });
        list.addListSelectionListener(
                event -> {
                    if (!event.getValueIsAdjusting() && list.getSelectedValue() != null)
                        choose(list.getSelectedValue());
                });
        search.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void insertUpdate(DocumentEvent e) {
                                filter();
                            }

                            public void removeUpdate(DocumentEvent e) {
                                filter();
                            }

                            public void changedUpdate(DocumentEvent e) {
                                filter();
                            }
                        });
        module.addActionListener(event -> filter());
        advanced.addActionListener(event -> filter());
        filter();
        choose(
                catalog.stream()
                        .filter(entry -> entry.path().equals("suites/levels/smoke-testng.xml"))
                        .findFirst()
                        .orElseThrow());
    }

    static boolean matches(XmlSuiteCatalog.Entry entry, String query) {
        return (entry.label()
                        + " "
                        + entry.module()
                        + " "
                        + entry.path()
                        + " "
                        + entry.description())
                .toLowerCase(Locale.ROOT)
                .contains(query.strip().toLowerCase(Locale.ROOT));
    }

    private void filter() {
        entries.clear();
        catalog.stream()
                .filter(
                        entry ->
                                advanced.isSelected()
                                        || entry.path().startsWith("suites/")
                                        || entry.path().equals(XmlSuiteCatalog.SALES_POLICY_REVIEW))
                .filter(entry -> !remote || DesktopGitHubRequest.supported(entry.path()))
                .filter(
                        entry ->
                                module.getSelectedIndex() == 0
                                        || entry.module().equals(module.getSelectedItem()))
                .filter(entry -> matches(entry, search.getText()))
                .forEach(entries::addElement);
        empty.setVisible(entries.isEmpty());
    }

    private void choose(XmlSuiteCatalog.Entry entry) {
        selected = entry;
        description.setText(
                switch (entry.path()) {
                    case "suites/levels/smoke-testng.xml" ->
                            "فحص سريع لأهم الوظائف المشتركة، للتأكد إن البداية سليمة قبل التشغيل الأكبر.";
                    case "suites/levels/sanity-testng.xml" ->
                            "مراجعة مركزة لوظائف مختارة بعد التعديل، مع اختبار البيانات والنتائج.";
                    case "suites/levels/e2e-testng.xml" ->
                            "تجربة رحلة عمل كاملة من تجهيز البيانات لنتيجة العملية وتأثيرها.";
                    case "suites/levels/regression-testng.xml" ->
                            "حالات ERP المسجلة والمناسبة للنشاط والإعدادات اللي تختارها. شؤون الموظفين لها تشغيلها المستقل.";
                    default ->
                            entry.description().length() > 160
                                    ? entry.description().substring(0, 160) + "…"
                                    : entry.description();
                });
        cards.forEach(
                (path, button) -> {
                    button.setBorder(
                            BorderFactory.createCompoundBorder(
                                    BorderFactory.createLineBorder(
                                            path.equals(entry.path())
                                                    ? DesktopTheme.PURPLE
                                                    : DesktopTheme.LINE,
                                            path.equals(entry.path()) ? 2 : 1,
                                            true),
                                    BorderFactory.createEmptyBorder(10, 6, 10, 6)));
                    button.setForeground(
                            path.equals(entry.path()) ? DesktopTheme.PURPLE : DesktopTheme.INK);
                });
        changed.run();
    }

    void remote(boolean value) {
        remote = value;
        cards.get(XmlSuiteCatalog.SALES_POLICY_REVIEW).setEnabled(!remote);
        filter();
        choose(selected);
        if (remote && !DesktopGitHubRequest.supported(path()))
            description.setText(
                    "الملف ده متاح محليًا فقط. اختار حزمة رئيسية أو شاشة متاحة لتشغيل GitHub.");
    }

    void onChange(Runnable callback) {
        changed = callback;
    }

    String path() {
        return selected.path();
    }

    String label() {
        return selected.label();
    }
}
