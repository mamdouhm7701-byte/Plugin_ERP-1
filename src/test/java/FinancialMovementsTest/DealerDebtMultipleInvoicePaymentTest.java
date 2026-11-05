/* شرح الملف: حالتان مستقلتان لتوزيع سند75 على فاتورتين لنفس العميل أو المورد:25 للأولى و50 للثانية. يراجع هويتي التخصيص وقيمتيهما ثم الدين المتبقي وفئات العمر والإجماليات، وينظف السند قبل الفواتير وبيانات التجربة. */
package FinancialMovementsTest;

import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import TestSupport.DecimalAmountAssertions;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class DealerDebtMultipleInvoicePaymentTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;

    protected FinancialMovementKind kind() {
        return selected;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    @DataProvider
    public Object[][] dealerKinds() {
        return new Object[][] {{false}, {true}};
    }

    private BigDecimal net(String price) {
        var policy =
                Plugin_ERP.BranchProfiles.BranchProfiles.selected()
                        .orElseThrow()
                        .expected()
                        .taxPolicy();
        return BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "multiple-debt-line",
                                        BigDecimal.ONE,
                                        new BigDecimal(price),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        true)),
                        policy,
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE)
                .getNet();
    }

    @Test(dataProvider = "dealerKinds")
    public void paymentSplitAcrossTwoInvoicesMatchesAllocationsAndRemainingDebt(boolean supplier) {
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        String date = LocalDate.now().toString();
        var first = data.invoice(supplier, new BigDecimal("50"));
        var second =
                new FinancialFixtureDefinitions(data)
                        .invoice(
                                supplier,
                                new BigDecimal("100"),
                                "pair-" + UUID.randomUUID().toString().substring(0, 8),
                                date,
                                "debt-second");
        var dealer = supplier ? data.supplier(1) : data.customer(1);
        var firstStored = data.read(first);
        var secondStored = data.read(second);
        Assert.assertNotEquals(first.id(), second.id());
        Assert.assertEquals(firstStored.get("dealerId"), dealer.id());
        Assert.assertEquals(secondStored.get("dealerId"), dealer.id());
        for (var stored : List.of(firstStored, secondStored)) {
            Assert.assertEquals(stored.get("paymentType"), "Credit");
            Assert.assertEquals(stored.get("transactionDate").toString().substring(0, 10), date);
        }
        BigDecimal firstNet = net("100"), secondNet = net("200");
        DecimalAmountAssertions.amount(firstStored.get("net"), firstNet.toPlainString());
        DecimalAmountAssertions.amount(secondStored.get("net"), secondNet.toPlainString());
        String firstCode = firstStored.get("code").toString(),
                secondCode = secondStored.get("code").toString();
        Assert.assertNotEquals(firstCode, secondCode, "كود مختلف لكل فاتورة في نافذة التخصيص");
        prepare(false);
        fill("75", false, false);
        var allocation = new LinkedHashMap<String, String>();
        allocation.put(firstCode, "25");
        allocation.put(secondCode, "50");
        page.allocate(allocation);
        var payment = persist(false, "75");
        var saved = data.read(payment);
        Assert.assertTrue(
                saved.get("financialTransactionAllocations") instanceof List<?>,
                "قائمة تخصيصات محفوظة");
        var rows = (List<?>) saved.get("financialTransactionAllocations");
        Assert.assertEquals(rows.size(), 2, "تخصيصان فقط للفاتورتين المحددتين");
        var expected = new LinkedHashMap<Object, String>();
        expected.put(first.id(), "25");
        expected.put(second.id(), "50");
        var seen = new HashSet<Object>();
        for (Object value : rows) {
            Assert.assertTrue(value instanceof Map<?, ?>);
            var row = (Map<?, ?>) value;
            Object id = row.get("itemTransactionId");
            Assert.assertTrue(expected.containsKey(id), "لا يوجد تخصيص لفاتورة خارج التجربة");
            Assert.assertTrue(seen.add(id), "لا تكرار لنفس الفاتورة داخل التخصيص");
            DecimalAmountAssertions.amount(row.get("value"), expected.get(id));
        }
        String remaining = firstNet.add(secondNet).subtract(new BigDecimal("75")).toPlainString();
        Allure.parameter("المتعامل", supplier ? "المورد" : "العميل");
        Allure.parameter("الفاتورة الأولى", firstCode);
        Allure.parameter("الفاتورة الثانية", secondCode);
        Allure.parameter("التوزيع", "25 للأولى و50 للثانية");
        Allure.parameter("الدين المتبقي", remaining);
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير أعمار ديون الموردين" : "تقرير أعمار ديون العملاء",
                    supplier ? "supplierDebtAgingReport" : "customerDebtAgingReport");
            report.choose(supplier ? "المورد" : "العميل", dealer.name());
            boolean period = report.asOfDate(date, date);
            report.show("استعراض");
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(filters.get("dealerId"), dealer.id());
            Assert.assertEquals(filters.get("toDate"), date);
            if (period) Assert.assertEquals(filters.get("fromDate"), date);
            var cells = report.allPages(10);
            var row =
                    ReportTableAssertions.row(cells, dealer.name(), supplier ? "المورد" : "العميل");
            ReportTableAssertions.amount(cells, row, "الرصيد الحالي", remaining);
            ReportTableAssertions.total(cells, "الإجمالي", "الرصيد الحالي", remaining);
            for (String heading : DealerDebtAgeBuckets.columns(supplier)) {
                String value = heading.equals("من1_30") ? remaining : "0";
                ReportTableAssertions.amount(cells, row, heading, value);
                ReportTableAssertions.total(cells, "الإجمالي", heading, value);
            }
        }
    }
}
