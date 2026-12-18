/* شرح الملف: يكمل سجل شاشات التقرير لحالات التغطية المستقلة بعد امتلاء السجل الأصلي. */
package Plugin_ERP.Util.Allur;

import Plugin_ERP.Util.Allur.ScenarioReportCatalog.Entry;
import java.util.Map;

final class ScenarioScreenRegistryCoverage {
    private ScenarioScreenRegistryCoverage() {}

    static final Map<String, Entry> SCREENS =
            Map.ofEntries(
                    Map.entry(
                            "CoverageTest.UsersAndAgentsDashboardContentTest",
                            new Entry("الإعدادات والصلاحيات", "إحصائيات المستخدمين")),
                    Map.entry(
                            "Invoice.BranchesDashboardContentTest",
                            new Entry("المبيعات", "إحصائيات الفروع")),
                    Map.entry(
                            "Invoice.ConcreteDashboardContentTest",
                            new Entry("المبيعات", "إحصائيات الخرسانة")),
                    Map.entry(
                            "Invoice.ConcreteDashboardQuantityTest",
                            new Entry("المبيعات", "إحصائيات الخرسانة")),
                    Map.entry(
                            "Invoice.ConcreteBlockSystemTest",
                            new Entry("المبيعات", "تفعيل نظام بلوك")),
                    Map.entry(
                            "Invoice.SalesDashboardReturnContentTest",
                            new Entry("المبيعات", "إحصائيات المبيعات")),
                    Map.entry(
                            "Purches.PurchaseDashboardReturnContentTest",
                            new Entry("المشتريات", "إحصائيات المشتريات")),
                    Map.entry(
                            "StoreTest.TransferAcceptanceDecisionTest",
                            new Entry("المخازن", "موافقات التحويلات المخزنية")),
                    Map.entry(
                            "StoreTest.TransferAcceptanceCoverageTest",
                            new Entry("المخازن", "موافقات التحويلات المخزنية")),
                    Map.entry(
                            "CoverageTest.CarTypesCoverageTest",
                            new Entry("اختبارات النشاط", "أنواع السيارات")),
                    Map.entry(
                            "CoverageTest.CarTypesListValuesTest",
                            new Entry("اختبارات النشاط", "أنواع السيارات")),
                    Map.entry(
                            "CoverageTest.TaxTypesCoverageTest",
                            new Entry("اختبارات النشاط", "الضرائب")),
                    Map.entry(
                            "CoverageTest.TaxTypesListValuesTest",
                            new Entry("اختبارات النشاط", "الضرائب")),
                    Map.entry(
                            "CoverageTest.CarShowroomDocumentColumnsTest",
                            new Entry("اختبارات النشاط", "مستندات معرض السيارات")),
                    Map.entry(
                            "CoverageTest.CarShowroomCatalogueTest",
                            new Entry("اختبارات النشاط", "قائمة وتقارير معرض السيارات")),
                    Map.entry(
                            "Invoice.CarShowroomReportContentTest",
                            new Entry("اختبارات النشاط", "تقارير مشتريات وأرصدة السيارات")),
                    Map.entry(
                            "SpecialSalesTest.RestaurantAdditionalTaxReportContentTest",
                            new Entry("المطاعم", "تقرير ضريبة التبغ")),
                    Map.entry(
                            "CoverageTest.CarColorsBusinessTest",
                            new Entry("اختبارات النشاط", "ألوان السيارات")));
}
