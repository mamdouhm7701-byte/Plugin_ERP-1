/* شرح الملف: ست حالات مستقلة لمراجعة بيانات تقارير القبض والصرف والمصروفات والإيرادات، مع سند مقارنة خارج الفلتر. يطابق كود السند وتاريخه وملاحظاته ووسيلة دفعه وقيمته وإجماليات التقرير حسب الأعمدة الفعلية. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;

import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class FinancialReportContentTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;

    protected FinancialMovementKind kind() {
        return selected;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    enum Report {
        RECEIPT(
                FinancialMovementKind.RECEIPT,
                "تقرير سند قبض عميل",
                "collectionTransactionsReport",
                "العميل",
                "استعراض"),
        PAYMENT(
                FinancialMovementKind.PAYMENT,
                "تقرير سند صرف مورد",
                "paymentTransactionsReport",
                "المورد",
                "استعراض"),
        EXPENSE_DETAIL(
                FinancialMovementKind.EXPENSE,
                "تقرير حركة المصروفات",
                "expensesReport",
                "أنواع المصروفات",
                "استعراض تفصيلي"),
        EXPENSE_TOTAL(
                FinancialMovementKind.EXPENSE,
                "تقرير حركة المصروفات",
                "expensesReport",
                "أنواع المصروفات",
                "استعراض اجمالي"),
        INCOME_DETAIL(
                FinancialMovementKind.INCOME,
                "تقرير حركة الايرادات",
                "incomesReport",
                "أنواع الإيرادات",
                "استعراض تفصيلي"),
        INCOME_TOTAL(
                FinancialMovementKind.INCOME,
                "تقرير حركة الايرادات",
                "incomesReport",
                "أنواع الإيرادات",
                "استعراض اجمالي");
        final FinancialMovementKind movement;
        final String title, key, filter, button;

        Report(
                FinancialMovementKind movement,
                String title,
                String key,
                String filter,
                String button) {
            this.movement = movement;
            this.title = title;
            this.key = key;
            this.filter = filter;
            this.button = button;
        }

        boolean dealer() {
            return movement == FinancialMovementKind.RECEIPT
                    || movement == FinancialMovementKind.PAYMENT;
        }

        public String toString() {
            return title + " — " + button;
        }
    }

    @DataProvider
    public Object[][] financialReports() {
        return Arrays.stream(Report.values()).map(r -> new Object[] {r}).toArray(Object[][]::new);
    }

    @Test(dataProvider = "financialReports")
    public void filteredFinancialReportMatchesSavedMovementAndExcludesControl(Report reportKind) {
        selected = reportKind.movement;
        Allure.parameter("التقرير", reportKind.toString());
        prepare(false);
        fill("100.25", false, false);
        var record = persist(false, "100.25");
        var saved = data.read(record);
        String code = saved.get("code").toString();
        String date = saved.get("transactionDate").toString().substring(0, 10);
        String partyName = party.name(), notes = expectedNotes, paymentName = data.payment().name();
        String partyCode = reportKind.dealer() ? data.read(party).get("code").toString() : null;
        data.beginScenario();
        marker = "QA-FM-" + UUID.randomUUID().toString().substring(0, 12);
        expectedNotes = marker;
        prepare(false);
        fill("40", false, false);
        persist(false, "40");
        String excludedParty = party.name(), excludedNotes = expectedNotes;
        Allure.step(
                "عرض سند بقيمة 100.25 واستبعاد سند المقارنة بقيمة 40 باستخدام فلتر المتعامل أو نوع"
                        + " الحركة");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    reportKind.dealer() ? "customers-and-suppliers" : "accounts-reports",
                    reportKind.dealer() ? "تقارير العملاء والموردين" : "تقارير الحسابات",
                    reportKind.title,
                    reportKind.key);
            report.choose(reportKind.filter, partyName);
            report.show(reportKind.button);
            var cells = report.cells();
            var request = report.requestedFilters();
            if (reportKind == Report.RECEIPT
                    && request.get("filters") instanceof Map<?, ?> filters
                    && filters.containsKey("dealerId")
                    && filters.get("dealerId") == null
                    && cells.stream().anyMatch(cell -> cell.text().contains(excludedParty))) {
                throw new AssertionError(
                        "تقرير سند القبض تجاهل العميل الظاهر في الفلتر وأرسل dealerId=null ثم عرض"
                                + " عميل المقارنة");
            }
            ReportTableAssertions.excludes(cells, excludedParty);
            ReportTableAssertions.excludes(cells, excludedNotes);
            if (reportKind.dealer()) {
                boolean receipt = reportKind == Report.RECEIPT;
                ReportTableAssertions.labeledText(
                        cells, receipt ? "اسم العميل" : "اسم المورد", partyName);
                ReportTableAssertions.labeledText(
                        cells, receipt ? "كود العميل" : "كود المورد", partyCode);
            }
            boolean expense = selected == FinancialMovementKind.EXPENSE;
            String valueHeading = expense ? "القيمة بعد الضريبة" : "القيمة";
            boolean total = reportKind == Report.EXPENSE_TOTAL || reportKind == Report.INCOME_TOTAL;
            var row =
                    total
                            ? ReportTableAssertions.row(
                                    cells, partyName, expense ? "اسم المصروف" : "اسم الايراد")
                            : ReportTableAssertions.row(
                                    cells, notes, reportKind.dealer() ? "الملاحظات" : "ملاحظات");
            ReportTableAssertions.amount(cells, row, valueHeading, "100.25");
            ReportTableAssertions.total(cells, "الاجمالي العام", valueHeading, "100.25");
            if (expense) {
                ReportTableAssertions.amount(cells, row, "القيمة قبل الضريبة", "100.25");
                ReportTableAssertions.amount(cells, row, "الضريبة", "0");
                ReportTableAssertions.total(cells, "الاجمالي العام", "الضريبة", "0");
            }
            if (!total) {
                if (reportKind.dealer()) {
                    ReportTableAssertions.text(
                            cells,
                            row,
                            "نوع الحركة",
                            reportKind == Report.RECEIPT ? "ايصال استلام" : "ايصال دفع");
                }
                String anchor = reportKind.dealer() ? "الملاحظات" : "ملاحظات";
                Assert.assertEquals(
                        ReportTableAssertions.column(cells, row, "نوع الدفع", anchor),
                        paymentName,
                        "وسيلة دفع السند في صف التقرير");
                ReportTableAssertions.text(cells, row, "تاريخ الحركة", date);
                ReportTableAssertions.text(
                        cells, row, reportKind.dealer() ? "كود الحركة" : "رقم الحركة", code);
            }
        }
    }
}
