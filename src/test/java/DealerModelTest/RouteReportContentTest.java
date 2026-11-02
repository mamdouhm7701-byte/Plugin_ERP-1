/* شرح الملف: حالتان مستقلتان لمحتوى تقرير خطوط السير: بالعنوان وبالمندوب. يطابق العميل والمندوب وتاريخي زيارتين ومبالغ الحركات الصفرية، ويستبعد خط المقارنة بدل الاكتفاء بفتح التقرير. */
package DealerModelTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class RouteReportContentTest extends RouteVisitScenario {
    private RoutePlan source, control;

    private void prepare() {
        if (source == null) {
            source = createRoute("REPORT-FIRST", "2", "2");
            data().beginScenario();
            control = createRoute("REPORT-CONTROL", "2", "2");
        }
    }

    @DataProvider
    public Object[][] filterKinds() {
        return new Object[][] {{"مسمى خط السير"}, {"مندوب"}};
    }

    @Test(dataProvider = "filterKinds")
    public void filteredReportMatchesBothVisitDatesAndZeroMovementAmounts(String filter) {
        prepare();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    "تقرير خطوط السير",
                    "agentItinerariesReport");
            report.choose(filter, filter.equals("مندوب") ? source.agent().name() : source.title());
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, control.title());
            ReportTableAssertions.excludes(cells, control.customer().name());
            ReportTableAssertions.excludes(cells, control.agent().name());
            Assert.assertEquals(
                    cells.stream().filter(c -> c.text().equals(source.customer().name())).count(),
                    2L,
                    "صفا الزيارتين ظاهران دون زيادة أو نقص");
            ReportTableAssertions.labeledText(cells, "بداية من تاريخ :", source.start().toString());
            ReportTableAssertions.labeledText(
                    cells, "إنتهاء في تاريخ :", source.start().plusDays(1).toString());
            ReportTableAssertions.labeledText(cells, "عدد الزيارات  :", "2");
            for (var date : List.of(source.start(), source.start().plusDays(1))) {
                var row =
                        ReportTableAssertions.row(
                                cells,
                                source.customer().name(),
                                "العميل",
                                "تاريخ الزيارة",
                                date.toString());
                ReportTableAssertions.text(cells, row, "المندوب", source.agent().name());
                ReportTableAssertions.text(cells, row, "تاريخ الزيارة", date.toString());
                ReportTableAssertions.text(cells, row, "أخري", source.status().name());
                for (String group : List.of("البيع", "التحصيل", "المرتجع", "الطلبية"))
                    ReportTableAssertions.groupedAmount(cells, row, group, "القيمة", "0");
            }
        }
    }
}
