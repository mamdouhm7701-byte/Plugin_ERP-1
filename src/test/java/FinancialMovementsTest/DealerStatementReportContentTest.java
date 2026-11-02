/* شرح الملف: أربع حالات مستقلة لكشف حساب العميل والمورد، تفصيليًا وإجماليًا. تحفظ سندًا معلومًا وتستبعد سند متعامل آخر، ثم تطابق كود الحركة وتاريخها وملاحظاتها والمدين والدائن والرصيد والإجماليات. تنظف بيانات التجربة فقط بعد المجموعة. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class DealerStatementReportContentTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;

    protected FinancialMovementKind kind() {
        return selected;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    @DataProvider
    public Object[][] statementReports() {
        return new Object[][] {
            {false, "تفصيلي"}, {false, "إجمالي"}, {true, "تفصيلي"}, {true, "إجمالي"}
        };
    }

    @Test(dataProvider = "statementReports")
    public void savedMovementMatchesDealerStatementAndExcludesOtherDealer(
            boolean supplier, String button) {
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        Allure.parameter("المتعامل", supplier ? "المورد" : "العميل");
        Allure.parameter("طريقة العرض", button);
        prepare(false);
        fill("100.25", false, false);
        var movement = persist(false, "100.25");
        var saved = data.read(movement);
        String code = saved.get("code").toString();
        String date = saved.get("transactionDate").toString().substring(0, 10);
        var target = party;
        String partyCode = data.read(target).get("code").toString();
        String notes = expectedNotes;
        data.beginScenario();
        marker = "QA-FM-" + UUID.randomUUID().toString().substring(0, 12);
        expectedNotes = marker;
        prepare(false);
        fill("40", false, false);
        persist(false, "40");
        String excludedParty = party.name(), excludedNotes = expectedNotes;
        Allure.step(
                "حفظ سند 100.25 للمتعامل المطلوب وسند 40 لمتعامل آخر، ثم مراجعة كشف الأول وحده");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير كشف حساب الموردين" : "تقرير كشف حساب العملاء",
                    supplier ? "supplierAccountStatement" : "customerAccountStatement");
            report.choose(supplier ? "المورد" : "العميل", target.name());
            report.show(button);
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(
                    Objects.toString(filters.get("dealerId"), ""),
                    target.id().toString(),
                    "طلب كشف الحساب يخص المتعامل الظاهر في الفلتر");
            var cells = report.allPages(10);
            ReportTableAssertions.excludes(cells, excludedParty);
            ReportTableAssertions.excludes(cells, excludedNotes);
            boolean detail = "تفصيلي".equals(button);
            Cell row;
            if (detail) {
                row = ReportTableAssertions.row(cells, notes, "الملاحظات");
                ReportTableAssertions.text(cells, row, "كود الحركة", code);
                ReportTableAssertions.text(cells, row, "تاريخ الحركة", date);
                ReportTableAssertions.text(
                        cells, row, "نوع الحركة", supplier ? "إيصال دفع" : "إيصال استلام");
                ReportTableAssertions.labeledText(
                        cells, supplier ? "المورد" : "العميل", partyCode + " - " + target.name());
                for (String total : List.of("الإجمالى", "إجمالي الفترة"))
                    totals(cells, total, supplier);
            } else {
                row =
                        ReportTableAssertions.row(
                                cells, target.name(), supplier ? "إسم المورد" : "إسم العميل");
                ReportTableAssertions.text(
                        cells, row, supplier ? "رقم المورد" : "رقم العميل", partyCode);
                ReportTableAssertions.amount(cells, row, "الرصيد السابق", "0");
                ReportTableAssertions.total(cells, "الاجمالي", "الرصيد السابق", "0");
                totals(cells, "الاجمالي", supplier);
            }
            amounts(cells, row, supplier);
        }
    }

    private void amounts(List<Cell> cells, Cell row, boolean supplier) {
        ReportTableAssertions.amount(cells, row, "مدين", supplier ? "100.25" : "0");
        ReportTableAssertions.amount(cells, row, "دائن", supplier ? "0" : "100.25");
        ReportTableAssertions.amount(cells, row, "الرصيد", supplier ? "100.25" : "-100.25");
    }

    private void totals(List<Cell> cells, String label, boolean supplier) {
        ReportTableAssertions.total(cells, label, "مدين", supplier ? "100.25" : "0");
        ReportTableAssertions.total(cells, label, "دائن", supplier ? "0" : "100.25");
        ReportTableAssertions.total(cells, label, "الرصيد", supplier ? "100.25" : "-100.25");
    }
}
