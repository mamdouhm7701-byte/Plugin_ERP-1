package SpecialSalesTest;

import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.BulkInvoicePreviewPage;
import Plugin_ERP.System_Modules.Login.SpecialSales.*;

import io.qameta.allure.Story;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Bulk aggregation applies to POS/restaurant invoices, as confirmed by the user. */
public final class BulkInvoicePreviewContentTest extends SpecialSalesScenario {
    private SpecialSalesTestData.Record first, second;
    private String date, firstCode, secondCode, paymentName;
    private Map<String, Object> firstStored, secondStored;
    private boolean attempted;

    protected SpecialSalesPage createPage() {
        return new PointOfSalePage(driver);
    }

    @Override
    @BeforeMethod(alwaysRun = true)
    public void scenario(java.lang.reflect.Method method) {
        if (!attempted) super.scenario(method);
        else requirePreparedSession();
    }

    private Plugin_ERP.Models.InvoiceTotals expected(String quantity) {
        return BranchInvoiceCalculator.calculate(
                List.of(
                        new PolicyInvoiceLine(
                                "bulk-owned-line",
                                new BigDecimal(quantity),
                                new BigDecimal("100"),
                                BigDecimal.ZERO,
                                DiscountType.VALUE,
                                !Boolean.TRUE.equals(item.values().get("isTaxable")))),
                Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                                driver, Duration.ofSeconds(30))
                        .taxPolicy(),
                2,
                BranchInvoiceCalculator.TaxRounding.INVOICE);
    }

    private SpecialSalesTestData.Record invoice(String quantity) {
        var payment = data.payment();
        paymentName = payment.name();
        restartPage();
        add();
        page.quantity(item.name(), quantity);
        String net = expected(quantity).getNet().toPlainString();
        page.waitNet(net);
        ((PointOfSalePage) page).openPayment();
        page.addOtherPayment(payment.name(), net);
        page.waitNet(net);
        prepareSave();
        page.save();
        var record = saved();
        var stored = data.read(record);
        number(stored.get("net"), net);
        Assert.assertEquals(stored.get("transactionChannel").toString().toLowerCase(), "pos");
        return record;
    }

    private BulkInvoicePreviewPage open() {
        if (second == null) {
            if (attempted)
                throw new IllegalStateException(
                        "Owned POS source preparation did not finish; inspect original failure");
            attempted = true;
            first = invoice("3");
            firstStored = data.read(first);
            firstCode = firstStored.get("code").toString();
            second = invoice("2");
            secondStored = data.read(second);
            secondCode = secondStored.get("code").toString();
            date = firstStored.get("transactionDate").toString().substring(0, 10);
            Assert.assertEquals(
                    secondStored.get("transactionDate").toString().substring(0, 10), date);
            Assert.assertTrue(decimal(secondCode).compareTo(decimal(firstCode)) > 0);
        }
        var report = new BulkInvoicePreviewPage(driver);
        report.open();
        return report;
    }

    private static BigDecimal decimal(Object value) {
        return new BigDecimal(value.toString().replace(",", ""));
    }

    @SuppressWarnings("unchecked")
    private void verify(BulkInvoicePreviewPage report, String count, String quantity) {
        var expected = expected(quantity);
        String sales = expected.getBeforeTax().toPlainString();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage(
                        () ->
                                "Bulk preview actual count="
                                        + report.amount("transactionsCount")
                                        + ", sales="
                                        + report.amount("totalSales"))
                .until(
                        d ->
                                decimal(report.amount("transactionsCount"))
                                                        .compareTo(decimal(count))
                                                == 0
                                        && decimal(report.amount("totalSales"))
                                                        .compareTo(decimal(sales))
                                                == 0);
        number(report.amount("totalDiscount"), "0");
        number(report.amount("totalTax"), expected.getTax().toPlainString());
        var snapshot = report.snapshot();
        var filter = (Map<String, Object>) snapshot.get("filter");
        for (String key : List.of("fromDate", "toDate"))
            Assert.assertEquals(filter.get(key).toString().substring(0, 10), date);
        var payments = (List<Map<String, Object>>) snapshot.get("payments");
        if (count.equals("0")) Assert.assertTrue(payments.isEmpty());
        else {
            Assert.assertEquals(payments.size(), 1, "Only owned payment method expected");
            number(payments.getFirst().get("total"), expected.getNet().toPlainString());
            Assert.assertEquals(payments.getFirst().get("paymentMethodArabicName"), paymentName);
            Assert.assertTrue(report.visiblePayments().contains(paymentName));
        }
        var firstAfter = data.read(first);
        var secondAfter = data.read(second);
        for (String key :
                List.of(
                        "code",
                        "net",
                        "totalTaxes",
                        "discountValue",
                        "dealerId",
                        "notes",
                        "isPosted")) {
            Assert.assertEquals(firstAfter.get(key), firstStored.get(key), key);
            Assert.assertEquals(secondAfter.get(key), secondStored.get(key), key);
        }
    }

    @Test
    @Story("تجميع فواتير نقاط البيع يحسب الفاتورة المحددة وحدها عند تساوي حدّي الكود")
    public void exactCodeIncludesOnlySelectedOwnedInvoice() {
        var report = open();
        report.range(date, firstCode, firstCode);
        report.calculate();
        verify(report, "1", "3");
    }

    @Test
    @Story("تجميع فواتير نقاط البيع يشمل حدّي نطاق الكود ويطابق إجمالي وسيلة الدفع")
    public void inclusiveCodeRangeSumsBothOwnedInvoices() {
        var report = open();
        report.range(date, firstCode, secondCode);
        report.calculate();
        verify(report, "2", "5");
    }

    @Test
    @Story("النطاق الفارغ يمسح نتيجة تجميع نقاط البيع ثم تعود النتيجة عند استعادة النطاق")
    public void emptyRangeClearsPreviousTotalsAndRestoredRangeRecalculates() {
        var report = open();
        report.range(date, firstCode, secondCode);
        report.calculate();
        verify(report, "2", "5");
        String absent = decimal(secondCode).add(BigDecimal.ONE).toPlainString();
        report.range(date, absent, absent);
        report.calculate();
        verify(report, "0", "0");
        report.range(date, secondCode, secondCode);
        report.calculate();
        verify(report, "1", "2");
    }
}
