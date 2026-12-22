/* Owned POS sources for sales manual review v2. Preview only; never posts an aggregate. */
package SpecialSalesTest;

import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.*;
import Plugin_ERP.System_Modules.Login.SpecialSales.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.testng.Assert;

public class BulkInvoiceRangeTest extends SpecialSalesScenario {
    @Override
    protected SpecialSalesPage createPage() {
        return new PointOfSalePage(driver);
    }

    protected record Source(Object id, String code, BigDecimal sales, BigDecimal tax) {}

    protected Source source(int quantity, LocalDate day) {
        var payment = data.payment();
        restartPage();
        add();
        page.quantity(item.name(), String.valueOf(quantity));
        var expected =
                BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "bulk-owned-line",
                                        BigDecimal.valueOf(quantity),
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        !Boolean.TRUE.equals(item.values().get("isTaxable")))),
                        Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                                        driver, Duration.ofSeconds(30))
                                .taxPolicy(),
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE);
        String net = expected.getNet().toPlainString();
        page.waitNet(net);
        ((PointOfSalePage) page).openPayment();
        page.addOtherPayment(payment.name(), net);
        page.waitNet(net);
        var draft = new LinkedHashMap<>(page.document());
        Assert.assertEquals(draft.get("storeId"), data.store(1).id());
        Assert.assertEquals(draft.get("dealerId"), customer.id());
        draft.put("transactionDate", day.toString());
        draft.put("dueDate", day.toString());
        var source = data.fixture("bulk-" + quantity, page.endpoint(), draft);
        var saved = data.read(source);
        Assert.assertEquals(
                saved.get("transactionChannel").toString().toLowerCase(Locale.ROOT),
                page.channel());
        Assert.assertEquals(
                saved.get("transactionDate").toString().substring(0, 10), day.toString());
        number(saved.get("net"), net);
        number(saved.get("totalTaxes"), expected.getTax().toPlainString());
        return new Source(
                source.id(), saved.get("code").toString(), expected.getNet(), expected.getTax());
    }

    private void check(BulkInvoicePreviewPage report, Source... sources) {
        report.calculate();
        var count = BigDecimal.valueOf(sources.length);
        var net =
                Arrays.stream(sources).map(Source::sales).reduce(BigDecimal.ZERO, BigDecimal::add);
        var tax = Arrays.stream(sources).map(Source::tax).reduce(BigDecimal.ZERO, BigDecimal::add);
        new org.openqa.selenium.support.ui.WebDriverWait(driver, Duration.ofSeconds(25))
                .until(
                        d ->
                                count.compareTo(new BigDecimal(report.amount("transactionsCount")))
                                                == 0
                                        && net.compareTo(
                                                        new BigDecimal(
                                                                report.amount("totalSales")
                                                                        .replace(",", "")))
                                                == 0);
        number(report.amount("totalTax").replace(",", ""), tax.toPlainString());
        number(report.amount("totalDiscount"), "0");
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("تغيير بداية نطاق الأكواد مع تثبيت نهايته")
    @io.qameta.allure.Description(
            "SL-GAP-09 | يتغير العدد من ٢ إلى ٣ ثم ٢. تساوي المبيعات والخصومات والضرائب في كل خطوة"
                    + " مجموع القيم المناظرة للفواتير أ وب، ثم أ وب وج، ثم ب وج فقط.")
    public void changingOnlyLowerCodeExcludesFirstInvoice() {

        var today = LocalDate.now();
        var a = source(1, today);
        var b = source(2, today);
        var c = source(3, today);
        var report = new BulkInvoicePreviewPage(driver);
        report.open();
        report.range(today.toString(), a.code(), b.code());
        check(report, a, b);
        var screen = new ScreenPage(driver);
        screen.field("toCode", c.code());
        check(report, a, b, c);
        screen.field("fromCode", b.code());
        check(report, b, c);
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("تغيير الفترة المختصرة من ٣٠ يومًا إلى ٧ أيام ثم استعادتها")
    @io.qameta.allure.Description(
            "SL-GAP-29 | يتغير عدد الفواتير من ٢ إلى ١ ثم ٢ وتساوي مبالغ المعاينة مجموع الفواتير"
                    + " الداخلة في كل فترة.")
    public void periodShortcutsRestorePreviewTotals() {

        var today = LocalDate.now();
        var a = source(1, today.minusDays(15));
        var b = source(2, today.minusDays(2));
        var report = new BulkInvoicePreviewPage(driver);
        report.open();
        var screen = new ScreenPage(driver);
        screen.field("fromCode", a.code());
        screen.field("toCode", b.code());
        for (int days : new int[] {30, 7, 30}) {
            SalesPeriodShortcut.choose(driver, days);
            if (days == 7) check(report, b);
            else check(report, a, b);
        }
    }
}
