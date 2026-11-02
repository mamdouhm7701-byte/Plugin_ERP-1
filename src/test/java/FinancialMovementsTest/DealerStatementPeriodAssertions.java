/* شرح الملف: يطابق حركة الفترة والرصيد السابق والرصيد النهائي في كشف المتعامل. يراجع صف السند فقط داخل الفترة، ويمنع ظهوره خارجها، ويطابق الإجماليات دون خلط الرصيد السابق بحركة جديدة. */
package FinancialMovementsTest;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import TestSupport.ReportTableAssertions;

import java.time.LocalDate;
import java.util.List;

final class DealerStatementPeriodAssertions {
    private DealerStatementPeriodAssertions() {}

    static void verify(
            List<Cell> cells,
            boolean supplier,
            String button,
            String partyName,
            String partyCode,
            String notes,
            String sourceCode,
            LocalDate sourceDate,
            DealerStatementPeriodExpectation expected) {
        boolean detail = "تفصيلي".equals(button);
        if (detail) {
            ReportTableAssertions.labeledText(
                    cells, supplier ? "المورد" : "العميل", partyCode + " - " + partyName);
            // The merged opening-balance label sits under the debit heading in this layout.
            var opening = ReportTableAssertions.row(cells, "الرصيد السابق", "مدين");
            ReportTableAssertions.amount(
                    cells, opening, "الرصيد", expected.previous().toPlainString());
            if (expected.movementIncluded()) {
                var row = ReportTableAssertions.row(cells, notes, "الملاحظات");
                ReportTableAssertions.text(cells, row, "كود الحركة", sourceCode);
                ReportTableAssertions.text(cells, row, "تاريخ الحركة", sourceDate.toString());
                ReportTableAssertions.text(
                        cells, row, "نوع الحركة", supplier ? "إيصال دفع" : "إيصال استلام");
                amounts(cells, row, expected);
            } else ReportTableAssertions.excludes(cells, notes);
        } else {
            var row =
                    ReportTableAssertions.row(
                            cells, partyName, supplier ? "إسم المورد" : "إسم العميل");
            ReportTableAssertions.text(
                    cells, row, supplier ? "رقم المورد" : "رقم العميل", partyCode);
            ReportTableAssertions.amount(
                    cells, row, "الرصيد السابق", expected.previous().toPlainString());
            ReportTableAssertions.total(
                    cells, "الاجمالي", "الرصيد السابق", expected.previous().toPlainString());
            amounts(cells, row, expected);
        }
        for (String total : detail ? List.of("الإجمالى", "إجمالي الفترة") : List.of("الاجمالي")) {
            ReportTableAssertions.total(cells, total, "مدين", expected.debit().toPlainString());
            ReportTableAssertions.total(cells, total, "دائن", expected.credit().toPlainString());
            ReportTableAssertions.total(cells, total, "الرصيد", expected.balance().toPlainString());
        }
    }

    private static void amounts(
            List<Cell> cells, Cell row, DealerStatementPeriodExpectation expected) {
        ReportTableAssertions.amount(cells, row, "مدين", expected.debit().toPlainString());
        ReportTableAssertions.amount(cells, row, "دائن", expected.credit().toPlainString());
        ReportTableAssertions.amount(cells, row, "الرصيد", expected.balance().toPlainString());
    }
}
