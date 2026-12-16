/* شرح الملف: يطابق فاتورة محددة داخل تقرير الضرائب: العميل والتاريخ والنوع والكمية والخصم وقيم ما قبل الضريبة والضريبة والصافي وإجمالياتها، ويستبعد فاتورة المقارنة. اتجاه الإشارة المحاسبية خارج نطاق هذه الحالة. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.DecimalAmountComparison;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import TestSupport.DecimalAmountAssertions;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class SalesTaxReportContentTest extends SalesScenarioTest {
    @Test
    public void invoiceCodeFilterMatchesIndependentTaxMagnitudesAndTotals() {
        String date = page.slListFixtureDate();
        var invoice = new SalesSeedInvoices(data).forList(1, "Sales", date, "3", "0");
        var stored = data.read(invoice);
        String code = stored.get("code").toString();
        String party = data.customer().name();
        Assert.assertEquals(
                data.read(data.customer()).get("isTaxable"),
                Boolean.TRUE,
                "عميل التجربة محفوظ كعميل ضريبي");
        var policy = BranchProfileReader.capture(driver, Duration.ofSeconds(30)).taxPolicy();
        var product = data.itemInPrimaryStore();
        boolean itemTaxExempt = Boolean.FALSE.equals(product.values().get("isTaxable"));
        if (policy == TaxPolicy.ITEM_BASED)
            Assert.assertEquals(
                    data.read(product).get("isTaxable"),
                    Boolean.FALSE,
                    "صنف التجربة محفوظ كصنف معفى من ضريبة الأصناف");
        var expected =
                BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "tax-report-owned-line",
                                        new BigDecimal("3"),
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        itemTaxExempt)),
                        policy,
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE);
        DecimalAmountAssertions.matchesExpected(stored.get("net"), expected.getNet());
        DecimalAmountAssertions.matchesExpected(stored.get("totalTaxes"), expected.getTax());
        data.beginScenario();
        new SalesSeedInvoices(data).forList(2, "Sales", date, "2", "0");
        String controlParty = data.customer().name();
        try (var report = new ReportCataloguePage(driver)) {
            report.open("accounts-reports", "تقارير الحسابات", "تقرير الضرائب", "taxesReport");
            report.code(code);
            report.show("استعراض تفصيلي");
            var cells = report.cells();
            Allure.addAttachment(
                    "بيانات تقرير الضرائب المعروضة",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(
                            cells.stream()
                                    .map(
                                            c ->
                                                    Map.of(
                                                            "text",
                                                            c.text(),
                                                            "x",
                                                            c.x(),
                                                            "y",
                                                            c.y(),
                                                            "width",
                                                            c.width(),
                                                            "height",
                                                            c.height(),
                                                            "page",
                                                            c.page()))
                                    .toList()),
                    ".json");
            ReportTableAssertions.excludes(cells, controlParty);
            var row = ReportTableAssertions.row(cells, code, "كود الحركة", "اسم المتعامل", party);
            ReportTableAssertions.text(cells, row, "تاريخ الحركة", date);
            ReportTableAssertions.text(cells, row, "نوع الحركة", "مبيعات");
            ReportTableAssertions.text(cells, row, "اسم المتعامل", party);
            ReportTableAssertions.amount(cells, row, "الكمية", "3");
            rejectZeroedExemptInvoice(cells, row, policy, itemTaxExempt);
            var totals = cells.stream().filter(c -> c.text().equals("الإجمالى العام")).toList();
            Assert.assertEquals(totals.size(), 1, "إجمالي واحد للتقرير المطلوب");
            var amounts =
                    Map.of(
                            "القيمة",
                            new BigDecimal("300"),
                            "الخصم",
                            BigDecimal.ZERO,
                            "الصافى قبل الضريبة",
                            expected.getBeforeTax(),
                            "الضريبة",
                            expected.getTax(),
                            "الصافى بعد الضريبة",
                            expected.getNet());
            for (var amount : amounts.entrySet()) {
                var actual = displayed(cells, row, amount.getKey());
                var total = displayed(cells, totals.getFirst(), amount.getKey());
                Allure.step(
                        "مراجعة عمود "
                                + amount.getKey()
                                + ": القيمة المطلوبة "
                                + amount.getValue()
                                + "، المعروضة "
                                + actual
                                + "، والإجمالي "
                                + total,
                        () -> {
                            DecimalAmountAssertions.matchesExpected(
                                    actual.abs(), amount.getValue());
                            DecimalAmountAssertions.matchesExpected(total.abs(), amount.getValue());
                            Assert.assertEquals(
                                    actual.compareTo(total),
                                    0,
                                    "إجمالي العمود يطابق صف الفاتورة بالقيمة والإشارة: "
                                            + amount.getKey());
                        });
            }
        }
    }

    private BigDecimal displayed(List<Cell> cells, Cell row, String column) {
        return DecimalAmountComparison.decimal(ReportTableAssertions.column(cells, row, column));
    }

    private void rejectZeroedExemptInvoice(
            List<Cell> cells, Cell row, TaxPolicy policy, boolean itemTaxExempt) {
        if (policy != TaxPolicy.ITEM_BASED || !itemTaxExempt) return;
        if (List.of("القيمة", "الصافى قبل الضريبة", "الضريبة", "الصافى بعد الضريبة").stream()
                .allMatch(column -> displayed(cells, row, column).signum() == 0)) {
            throw new AssertionError(
                    "TAX_REPORT_EXEMPT_AMOUNTS_ZERO: تقرير الضرائب صفّر قيمة وصافي فاتورة معفاة"
                            + " محفوظة بقيمة300 وضريبة0 رغم مطابقة الكود والعميل والتاريخ والكمية3");
        }
    }
}
