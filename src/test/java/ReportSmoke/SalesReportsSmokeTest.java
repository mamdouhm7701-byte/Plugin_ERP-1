/* شرح الملف: smoke تقارير المبيعات: كل تقرير يفتح بأبسط فلتر ويرجع بيانات. */
package ReportSmoke;

import java.util.List;

public final class SalesReportsSmokeTest extends ReportSmokeBase {
    @Override
    protected String route() {
        return "sales-reports";
    }

    @Override
    protected String catalogueTitle() {
        return "تقارير المبيعات";
    }

    @Override
    protected List<Report> reports() {
        return List.of(
                report("تقرير المبيعات"),
                report("تقرير المبيعات بتاريخ الاستحقاق"),
                report("تقرير أعمار ديون الفواتير"),
                report("تقرير المبيعات بطرق الدفع"),
                report("تقرير مبيعات وتحصيل المندوبين").button("اجماليات المندوبين"),
                report("تقرير خصومات المطاعم"),
                report("تقرير مبيعات الأصناف"),
                report("تقرير الارباح للفواتير"),
                report("تقرير الارباح للأصناف"),
                report("تقرير الارباح للعملاء"),
                report("تقرير عروض الاسعار المحولة لفاتورة"),
                report("تقرير لاوامر البيع والمنفذ منها"),
                report("تقرير المندوبين"),
                report("تقرير عمولات الاصناف للمندوبين"),
                report("تقرير العمولات الإجمالي للمندوب"),
                report("تقرير استهلاك الدفعة المقدمة"),
                report("تقرير الحجوزات والمنفذ منها"),
                report("تقرير المبيعات بنوع الدفع"),
                report("تقرير حركة مبيعات السيارات"),
                report("تقرير للفواتير المرحلة والفواتير الغير مرحلة للهيئة"));
    }
}
