/* شرح الملف: يجهز قيد125.50 وقيد مقارنة40، ويطابق تقرير القيود اليومية بكود القيد الأول وحسابيه وشرح كل سطر ومبالغه وتاريخه وإجمالياته، مع استبعاد القيد الآخر. نوع الحركة المصدرية ليس ضمن تأهيل هذه الحالة. */
package GenralAccountantTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.List;

public final class VoucherReportContentTest extends VoucherContentScenario {
    @Test
    public void journalNumberFilterMatchesBothAccountsDescriptionsAndBalancedTotals() {
        var owned = createBalancedVoucher("125.50", "report-own");
        String number = code(owned);
        var control = createBalancedVoucher("40", "report-control");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "accounts-reports",
                    "تقارير الحسابات",
                    "تقرير القيود اليومية",
                    "voucherDetailsReport");
            report.text("رقم القيد", number);
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, control.marker());
            ReportTableAssertions.excludes(cells, control.debit().name());
            ReportTableAssertions.excludes(cells, control.credit().name());
            ReportTableAssertions.row(cells, number, "رقم القيد");
            for (var account : List.of(owned.debit(), owned.credit())) {
                boolean debit = account.id().equals(owned.debit().id());
                var row = ReportTableAssertions.row(cells, account.name(), "اسم الحساب");
                ReportTableAssertions.text(
                        cells, row, "رقم الحساب", account.values().get("code").toString());
                ReportTableAssertions.text(cells, row, "التاريخ", LocalDate.now().toString());
                ReportTableAssertions.text(cells, row, "الملاحظات", owned.marker());
                ReportTableAssertions.text(
                        cells, row, "الشرح", owned.marker() + (debit ? " debit" : " credit"));
                ReportTableAssertions.blank(cells, row, "المرجع");
                ReportTableAssertions.amount(cells, row, "مدين", debit ? "125.50" : "0");
                ReportTableAssertions.amount(cells, row, "الدائن", debit ? "0" : "125.50");
            }
            for (String total : List.of("الاجمالي", "الاجمالي العام")) {
                ReportTableAssertions.total(cells, total, "مدين", "125.50");
                ReportTableAssertions.total(cells, total, "الدائن", "125.50");
            }
        }
    }
}
