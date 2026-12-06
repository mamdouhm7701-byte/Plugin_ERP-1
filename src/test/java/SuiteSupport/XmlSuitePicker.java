/* شرح الملف: اختيار شاشة أو عدة شاشات بالبحث العربي والإنجليزي، مع وصف التغطية والإعدادات المناسبة. */
package SuiteSupport;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.event.*;

final class XmlSuitePicker extends JPanel {
    private final List<XmlSuiteCatalog.Entry> entries;
    private final JList<XmlSuiteCatalog.Entry> list = new JList<>();
    private final JTextField search = new JTextField();
    private final JComboBox<String> module = new JComboBox<>();
    private final JComboBox<String> kind =
            new JComboBox<>(
                    new String[] {
                        "كل الأنواع", "مستوى تشغيل", "موديول كامل", "شاشة", "أدوات متقدمة"
                    });
    private final JCheckBox advanced = new JCheckBox("أدوات متقدمة ومداخل قديمة");
    private final Map<String, XmlSuiteCatalog.Entry> chosen = new LinkedHashMap<>();
    private final List<ActionListener> listeners = new ArrayList<>();
    private final JLabel total = new JLabel("اختر شاشة أو موديولًا أو مستوى تشغيل");
    private final Supplier<String> activity;
    private final Map<String, org.json.JSONObject> metadata;
    private boolean refreshing;

    XmlSuitePicker(List<XmlSuiteCatalog.Entry> entries, Supplier<String> activity) {
        super(new BorderLayout(0, 5));
        this.entries = entries;
        this.activity = activity;
        metadata = SuiteOrganization.entries(java.nio.file.Path.of(""));
        module.addItem("كل الموديولات");
        entries.stream()
                .filter(e -> e.path().startsWith("suites/"))
                .map(XmlSuiteCatalog.Entry::module)
                .distinct()
                .sorted()
                .forEach(module::addItem);
        var filters = new JPanel(new GridLayout(0, 1, 0, 4));
        filters.add(new JLabel("ابحث باسم الشاشة أو الملف بالعربي أو الإنجليزي"));
        filters.add(search);
        filters.add(module);
        filters.add(kind);
        filters.add(advanced);
        var limits = new JButton("الحالات المحجوبة وحدود التجميع");
        limits.addActionListener(
                e -> {
                    var omitted =
                            SuiteOrganization.catalog(java.nio.file.Path.of(""))
                                    .getJSONArray("excluded");
                    var text = new JTextArea(15, 60);
                    text.setEditable(false);
                    text.setLineWrap(true);
                    text.setWrapStyleWord(true);
                    var body =
                            new StringBuilder(
                                    "الريجريشن يضم كل الحالات الوظيفية المتاحة للإعداد المختار."
                                            + " أربعة اختبارات ولاء محجوبة حتى يُحل عيب رجوع النقاط"
                                            + " والتنظيف. المداخل القديمة التي تكرر نفس التغطية وأدوات"
                                            + " الاستكشاف والاسترجاع منفصلة.\n\n");
                    omitted.forEach(
                            o -> {
                                var row = (org.json.JSONObject) o;
                                body.append(row.getString("class"))
                                        .append(" — ")
                                        .append(row.getString("reason"))
                                        .append("\n");
                            });
                    text.setText(body.toString());
                    text.setCaretPosition(0);
                    JOptionPane.showMessageDialog(
                            this,
                            new JScrollPane(text),
                            "حدود التغطية",
                            JOptionPane.INFORMATION_MESSAGE);
                });
        filters.add(limits);
        var clear = new JButton("مسح كل الاختيارات");
        clear.addActionListener(
                e -> {
                    chosen.clear();
                    refresh();
                });
        filters.add(clear);
        add(filters, BorderLayout.NORTH);
        var scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(640, 180));
        add(scroll, BorderLayout.CENTER);
        add(total, BorderLayout.SOUTH);
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        list.setFixedCellHeight(44);
        list.setCellRenderer(
                new DefaultListCellRenderer() {
                    @Override
                    public Component getListCellRendererComponent(
                            JList<?> owner,
                            Object value,
                            int index,
                            boolean selected,
                            boolean focus) {
                        var label =
                                (JLabel)
                                        super.getListCellRendererComponent(
                                                owner, value, index, selected, focus);
                        var entry = (XmlSuiteCatalog.Entry) value;
                        label.setHorizontalAlignment(SwingConstants.RIGHT);
                        label.setText(
                                "<html><b>"
                                        + escape(entry.label())
                                        + "</b><br><small>"
                                        + escape(entry.path())
                                        + "</small></html>");
                        label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                        return label;
                    }
                });
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        list.addListSelectionListener(
                e -> {
                    if (refreshing || e.getValueIsAdjusting()) return;
                    var picked = list.getSelectedValuesList();
                    if (picked.size() == 1 && standalone(picked.getFirst().path())) chosen.clear();
                    else if (picked.stream().anyMatch(item -> !standalone(item.path())))
                        chosen.keySet().removeIf(XmlSuitePicker::standalone);
                    for (int i = 0; i < list.getModel().getSize(); i++) {
                        var entry = list.getModel().getElementAt(i);
                        if (list.isSelectedIndex(i)) chosen.put(entry.path(), entry);
                        else chosen.remove(entry.path());
                    }
                    changed();
                });
        search.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            public void insertUpdate(DocumentEvent e) {
                                refresh();
                            }

                            public void removeUpdate(DocumentEvent e) {
                                refresh();
                            }

                            public void changedUpdate(DocumentEvent e) {
                                refresh();
                            }
                        });
        module.addActionListener(e -> refresh());
        kind.addActionListener(e -> refresh());
        advanced.addActionListener(e -> refresh());
        refresh();
    }

    static boolean matches(
            XmlSuiteCatalog.Entry entry,
            String query,
            String module,
            String activity,
            boolean advanced,
            Map<String, org.json.JSONObject> metadata) {
        if (!advanced
                && (!entry.path().startsWith("suites/") || entry.path().contains("/reviews/")))
            return false;
        if (!module.equals("كل الموديولات") && !module.equals(entry.module())) return false;
        var info = metadata.get(entry.path());
        if (info != null) {
            var acts = SuiteOrganization.array(info, "activities").toList();
            if (!acts.isEmpty() && !acts.contains(activity)) return false;
        }
        return (entry.label() + " " + entry.path() + " " + entry.description())
                .toLowerCase(Locale.ROOT)
                .contains(query.strip().toLowerCase(Locale.ROOT));
    }

    void refresh() {
        refreshing = true;
        chosen.entrySet()
                .removeIf(
                        e -> {
                            var info = metadata.get(e.getKey());
                            return info != null
                                    && !SuiteOrganization.array(info, "activities").isEmpty()
                                    && !info.getJSONArray("activities")
                                            .toList()
                                            .contains(activity.get());
                        });
        var visible =
                entries.stream()
                        .filter(
                                e ->
                                        kind.getSelectedIndex() == 0
                                                || String.valueOf(kind.getSelectedItem())
                                                        .equals(
                                                                metadata.containsKey(e.path())
                                                                        ? metadata.get(e.path())
                                                                                .optString("kind")
                                                                        : "أدوات متقدمة"))
                        .filter(
                                e ->
                                        matches(
                                                e,
                                                search.getText(),
                                                String.valueOf(module.getSelectedItem()),
                                                activity.get(),
                                                advanced.isSelected(),
                                                metadata))
                        .toList();
        list.setListData(visible.toArray(XmlSuiteCatalog.Entry[]::new));
        for (int i = 0; i < visible.size(); i++)
            if (chosen.containsKey(visible.get(i).path())) list.addSelectionInterval(i, i);
        refreshing = false;
        changed();
    }

    private void changed() {
        var methods = new HashSet<String>();
        for (String path : chosen.keySet()) {
            var info = metadata.get(path);
            if (info != null)
                SuiteOrganization.array(info, "methods").forEach(m -> methods.add(m.toString()));
        }
        total.setText(
                "المختار: "
                        + chosen.size()
                        + " ملف — "
                        + methods.size()
                        + " حالة أو عائلة حالات مفهرسة؛ التكرار يُزال قبل التشغيل.");
        listeners.forEach(l -> l.actionPerformed(new ActionEvent(this, 0, "selection")));
    }

    void addActionListener(ActionListener listener) {
        listeners.add(listener);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static boolean standalone(String path) {
        return path.contains("/reviews/")
                || (!path.startsWith("suites/modules/") && !path.startsWith("suites/business/"));
    }

    String description() {
        return chosen.values().stream()
                .map(XmlSuiteCatalog.Entry::description)
                .collect(java.util.stream.Collectors.joining("\n\n"));
    }

    Object getSelectedItem() {
        return chosen.values().stream().findFirst().orElse(null);
    }

    void setSelectedItem(XmlSuiteCatalog.Entry entry) {
        chosen.clear();
        chosen.put(entry.path(), entry);
        refresh();
    }

    void lockSelection() {
        advanced.setSelected(true);
        refresh();
        list.setEnabled(false);
        search.setEnabled(false);
        module.setEnabled(false);
        kind.setEnabled(false);
        advanced.setEnabled(false);
    }

    String selectedPaths() {
        if (chosen.isEmpty()) throw new IllegalArgumentException("اختر شاشة أو ملف تشغيل أولًا.");
        if (chosen.size() > 1
                && chosen.keySet().stream()
                        .anyMatch(
                                p ->
                                        p.contains("/reviews/")
                                                || !p.startsWith("suites/modules/")
                                                        && !p.startsWith("suites/business/")))
            throw new IllegalArgumentException(
                    "ملفات المستويات والمراجعات المتقدمة تُشغل منفردة؛ يمكنك جمع الشاشات"
                            + " والموديولات معًا.");
        return String.join("|", chosen.keySet());
    }
}
