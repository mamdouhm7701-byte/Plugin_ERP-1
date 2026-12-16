/* شرح الملف: يرفض غياب عمود السند أو رجوع اسم مندوب أو طريقة دفع من سند آخر. */
package FinancialMovementsTest;

import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class FinancialListAssertionsTest {
    @Test
    public void receiptRequiresTheEquivalentUmmAlQuraDayAndIgnoresPrintTimestamp() {
        var date = java.time.LocalDate.of(2026, 12, 10);
        var report = "RECEIPT VOUCHER\n01-07-1448\n2\n2026-12-10 03:37:05";
        Assert.assertTrue(FinancialPersistenceChecks.hasHijriReceiptDate(report, date));
        Assert.assertFalse(
                FinancialPersistenceChecks.hasHijriReceiptDate(report, date.plusDays(1)));
        Assert.assertFalse(
                FinancialPersistenceChecks.hasHijriReceiptDate("01-07-1448 03:37:05", date));
    }

    @Test
    public void incomeUsesItsOwnTypeHeadingAndKeepsDirectAccountSeparate() {
        FinancialListAssertions.typedMovement(
                Map.of("أنواع الإيرادات", "إيراد التجربة", "اسم الحساب", "", "طريقة الدفع", "آخرى"),
                "إيراد التجربة",
                "آخرى",
                "",
                false,
                "أنواع الإيرادات");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        FinancialListAssertions.typedMovement(
                                Map.of(
                                        "أنواع المصروفات",
                                        "إيراد التجربة",
                                        "اسم الحساب",
                                        "",
                                        "طريقة الدفع",
                                        "آخرى"),
                                "إيراد التجربة",
                                "آخرى",
                                "",
                                false,
                                "أنواع الإيرادات"));
    }

    @Test
    public void expenseChecksItsActualTypeAccountAndPaymentColumnsWithoutInventingNotesColumn() {
        FinancialListAssertions.expense(
                Map.of(
                        "أنواع المصروفات",
                        "مصروف التجربة",
                        "اسم الحساب",
                        "",
                        "طريقة الدفع",
                        "دفع التجربة"),
                "مصروف التجربة",
                "دفع التجربة",
                "",
                false);
        FinancialListAssertions.expense(
                Map.of("اسم الحساب", "حساب مباشر", "طريقة الدفع", "دفع التجربة"),
                "حساب مباشر",
                "دفع التجربة",
                "حساب مباشر",
                true);
    }

    @Test
    public void expenseCannotPassWhenTypeOrPaymentComesFromAnotherRecord() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        FinancialListAssertions.expense(
                                Map.of(
                                        "أنواع المصروفات",
                                        "مصروف آخر",
                                        "اسم الحساب",
                                        "حساب التجربة",
                                        "طريقة الدفع",
                                        "دفع التجربة"),
                                "مصروف التجربة",
                                "دفع التجربة",
                                "حساب التجربة",
                                false));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        FinancialListAssertions.expense(
                                Map.of(
                                        "أنواع المصروفات",
                                        "مصروف التجربة",
                                        "اسم الحساب",
                                        "حساب التجربة",
                                        "طريقة الدفع",
                                        "دفع آخر"),
                                "مصروف التجربة",
                                "دفع التجربة",
                                "حساب التجربة",
                                false));
    }

    @Test
    public void exactExpectedValuePasses() {
        TestSupport.DisplayedRowAssertions.text(
                Map.of("المندوب", "مندوب الاختبار"), "مندوب الاختبار", "المندوب");
    }

    @Test
    public void anotherAgentFails() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        TestSupport.DisplayedRowAssertions.text(
                                Map.of("المندوب", "مندوب آخر"), "مندوب الاختبار", "المندوب"));
    }

    @Test
    public void missingAndAmbiguousColumnsFail() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        TestSupport.DisplayedRowAssertions.column(
                                Map.of("العميل", "عميل"), "المندوب"));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        TestSupport.DisplayedRowAssertions.column(
                                Map.of("القيمة", "100", "المبلغ", "200"), "القيمة", "المبلغ"));
    }

    @Test
    public void methodMustNotMatchAnUnrelatedColumn() {
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        TestSupport.DisplayedRowAssertions.text(
                                Map.of("طريقة الدفع", "طريقة أخرى", "الملاحظات", "طريقة الاختبار"),
                                "طريقة الاختبار",
                                "طريقة الدفع"));
    }

    @Test
    public void transferKeepsDifferentBanksInTheirCorrectSides() {
        var row =
                Map.of(
                        "من خزينة",
                        "",
                        "من البنك",
                        "source-bank",
                        "من العميل",
                        "",
                        "من المورد",
                        "",
                        "إلى خزينة",
                        "",
                        "إلى البنك",
                        "destination-bank",
                        "إلى العميل",
                        "",
                        "إلى المورد",
                        "");
        FinancialListAssertions.transferParties(
                row, "Bank", "source-bank", "Bank", "destination-bank");
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        FinancialListAssertions.transferParties(
                                row, "Bank", "destination-bank", "Bank", "source-bank"));
    }
}
