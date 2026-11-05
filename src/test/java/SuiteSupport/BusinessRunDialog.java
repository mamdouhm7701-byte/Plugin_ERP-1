/* شرح الملف: عرض نافذة اختيار البيئة والنشاط والإعدادات وعدد المتصفحات قبل التشغيل.
 */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.util.List;
import javax.swing.*;

final class BusinessRunDialog {
    record Selection(
            BusinessRunRequest business,
            String level,
            String execution,
            BusinessRunTarget target,
            int workers,
            boolean resourceProtection) {
        Selection {
            if (workers < 1 || workers > 6)
                throw new IllegalArgumentException("اختر من1 إلى6 متصفحات");
            java.util.Objects.requireNonNull(target);
        }

        Selection(
                BusinessRunRequest business,
                String level,
                String execution,
                BusinessRunTarget target,
                int workers) {
            this(business, level, execution, target, workers, true);
        }

        Selection(BusinessRunRequest business, String level, String execution, boolean demo) {
            this(
                    business,
                    level,
                    execution,
                    BusinessRunTarget.configured(
                            demo
                                    ? "Cloud"
                                    : Plugin_ERP.Util.PropertyReader.getProperty("Environment"),
                            demo ? "Demo" : Plugin_ERP.Util.PropertyReader.getProperty("Tenant")),
                    1);
        }
    }

    private record Option<T>(String label, T value) {
        public String toString() {
            return label;
        }
    }

    private BusinessRunDialog() {}

    static Selection choose() throws Exception {
        return choose(false);
    }

    static Selection choose(boolean xmlSelection) throws Exception {
        return choose(xmlSelection, false);
    }

    static Selection chooseRegressionMatrix() throws Exception {
        return choose(false, true);
    }

    private static Selection choose(boolean xmlSelection, boolean matrix) throws Exception {
        var catalog = XmlSuiteCatalog.load(java.nio.file.Path.of(""));
        var result = new java.util.concurrent.CompletableFuture<Selection>();
        SwingUtilities.invokeLater(
                () -> {
                    var frame =
                            new JFrame(
                                    matrix
                                            ? "ERP - Regression all business combinations / ريجريشن كل التركيبات"
                                            : xmlSelection
                                                    ? "ERP - XML review / اختيار ملف التشغيل"
                                                    : "ERP - Business run / تشغيل حسب النشاط");
                    frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                    var activity =
                            new JComboBox<>(
                                    new Option[] {
                                        new Option<>("عام", ActivityType.PUBLIC),
                                        new Option<>("مطاعم", ActivityType.RESTAURANT),
                                        new Option<>("مقاولات", ActivityType.CONSTRUCTION),
                                        new Option<>("خرسانة", ActivityType.CONCRETE),
                                        new Option<>("معرض سيارات", ActivityType.CAR_SHOWROOM)
                                    });
                    var discount =
                            new JComboBox<>(
                                    new Option[] {
                                        new Option<>("خصم على الحركة", DiscountLevel.TRANSACTION),
                                        new Option<>("خصم على الأصناف", DiscountLevel.ITEMS)
                                    });
                    var tax =
                            new JComboBox<>(
                                    new Option[] {
                                        new Option<>("ضريبة على الصافي", TaxPolicy.NET_BASED),
                                        new Option<>(
                                                "ضريبة على الأصناف — تسمح بالإعفاء",
                                                TaxPolicy.ITEM_BASED),
                                        new Option<>("السعر شامل الضريبة", TaxPolicy.PRICE_INCLUDED)
                                    });
                    var stock =
                            new JComboBox<>(
                                    new Option[] {
                                        new Option<>("جرد دوري", StocktakingMethod.PERIODIC),
                                        new Option<>("جرد مستمر", StocktakingMethod.CONTINUOUS)
                                    });
                    var additional = new JCheckBox("ضريبة إضافية للمطاعم 100% (بعد الخصم)");
                    additional.setEnabled(false);
                    activity.addActionListener(
                            e -> {
                                boolean restaurant =
                                        ((Option<?>) activity.getSelectedItem()).value()
                                                == ActivityType.RESTAURANT;
                                additional.setEnabled(restaurant);
                                if (!restaurant) additional.setSelected(false);
                            });
                    var properties = Plugin_ERP.Util.PropertyReader.loadProperties();
                    var environment = new JComboBox<>(new String[] {"Cloud", "Test"});
                    environment.setSelectedItem(
                            Plugin_ERP.Util.PropertyReader.getProperty("Environment"));
                    var tenant = new JComboBox<String>();
                    tenant.setEditable(true);
                    var url = new JTextField(40);
                    var username = new JTextField(25);
                    var password = new JPasswordField(25);
                    var workers = new JSpinner(new SpinnerNumberModel(1, 1, 6, 1));
                    var protection =
                            new JCheckBox(
                                    "تلقائي — تقليل العدد حسب RAM وCPU (ألغِ العلامة للعدد اليدوي)",
                                    true);
                    Runnable refreshTenants =
                            () -> {
                                String env = environment.getSelectedItem().toString();
                                tenant.removeAllItems();
                                BusinessRunTarget.tenants(properties, env).forEach(tenant::addItem);
                                String preferred =
                                        env.equals("Test")
                                                ? "TestURL"
                                                : Plugin_ERP.Util.PropertyReader.getProperty(
                                                        "Tenant");
                                if (preferred != null) tenant.setSelectedItem(preferred);
                                url.setText(
                                        java.util.Objects.toString(
                                                properties.getProperty(
                                                        java.util.Objects.toString(
                                                                tenant.getSelectedItem(), "")),
                                                ""));
                            };
                    tenant.addActionListener(
                            e -> {
                                String key =
                                        java.util.Objects.toString(
                                                tenant.getEditor().getItem(), "");
                                url.setText(properties.getProperty(key, ""));
                            });
                    environment.addActionListener(e -> refreshTenants.run());
                    refreshTenants.run();
                    var level =
                            new JComboBox<>(
                                    new String[] {
                                        "Business checks",
                                        "Smoke",
                                        "Sanity",
                                        "E2E",
                                        "Regression",
                                        "Qualification",
                                        "Choose screens / modules"
                                    });
                    if (matrix) {
                        level.setSelectedItem("Regression");
                        level.setEnabled(false);
                        level.setToolTipText(
                                "ريجريشن أولًا ثم باقي التركيبات؛ الحزمة ثابتة لهذا التشغيل");
                    }
                    var xml =
                            new XmlSuitePicker(
                                    catalog,
                                    () ->
                                            ((ActivityType)
                                                            ((Option<?>) activity.getSelectedItem())
                                                                    .value())
                                                    .code());
                    activity.addActionListener(e -> xml.refresh());
                    if (xmlSelection) {
                        catalog.stream()
                                .filter(
                                        entry ->
                                                entry.path()
                                                        .equals("suites/levels/smoke-testng.xml"))
                                .findFirst()
                                .ifPresent(xml::setSelectedItem);
                    }
                    var explanation = new JTextArea(5, 55);
                    explanation.setEditable(false);
                    explanation.setLineWrap(true);
                    explanation.setWrapStyleWord(true);
                    Runnable describe =
                            () -> {
                                if (xml.getSelectedItem() instanceof XmlSuiteCatalog.Entry entry) {
                                    explanation.setText(xml.description());
                                    explanation.setCaretPosition(0);
                                    tax.setEnabled(
                                            !entry.path().equals(XmlSuiteCatalog.INVOICE_REVIEW));
                                } else {
                                    explanation.setText(
                                            "اختر شاشة أو موديولًا أو مستوى تشغيل لعرض محتواه.");
                                    tax.setEnabled(true);
                                }
                            };
                    xml.addActionListener(e -> describe.run());
                    describe.run();
                    if (xmlSelection) {
                        workers.setValue(1);
                    }
                    var display = new JComboBox<>(new String[] {"Visible browsers", "Headless"});
                    var xmlPanel = new JPanel(new java.awt.BorderLayout(0, 6));
                    xmlPanel.add(xml, java.awt.BorderLayout.NORTH);
                    var descriptionScroll = new JScrollPane(explanation);
                    descriptionScroll.setPreferredSize(new java.awt.Dimension(640, 150));
                    xmlPanel.add(descriptionScroll, java.awt.BorderLayout.CENTER);
                    xmlPanel.add(
                            new JLabel(
                                    "اختيار عدة شاشات: استخدم Ctrl. العدد أقصى حد؛ الحالات ذات"
                                            + " الإعدادات المشتركة تعمل متتابعة."),
                            java.awt.BorderLayout.SOUTH);
                    var panel = new JPanel();
                    panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
                    xmlPanel.setVisible(xmlSelection);
                    level.addActionListener(
                            e -> {
                                xmlPanel.setVisible(
                                        xmlSelection
                                                || level.getSelectedItem()
                                                        .equals("Choose screens / modules"));
                                tax.setEnabled(true);
                                panel.revalidate();
                            });
                    List.of(
                                    new JLabel("بيئة التشغيل"),
                                    environment,
                                    new JLabel("التننت — اختار الموجود أو اكتب اسمًا جديدًا"),
                                    tenant,
                                    new JLabel("رابط البرنامج — يمكن تعديله لهذا التشغيل"),
                                    url,
                                    new JLabel(
                                            "اسم المستخدم — اتركه فارغًا لاستخدام الإعدادات"
                                                    + " المحلية"),
                                    username,
                                    new JLabel(
                                            "كلمة المرور — اتركها فارغة لاستخدام الإعدادات"
                                                    + " المحلية"),
                                    password,
                                    new JLabel("أقصى عدد متصفحات متزامنة (1–6)"),
                                    workers,
                                    protection,
                                    new JLabel("النشاط"),
                                    activity,
                                    new JLabel("مستوى الخصم"),
                                    discount,
                                    new JLabel("سياسة الضريبة — VAT 15%"),
                                    tax,
                                    new JLabel("نظام الجرد"),
                                    stock,
                                    additional,
                                    new JLabel("حزمة الاختبارات"),
                                    xmlSelection ? xmlPanel : level,
                                    new JLabel("عرض المتصفح"),
                                    display,
                                    new JLabel(
                                            "يُنشأ فرع جديد بالـAPI لكل تشغيل؛ حالات المجموعة تشترك"
                                                    + " فيه ببيانات مستقلة."),
                                    new JLabel(
                                            "Business checks تغطي العقود المنفذة فقط؛ تفاصيل النطاق"
                                                    + " تُحفظ مع نتيجة التشغيل."))
                            .forEach(
                                    component -> {
                                        component.setMaximumSize(
                                                new java.awt.Dimension(
                                                        Integer.MAX_VALUE,
                                                        component.getPreferredSize().height));
                                        component.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
                                        panel.add(component);
                                        panel.add(Box.createVerticalStrut(6));
                                    });
                    if (!xmlSelection) panel.add(xmlPanel);
                    var start = new JButton("تجهيز الفرع وبدء التشغيل");
                    var cancel = new JButton("إلغاء");
                    var buttons = new JPanel();
                    buttons.add(start);
                    buttons.add(cancel);
                    start.addActionListener(
                            e -> {
                                BusinessRunTarget target = null;
                                try {
                                    boolean selectedXml =
                                            xmlSelection
                                                    || level.getSelectedItem()
                                                            .equals("Choose screens / modules");
                                    String selectedLevel =
                                            selectedXml
                                                    ? "XML:" + xml.selectedPaths()
                                                    : level.getSelectedItem().toString();
                                    if (!xmlSelection
                                            && selectedLevel.equals(
                                                    "XML:" + XmlSuiteCatalog.INVOICE_REVIEW))
                                        throw new IllegalArgumentException(
                                                "مراجعة السياسات الثلاث تُشغل من نافذة ERP - XML"
                                                        + " review المستقلة.");
                                    if (selectedXml
                                            && xml.getSelectedItem()
                                                    instanceof XmlSuiteCatalog.Entry entry
                                            && entry.path().equals(XmlSuiteCatalog.INVOICE_REVIEW)
                                            && ((Option<?>) activity.getSelectedItem()).value()
                                                    != ActivityType.RESTAURANT)
                                        throw new IllegalArgumentException(
                                                "اختر نشاط المطاعم لمراجعة الشاشات الأربع معًا.");
                                    target =
                                            new BusinessRunTarget(
                                                    environment.getSelectedItem().toString(),
                                                    tenant.getEditor().getItem().toString(),
                                                    url.getText(),
                                                    username.getText(),
                                                    password.getPassword());
                                    target.settings();
                                    var request =
                                            new BusinessRunRequest(
                                                    (ActivityType)
                                                            ((Option<?>) activity.getSelectedItem())
                                                                    .value(),
                                                    (DiscountLevel)
                                                            ((Option<?>) discount.getSelectedItem())
                                                                    .value(),
                                                    (TaxPolicy)
                                                            ((Option<?>) tax.getSelectedItem())
                                                                    .value(),
                                                    (StocktakingMethod)
                                                            ((Option<?>) stock.getSelectedItem())
                                                                    .value(),
                                                    additional.isSelected());
                                    result.complete(
                                            new Selection(
                                                    request,
                                                    selectedLevel,
                                                    InteractiveTestLauncher.executionType(
                                                            display.getSelectedItem().toString()),
                                                    target,
                                                    ((Number) workers.getValue()).intValue(),
                                                    protection.isSelected()));
                                    password.setText("");
                                    frame.dispose();
                                } catch (IllegalArgumentException invalid) {
                                    if (target != null) target.clearSecrets();
                                    JOptionPane.showMessageDialog(
                                            frame,
                                            invalid.getMessage(),
                                            "راجع إعدادات التشغيل",
                                            JOptionPane.ERROR_MESSAGE);
                                }
                            });
                    cancel.addActionListener(
                            e -> {
                                password.setText("");
                                result.complete(null);
                                frame.dispose();
                            });
                    frame.addWindowListener(
                            new java.awt.event.WindowAdapter() {
                                @Override
                                public void windowClosed(java.awt.event.WindowEvent event) {
                                    password.setText("");
                                    result.complete(null);
                                }
                            });
                    var content = new JPanel(new java.awt.BorderLayout(0, 12));
                    content.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
                    var scroll = new JScrollPane(panel);
                    scroll.setPreferredSize(
                            new java.awt.Dimension(
                                    720,
                                    Math.min(
                                            780,
                                            java.awt.Toolkit.getDefaultToolkit()
                                                            .getScreenSize()
                                                            .height
                                                    - 180)));
                    scroll.getVerticalScrollBar().setUnitIncrement(18);
                    content.add(scroll, java.awt.BorderLayout.CENTER);
                    content.add(buttons, java.awt.BorderLayout.SOUTH);
                    frame.setContentPane(content);
                    frame.pack();
                    frame.setLocationRelativeTo(null);
                    frame.setVisible(true);
                    frame.toFront();
                });
        return result.get();
    }
}
