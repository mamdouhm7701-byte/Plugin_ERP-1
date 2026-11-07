/* شرح الملف: يوضح أن مراجعة الفواتير تغطي السياسات كلها، ويمنع خلطها بملفات أخرى أو تشغيلها على نشاط لا يحتوي على المطعم. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType;
import javax.swing.JComboBox;

final class InvoiceReviewChoice {
    private InvoiceReviewChoice() {}

    static void configure(
            String path, JComboBox<?> activity, JComboBox<?> discount, JComboBox<?> tax) {
        boolean both = path.equals(XmlSuiteCatalog.SALES_POLICY_REVIEW);
        boolean matrix = both || path.equals(XmlSuiteCatalog.INVOICE_REVIEW);
        tax.setEnabled(!matrix);
        discount.setEnabled(!both);
        activity.setEnabled(!both);
        if (both && activity.getSelectedIndex() != 1) activity.setSelectedIndex(1);
        tax.setToolTipText(matrix ? "التشغيل يراجع سياسات الضريبة الثلاث تلقائيًا" : null);
        discount.setToolTipText(both ? "التشغيل يراجع خصم الحركة وخصم الأصناف تلقائيًا" : null);
    }

    static void validate(boolean xmlSelection, String selectedLevel, ActivityType activity) {
        if (XmlSuiteCatalog.SALES_POLICY_REVIEW.equals(System.getProperty("xml.review.default"))
                && !selectedLevel.equals("XML:" + XmlSuiteCatalog.SALES_POLICY_REVIEW))
            throw new IllegalArgumentException(
                    "هذا المدخل مخصص لمراجعة فواتير المبيعات ونقاط البيع والمطعم فقط.");
        var paths = selectedLevel.replaceFirst("^XML:", "").split("\\|");
        boolean matrix =
                java.util.Arrays.stream(paths)
                        .anyMatch(
                                path ->
                                        path.equals(XmlSuiteCatalog.INVOICE_REVIEW)
                                                || path.equals(
                                                        XmlSuiteCatalog.SALES_POLICY_REVIEW));
        if (!matrix) return;
        if (!xmlSelection || paths.length != 1)
            throw new IllegalArgumentException(
                    "مراجعة السياسات تحتاج ملفًا واحدًا من ERP - XML review أو تشغيل ملف مصفوفة الفواتير مباشرة.");
        if (activity != ActivityType.RESTAURANT)
            throw new IllegalArgumentException("اختر نشاط المطاعم لمراجعة الشاشات معًا.");
    }
}
