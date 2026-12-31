/* شرح الملف: smoke تقارير الموردين: كل تقرير يفتح بأبسط فلتر ويرجع بيانات. */
package ReportSmoke;

import java.util.List;

public final class SupplierReportsSmokeTest extends ReportSmokeBase {
    @Override
    protected String route() {
        return "customers-and-suppliers";
    }

    @Override
    protected String catalogueTitle() {
        return "تقارير العملاء والموردين";
    }

    @Override
    protected List<Report> reports() {
        return List.of(
                report("تقرير كشف حساب الموردين", "المورد").button("تفصيلي"),
                report("تقرير أعمار ديون الموردين", "المورد").option("QA-PU"),
                report("تقرير سند صرف مورد"),
                report("تقرير سندات الصرف المخصصة"),
                report("تقرير المشتريات المخصصة"));
    }
}
