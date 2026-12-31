/* شرح الملف: smoke تقارير العملاء: كل تقرير يفتح بأبسط فلتر ويرجع بيانات. */
package ReportSmoke;

import java.util.List;

public final class CustomerReportsSmokeTest extends ReportSmokeBase {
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
                report("تقرير كشف حساب العملاء", "العميل").button("تفصيلي"),
                report("تقرير أعمار ديون العملاء", "العميل").option("QA-SL"),
                report("العملاء اللذين تعدو الحد الإئتماني"),
                report("تقرير سند قبض عميل"),
                report("تقرير سندات القبض المخصصة"),
                report("تقرير المبيعات المخصصة"),
                report("كشف حساب نقاط ولاء"),
                report("بيانات العملاء المضافة بفاتورة نقاط بيع"),
                report("تقرير ركود العملاء"),
                report("تقرير كشف حساب العملاء تفصيلي بالاصناف", "العميل").button("تفصيلي"),
                report("تقرير خطوط السير"),
                report("تقرير مبيعات العملاء بالشهور"));
    }
}
