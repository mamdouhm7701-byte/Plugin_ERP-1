/* شرح الملف: حالات منفصلة لحفظ القيد اليومي واستعراض بياناته، إعادة فتح حساباته ومبالغه، تعديل القيد نفسه، وحذف قيد واحد مع الحفاظ على قيد مقارنة. لكل حالة حسابات وقيود تجربة وتنظيف تابع لها. */
package GenralAccountantTest;

import Plugin_ERP.System_Modules.Login.GenralAccountant.VouchersPage;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class VoucherContentTest extends VoucherContentScenario {
    @Test
    public void printedVoucherMatchesBothAccountsLineNotesAndIndependentTotals() {
        var owned = createBalancedVoucher("125.50", "print");
        String printedCode = code(owned);
        var page = edit(owned);
        caseData().installCapture();
        page.ClickSaveAndPrintButton();
        try {
            var cells = Plugin_ERP.Util.PrintedInvoiceAssertions.readCells(driver);
            TestSupport.ReportTableAssertions.labeledText(cells, "رقم القيد", printedCode);
            TestSupport.ReportTableAssertions.labeledText(
                    cells,
                    "التاريخ",
                    java.time.LocalDate.now()
                            .format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            Assert.assertEquals(
                    cells.stream().filter(c -> c.text().equals(owned.marker())).count(),
                    1L,
                    "ملاحظات القيد العامّة تظهر مرة واحدة");
            for (var account : java.util.List.of(owned.debit(), owned.credit())) {
                boolean debit = account.id().equals(owned.debit().id());
                var row =
                        TestSupport.ReportTableAssertions.row(cells, account.name(), "اسم الحساب");
                TestSupport.ReportTableAssertions.text(
                        cells, row, "رقم الحساب", account.values().get("code").toString());
                TestSupport.ReportTableAssertions.text(
                        cells, row, "الملاحظات", owned.marker() + (debit ? " debit" : " credit"));
                TestSupport.ReportTableAssertions.amount(
                        cells, row, "مدين", debit ? "125.50" : "0");
                TestSupport.ReportTableAssertions.amount(
                        cells, row, "دائن", debit ? "0" : "125.50");
            }
            TestSupport.ReportTableAssertions.total(cells, "اجمالي القيد", "مدين", "125.50");
            TestSupport.ReportTableAssertions.total(cells, "اجمالي القيد", "دائن", "125.50");
        } finally {
            driver.close();
            driver.switchTo().window(driver.getWindowHandles().iterator().next());
        }
        caseData().collectUi();
        verifyStored(owned, "125.50");
    }

    @Test
    public void savedBalancedVoucherShowsItsExactDateValueAndNotes() {
        var owned = createBalancedVoucher("125.50", "list");
        verifyRow(owned, "125.50");
    }

    @Test
    public void reopeningRetainsBothAccountsAmountsAndLineNotes() {
        var owned = createBalancedVoucher("125.50", "reopen");
        var page = edit(owned);
        Assert.assertEquals(page.getSelectedLineCount(), 2);
        Assert.assertEquals(page.getNotes(), owned.marker());
        exact(page.getDebitValue(1), "125.50");
        exact(page.getCreditValue(2), "125.50");
        Assert.assertEquals(page.getLineNotes(1), owned.marker() + " debit");
        Assert.assertEquals(page.getLineNotes(2), owned.marker() + " credit");
        page.assertTotals("125.50", "125.50");
    }

    @Test
    public void editingUpdatesTheSameVoucherAndItsVisibleAmount() {
        var owned = createBalancedVoucher("125.50", "edit");
        String originalCode = code(owned);
        var page = edit(owned);
        page.setDebit(1, "150.75");
        page.setCredit(2, "150.75");
        page.assertTotals("150.75", "150.75");
        caseData().installCapture();
        page.ClickSaveButton();
        caseData().awaitUiSettled();
        caseData().collectUi();
        verifyStored(owned, "150.75");
        Assert.assertEquals(code(owned), originalCode);
        verifyRow(owned, "150.75");
    }

    @Test
    public void deletingOneVoucherKeepsTheSeparateOwnedComparison() {
        var owned = createBalancedVoucher("125.50", "delete");
        var control = createBalancedVoucher("40", "keep");
        new Plugin_ERP.System_Modules.Login.GenralAccountant.VoucherListValuesPage(driver)
                .openList();
        new VouchersPage(driver).deleteVoucherListRowByMarker(owned.marker());
        Assert.assertNull(caseData().read(owned.record()));
        verifyStored(control, "40");
        verifyRow(control, "40");
    }
}
