/* شرح الملف: يعرض البيئة والبيزنس والمتصفحات في مجموعات واضحة، ويترك بيانات الدخول المحلية خارج طلب GitHub. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import Plugin_ERP.Util.PropertyReader;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import javax.swing.*;
import javax.swing.event.*;

final class DesktopRunForm extends DesktopColumnPanel {
    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    private final JComboBox<String> environment = new JComboBox<>(new String[] {"Cloud", "Test"}),
            tenant = new JComboBox<>();
    private final JTextField url = new JTextField(), username = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JComboBox<String> activity =
            new JComboBox<>(new String[] {"عام", "مطاعم", "مقاولات", "خرسانة", "معرض سيارات"});
    private final JComboBox<String> discount =
            new JComboBox<>(new String[] {"على الحركة", "على الأصناف"});
    private final JComboBox<String> tax =
            new JComboBox<>(new String[] {"على الصافي", "على الأصناف", "السعر شامل الضريبة"});
    private final JComboBox<String> stock = new JComboBox<>(new String[] {"دوري", "مستمر"});
    private final JComboBox<String>
            directSales = new JComboBox<>(new String[] {"مباشر", "غير مباشر"}),
            directPurchases = new JComboBox<>(new String[] {"مباشر", "غير مباشر"});
    private final JComboBox<String> costPolicy =
            new JComboBox<>(new String[] {"متوسط التكلفة", "آخر سعر شراء"});
    private final JCheckBox additional = new JCheckBox("تفعيل الضريبة الإضافية للمطاعم"),
            headless = new JCheckBox("بدون إظهار المتصفحات", true),
            protection = new JCheckBox("ضبط العدد حسب موارد جهازي", true);
    private final JSpinner workers = new JSpinner(new SpinnerNumberModel(3, 1, 6, 1));
    private final JPanel credentials = DesktopTheme.transparent(new GridLayout(0, 2, 14, 12));
    private final JButton advanced = DesktopTheme.button("بيانات الدخول والرابط  +", false);
    private final JLabel browserHint =
            DesktopTheme.label("من ١ إلى ٦ متصفحات على جهازك", 12, DesktopTheme.MUTED, false);
    private Runnable changed = () -> {};
    private boolean remote, invoiceMatrix;
    private int activityBeforeMatrix;
    private int localWorkers = 3, remoteWorkers = 3;

    DesktopRunForm() {
        super();
        setOpaque(false);
        setAlignmentX(Component.RIGHT_ALIGNMENT);
        tenant.setEditable(true);
        var connection = DesktopTheme.card("بيئة التشغيل", "02");
        var target = DesktopTheme.transparent(new GridLayout(1, 3, 14, 0));
        target.add(DesktopTheme.field("البيئة", environment));
        target.add(DesktopTheme.field("التننت", tenant));
        target.add(DesktopTheme.field("نوع النشاط", activity));
        connection.add(target, BorderLayout.CENTER);
        add(connection);
        add(Box.createVerticalStrut(14));
        var business = DesktopTheme.card("قواعد البيزنس", "03");
        var policies = DesktopTheme.transparent(new GridLayout(0, 3, 14, 12));
        policies.add(DesktopTheme.field("سياسة الضريبة", tax));
        policies.add(DesktopTheme.field("مكان الخصم", discount));
        policies.add(DesktopTheme.field("نظام الجرد", stock));
        policies.add(DesktopTheme.field("طريقة التكلفة", costPolicy));
        policies.add(DesktopTheme.field("المبيعات — ثابت طوال الرن", directSales));
        policies.add(DesktopTheme.field("المشتريات — ثابت طوال الرن", directPurchases));
        business.add(policies, BorderLayout.CENTER);
        DesktopTheme.input(additional);
        business.add(additional, BorderLayout.SOUTH);
        additional.setVisible(false);
        add(business);
        add(Box.createVerticalStrut(14));
        var execution = DesktopTheme.card("طريقة التشغيل", "04");
        var controls = DesktopTheme.transparent(new BorderLayout(16, 0));
        var count = DesktopTheme.transparent(new BorderLayout(0, 5));
        count.add(DesktopTheme.field("عدد المتصفحات", workers), BorderLayout.CENTER);
        count.add(browserHint, BorderLayout.SOUTH);
        controls.add(count, BorderLayout.LINE_START);
        var checks = DesktopTheme.transparent(new GridLayout(0, 1));
        DesktopTheme.input(headless);
        DesktopTheme.input(protection);
        checks.add(headless);
        checks.add(protection);
        controls.add(checks, BorderLayout.CENTER);
        execution.add(controls, BorderLayout.CENTER);
        add(execution);
        add(Box.createVerticalStrut(14));
        credentials.add(DesktopTheme.field("رابط البرنامج", url));
        credentials.add(DesktopTheme.field("اسم المستخدم — المحفوظ لو فاضي", username));
        credentials.add(DesktopTheme.field("كلمة السر — المحفوظة لو فاضية", password));
        credentials.setVisible(false);
        var more = DesktopTheme.transparent(new BorderLayout(0, 12));
        more.add(advanced, BorderLayout.NORTH);
        more.add(credentials, BorderLayout.CENTER);
        add(more);
        advanced.addActionListener(
                event -> {
                    credentials.setVisible(!credentials.isVisible());
                    advanced.setText(
                            credentials.isVisible()
                                    ? "إخفاء بيانات الدخول  −"
                                    : "بيانات الدخول والرابط  +");
                    revalidate();
                });
        environment.addActionListener(event -> refreshTenants());
        tenant.addActionListener(
                event -> {
                    refreshUrl();
                    changed.run();
                });
        activity.addActionListener(
                event -> {
                    boolean restaurant = activity.getSelectedIndex() == 1;
                    additional.setVisible(restaurant);
                    if (!restaurant) additional.setSelected(false);
                    revalidate();
                    changed.run();
                });
        for (var combo :
                new JComboBox[] {
                    environment, discount, tax, stock, directSales, directPurchases, costPolicy
                }) combo.addActionListener(event -> changed.run());
        for (var box : List.of(additional, headless, protection))
            box.addActionListener(event -> changed.run());
        workers.addChangeListener(event -> changed.run());
        if (tenant.getEditor().getEditorComponent() instanceof JTextField text)
            text.getDocument()
                    .addDocumentListener(
                            new DocumentListener() {
                                public void insertUpdate(DocumentEvent e) {
                                    changed.run();
                                }

                                public void removeUpdate(DocumentEvent e) {
                                    changed.run();
                                }

                                public void changedUpdate(DocumentEvent e) {
                                    changed.run();
                                }
                            });
        environment.setSelectedItem(PropertyReader.getProperty("Environment"));
        refreshTenants();
        String configured = PropertyReader.getProperty("Tenant");
        if ("Cloud".equals(environment.getSelectedItem()) && configured != null)
            tenant.setSelectedItem(configured);
        refreshUrl();
    }

    void onChange(Runnable callback) {
        changed = callback;
    }

    private void refreshTenants() {
        tenant.setModel(
                new DefaultComboBoxModel<>(
                        BusinessRunTarget.tenants(
                                        PropertyReader.loadProperties(),
                                        (String) environment.getSelectedItem())
                                .toArray(String[]::new)));
        refreshUrl();
    }

    private void refreshUrl() {
        Object value = tenant.getSelectedItem();
        String key =
                "Test".equals(environment.getSelectedItem()) ? "TestURL" : String.valueOf(value);
        if (value != null
                && "Test".equals(environment.getSelectedItem())
                && value.toString().endsWith("TestURL")) key = value.toString();
        url.setText(Objects.toString(PropertyReader.getProperty(key), ""));
    }

    void remote(boolean selected) {
        if (remote == selected) return;
        if (remote) remoteWorkers = (Integer) workers.getValue();
        else localWorkers = (Integer) workers.getValue();
        remote = selected;
        workers.setModel(
                new SpinnerNumberModel(
                        remote ? remoteWorkers : localWorkers, remote ? 3 : 1, 6, 1));
        headless.setVisible(!remote);
        protection.setVisible(!remote);
        advanced.setVisible(!remote);
        credentials.setVisible(false);
        browserHint.setText(
                remote ? "من ٣ إلى ٦ — هيدلس على GitHub" : "من ١ إلى ٦ متصفحات على جهازك");
        advanced.setText("بيانات الدخول والرابط  +");
        revalidate();
        changed.run();
    }

    void invoiceMatrix(boolean selected) {
        if (invoiceMatrix == selected) return;
        invoiceMatrix = selected;
        if (selected) activityBeforeMatrix = activity.getSelectedIndex();
        activity.setEnabled(!selected);
        tax.setEnabled(!selected);
        discount.setEnabled(!selected);
        activity.setSelectedIndex(selected ? 1 : activityBeforeMatrix);
    }

    DesktopRunDraft draft() {
        return new DesktopRunDraft(
                new BusinessRunRequest(
                        ActivityType.values()[activity.getSelectedIndex()],
                        DiscountLevel.values()[discount.getSelectedIndex()],
                        TaxPolicy.values()[tax.getSelectedIndex()],
                        StocktakingMethod.values()[stock.getSelectedIndex()],
                        additional.isSelected(),
                        directSales.getSelectedIndex() == 0,
                        directPurchases.getSelectedIndex() == 0,
                        costPolicy.getSelectedIndex() == 0 ? "PricesAverage" : "LastPrice"),
                (String) environment.getSelectedItem(),
                Objects.toString(tenant.getEditor().getItem(), ""),
                (Integer) workers.getValue(),
                headless.isSelected(),
                protection.isSelected());
    }

    BusinessRunDialog.Selection selection(String suitePath) {
        var draft = draft();
        char[] secret = password.getPassword();
        BusinessRunTarget target;
        try {
            target =
                    new BusinessRunTarget(
                            draft.environment(),
                            draft.tenant(),
                            url.getText(),
                            username.getText(),
                            secret);
        } finally {
            Arrays.fill(secret, '\0');
        }
        try {
            target.settings();
            return new BusinessRunDialog.Selection(
                    draft.business(),
                    "XML:" + suitePath,
                    draft.headless() ? "LocalHeadless" : "Local",
                    target,
                    draft.workers(),
                    draft.resourceProtection());
        } catch (RuntimeException failure) {
            target.clearSecrets();
            throw failure;
        }
    }

    String businessSummary() {
        return invoiceMatrix
                ? "مطاعم · سياسات الضريبة الثلاث"
                : activity.getSelectedItem() + " · " + tax.getSelectedItem();
    }

    String policySummary() {
        return (invoiceMatrix ? "خصم الحركة والأصناف" : "خصم " + discount.getSelectedItem())
                + " · جرد "
                + stock.getSelectedItem()
                + " · المبيعات "
                + directSales.getSelectedItem()
                + " · المشتريات "
                + directPurchases.getSelectedItem()
                + " · "
                + costPolicy.getSelectedItem();
    }

    void clearPassword() {
        password.setText("");
    }

    void orientValues() {
        for (var field : new JComponent[] {url, username, password, tenant, environment})
            field.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
    }

    void preview() {
        environment.setSelectedItem("Cloud");
        tenant.setSelectedItem("Demo");
        url.setText("https://example.invalid");
        username.setText("");
        password.setText("");
    }
}
