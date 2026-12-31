/* شرح الملف: smoke تقارير الأصناف: كل تقرير يفتح بأبسط فلتر ويرجع بيانات. */
package ReportSmoke;

import java.util.List;

public final class ItemReportsSmokeTest extends ReportSmokeBase {
    /**
     * A store on Test that holds items, some below their minimum limit. Replace it when the Test
     * data is reset; {@code Invoice.ItemThresholdReportContentTest} creates a new one.
     */
    private static final String SEEDED_STORE = "QA-SL-store-1-a872d1ca";

    @Override
    protected String route() {
        return "items-reports";
    }

    @Override
    protected String catalogueTitle() {
        return "تقارير الأصناف";
    }

    @Override
    protected List<Report> reports() {
        return List.of(
                report("تقرير اجمالي سعر الصنف"),
                report("تقرير الحد الأدني للأصناف", "المخزن").option(SEEDED_STORE),
                report("تقرير الأصناف التي تعدت الحد الأدني", "المخزن").option(SEEDED_STORE),
                report("تقرير اجمالي الحركات علي الأصناف"),
                report("تقرير حركة الأصناف تفصيلي"),
                report("تقرير التحويلات المخزنية"),
                new Report("تقرير باركود الأصناف", "المخزن", false)
                        .option(SEEDED_STORE)
                        .addingFirstItem(),
                report("تقرير رصيد المخزن"),
                report("تقرير تقييم المخزن"),
                report("تقرير اذن الاستلام"),
                report("تقرير اجمالي ارصدة الأصناف بالمخزن"),
                report("تقرير جهات الصرف"),
                new Report("تقرير QR كود الطاولات", "رقم الطاولة", false),
                report("تقرير الجرد").button("تقرير العجز والفائض"),
                report("تقرير تسوية التوالف"),
                report("تقرير ركود الاصناف"),
                report("تقرير الاصناف"));
    }
}
