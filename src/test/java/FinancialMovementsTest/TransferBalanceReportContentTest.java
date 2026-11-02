/* شرح الملف: ثلاث حالات لمطابقة تحويل100 من خزنة إلى بنك مع تقارير الخزنة والبنك والتحويلات. تراجع كل أعمدة الصف والمدين والدائن والرصيد والإجماليات، وتستبعد تحويل40 بين طرفين آخرين. تستخدم بيانات قراءة مشتركة وتنظفها بعد المجموعة. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import TestSupport.ReportTableAssertions;

import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.*;

public final class TransferBalanceReportContentTest extends FinancialScenarioTest {
    protected FinancialMovementKind kind() {
        return FinancialMovementKind.TRANSFER;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    private record Source(
            FinancialTestData.Record safe,
            FinancialTestData.Record bank,
            String code,
            String notes,
            String date) {}

    private Source source, control;

    private Source create(String amount) {
        fromType = "Safe";
        toType = "Bank";
        prepare(false);
        fill(amount, false, false);
        var saved = persist(false, amount);
        return new Source(
                data.party("Safe", 1),
                data.party("Bank", 2),
                data.read(saved).get("code").toString(),
                expectedNotes,
                LocalDate.now().toString());
    }

    private void prepareReports() {
        if (source == null) {
            source = create("100");
            data.beginScenario();
            marker = "QA-FM-" + UUID.randomUUID().toString().substring(0, 12);
            expectedNotes = marker;
            control = create("40");
        }
    }

    private void excludeControl(List<Cell> cells) {
        ReportTableAssertions.excludes(cells, control.safe().name());
        ReportTableAssertions.excludes(cells, control.bank().name());
        ReportTableAssertions.excludes(cells, control.notes());
    }

    @Test
    public void safeReportMatchesOutgoingCreditNegativeBalanceAndTotals() {
        reviewBalance(false);
    }

    @Test
    public void bankReportMatchesIncomingDebitPositiveBalanceAndTotals() {
        reviewBalance(true);
    }

    private void reviewBalance(boolean bank) {
        prepareReports();
        String name = bank ? source.bank().name() : source.safe().name();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "accounts-reports",
                    "تقارير الحسابات",
                    bank ? "تقرير حساب البنوك" : "تقرير حساب الخزن",
                    bank ? "bankBalanceReport" : "safeBalanceReport");
            report.choose(bank ? "البنك" : "خزينة", name);
            report.show("استعراض");
            var cells = report.cells();
            excludeControl(cells);
            ReportTableAssertions.labeledText(cells, bank ? "البنك" : "خزنة", name);
            ReportTableAssertions.labeledText(cells, "الرصيد السابق", "0.00");
            var row =
                    ReportTableAssertions.row(
                            cells, source.code(), "كود الحركة", "ملاحظات", source.notes());
            ReportTableAssertions.text(cells, row, "نوع الحركة", "تسويات وتحويلات");
            ReportTableAssertions.text(cells, row, "طرف الحركة", name);
            ReportTableAssertions.text(cells, row, "تاريخ الحركة", source.date());
            ReportTableAssertions.text(cells, row, "ملاحظات", source.notes());
            for (var column :
                    Map.of(
                                    "مدين",
                                    bank ? "100" : "0",
                                    "دائن",
                                    bank ? "0" : "100",
                                    "الرصيد",
                                    bank ? "100" : "-100")
                            .entrySet()) {
                ReportTableAssertions.amount(cells, row, column.getKey(), column.getValue());
                ReportTableAssertions.total(cells, "الاجمالي", column.getKey(), column.getValue());
            }
        }
    }

    @Test
    public void transferCodeFilterMatchesBothPartyTypesDateNotesAndValue() {
        prepareReports();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "accounts-reports",
                    "تقارير الحسابات",
                    "تقرير التحويلات والتسويات",
                    "transfersAndSettlementsReport");
            report.code(source.code());
            report.show("استعراض");
            var cells = report.cells();
            excludeControl(cells);
            var row =
                    ReportTableAssertions.row(
                            cells, source.code(), "الكود", "الملاحظات", source.notes());
            ReportTableAssertions.text(cells, row, "التاريخ", source.date());
            ReportTableAssertions.text(cells, row, "الملاحظات", source.notes());
            ReportTableAssertions.text(cells, row, "من", source.safe().name());
            ReportTableAssertions.text(cells, row, "الى", source.bank().name());
            ReportTableAssertions.textLeftOf(cells, row, "نوع الحركة", "من", "خزنة");
            ReportTableAssertions.textLeftOf(cells, row, "نوع الحركة", "الى", "بنك");
            ReportTableAssertions.blank(cells, row, "رقم المرجع");
            ReportTableAssertions.blank(cells, row, "المندوب");
            ReportTableAssertions.amount(cells, row, "القيمة", "100");
        }
    }
}
