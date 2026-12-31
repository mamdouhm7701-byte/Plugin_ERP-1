/* شرح الملف: smoke تقارير المشتريات: كل تقرير يفتح بأبسط فلتر ويرجع بيانات. */
package ReportSmoke;

import java.util.List;

public final class PurchaseReportsSmokeTest extends ReportSmokeBase {
    @Override
    protected String route() {
        return "purchase-reports";
    }

    @Override
    protected String catalogueTitle() {
        return "تقارير المشتريات";
    }

    @Override
    protected List<Report> reports() {
        return List.of(
                report("تقرير المشتريات"),
                report("تقرير المشتريات بطرق الدفع"),
                report("تقرير مشتريات الأصناف", "نوع الحركة"),
                report("تقرير مشتريات الموردين"));
    }
}
