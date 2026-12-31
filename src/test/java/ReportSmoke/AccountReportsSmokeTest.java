/* شرح الملف: smoke تقارير الحسابات: كل تقرير يفتح بأبسط فلتر ويرجع بيانات. */
package ReportSmoke;

import java.util.List;

public final class AccountReportsSmokeTest extends ReportSmokeBase {
    @Override
    protected String route() {
        return "accounts-reports";
    }

    @Override
    protected String catalogueTitle() {
        return "تقارير الحسابات";
    }

    @Override
    protected List<Report> reports() {
        return List.of(
                report("تقرير الضرائب"),
                report("تقرير كشف حساب الأستاذ", "اسم الحساب").option("المبيعات"),
                report("تقرير كشف حساب الاستاذ بالرئيسي", "اسم الحساب").option("QA-SL-"),
                report("تقرير حساب الخزن", "خزينة"),
                report("تقرير حساب البنوك", "البنك"),
                report("تقرير ميزان المراجعة"),
                report("تقرير مراكز التكلفة", "تجميع علي"),
                report("تقرير حركة الايرادات"),
                report("تقرير حركة المصروفات"),
                report("تقرير التحويلات والتسويات"),
                report("تقرير قائمة الدخل"),
                report("تقرير الميزانية العمومية"),
                report("تقرير القيود اليومية"));
    }
}
