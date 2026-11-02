/* شرح الملف: يراجع مبيعات عميل واحد موزعة على أشهر السنة، ويطابق المبلغ والمندوب والكود والإجماليات، ويستبعد مبيعات عميل آخر. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

public final class CustomerMonthlySalesContentTest extends SalesScenarioTest {
    @Test
    public void customerMonthMatchesIndependentNetAndOtherMonthsAreZero() {
        String date = page.slListFixtureDate();
        data.seedInvoice(1, "Sales", date, "3", "0");
        String customerName = data.customer().name();
        String customerCode = data.read(data.customer()).get("code").toString();
        String agentName = data.agent().name();
        boolean itemTaxExempt = !Boolean.TRUE.equals(data.item(1).values().get("isTaxable"));
        var policy = BranchProfileReader.capture(driver, Duration.ofSeconds(30)).taxPolicy();
        var expected =
                BranchInvoiceCalculator.calculate(
                        List.of(
                                new PolicyInvoiceLine(
                                        "monthly-owned-line",
                                        new BigDecimal("3"),
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        DiscountType.VALUE,
                                        itemTaxExempt)),
                        policy,
                        2,
                        BranchInvoiceCalculator.TaxRounding.INVOICE);
        data.beginScenario();
        data.seedInvoice(2, "Sales", date, "2", "0");
        String otherCustomer = data.customer().name();
        String otherAgent = data.agent().name();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    "تقرير مبيعات العملاء بالشهور",
                    "customerMonthlySalesReport");
            report.choose("العميل", customerName);
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, otherCustomer);
            ReportTableAssertions.excludes(cells, otherAgent);
            var row = ReportTableAssertions.row(cells, customerName, "العميل");
            ReportTableAssertions.text(cells, row, "الكود", customerCode);
            ReportTableAssertions.text(cells, row, "المندوب", agentName);
            List<String> months =
                    List.of(
                            "يناير", "فبراير", "مارس", "ابريل", "مايو", "يونيو", "يوليو", "اغسطس",
                            "سبتمبر", "اكتوبر", "نوفمبر", "ديسمبر");
            int invoiceMonth = LocalDate.parse(date).getMonthValue();
            for (int month = 1; month <= 12; month++) {
                String amount = month == invoiceMonth ? expected.getNet().toPlainString() : "0";
                ReportTableAssertions.amount(cells, row, months.get(month - 1), amount);
                ReportTableAssertions.total(cells, "الاجمالي", months.get(month - 1), amount);
            }
            ReportTableAssertions.labeledText(
                    cells, "الاجمالي العام", expected.getNet().toPlainString());
        }
    }
}
