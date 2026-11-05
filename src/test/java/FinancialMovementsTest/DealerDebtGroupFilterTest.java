/* شرح الملف: ثماني حالات مستقلة لفلاتر المندوب والمنطقة في أعمار ديون العملاء والموردين. يراجع الفاتورة الآجلة وروابط المتعامل والأرقام والإجماليات، ويتأكد أن الفلتر المختلف يستبعد الدين. يعيد استخدام نفس بيانات المقارنة الثابتة داخل المجموعة فقط وينظفها بعدها. */
package FinancialMovementsTest;

import Plugin_ERP.Business.Calculator.*;
import Plugin_ERP.Models.DiscountType;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class DealerDebtGroupFilterTest extends FinancialScenarioTest {
    enum Group {
        AGENT("مندوب", "agentId"),
        AREA("المناطق", "areaId");
        final String label, parameter;

        Group(String label, String parameter) {
            this.label = label;
            this.parameter = parameter;
        }

        public String toString() {
            return label;
        }
    }

    private record Inputs(
            FinancialTestData.Record party,
            FinancialTestData.Record invoice,
            FinancialDealerFixtures.Links target,
            FinancialDealerFixtures.Links control,
            String controlName,
            String date,
            String net) {}

    private final Map<Boolean, Inputs> fixtures = new HashMap<>();
    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;

    protected FinancialMovementKind kind() {
        return selected;
    }

    protected FinancialMovementPage movementPage() {
        return new FinancialMovementPage(driver);
    }

    @Override
    @BeforeMethod(alwaysRun = true)
    public void newFinancialScenario() {
        if (data == null || fixtures.isEmpty()) super.newFinancialScenario();
        else requirePreparedSession();
    }

    private FinancialDealerFixtures.Links links(boolean supplier) {
        return new FinancialDealerFixtures.Links(
                data.agent(supplier),
                data.fixture("debt-area", "Areas", FinancialTestData.fields()),
                null);
    }

    private Inputs inputs(boolean supplier) {
        if (fixtures.containsKey(supplier)) return fixtures.get(supplier);
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        if (!fixtures.isEmpty()) super.newFinancialScenario();
        var target = links(supplier);
        var dealer = new FinancialDealerFixtures(data).createWithLinks(supplier, 1, target);
        var invoice = data.invoice(supplier, new BigDecimal("50"));
        var saved = data.read(invoice);
        var policy =
                Plugin_ERP.BranchProfiles.BranchProfiles.selected()
                        .orElseThrow()
                        .expected()
                        .taxPolicy();
        String net =
                BranchInvoiceCalculator.calculate(
                                List.of(
                                        new PolicyInvoiceLine(
                                                "debt-filter-line",
                                                BigDecimal.ONE,
                                                new BigDecimal("100"),
                                                BigDecimal.ZERO,
                                                DiscountType.VALUE,
                                                true)),
                                policy,
                                2,
                                BranchInvoiceCalculator.TaxRounding.INVOICE)
                        .getNet()
                        .toPlainString();
        Assert.assertEquals(saved.get("dealerId"), dealer.id());
        Assert.assertEquals(saved.get("paymentType"), "Credit");
        Assert.assertEquals(invoice.values().get("payments"), List.of());
        TestSupport.DecimalAmountAssertions.amount(saved.get("net"), net);
        String date = saved.get("transactionDate").toString().substring(0, 10);
        Assert.assertEquals(date, LocalDate.now().toString());
        data.beginScenario();
        var controlLinks = links(supplier);
        var control = new FinancialDealerFixtures(data).createWithLinks(supplier, 1, controlLinks);
        data.invoice(supplier, new BigDecimal("20"));
        Assert.assertNotEquals(dealer.id(), control.id());
        Assert.assertNotEquals(target.agent().id(), controlLinks.agent().id());
        Assert.assertNotEquals(target.area().id(), controlLinks.area().id());
        var result = new Inputs(dealer, invoice, target, controlLinks, control.name(), date, net);
        fixtures.put(supplier, result);
        return result;
    }

    @DataProvider
    public Object[][] debtGroups() {
        var rows = new ArrayList<Object[]>();
        for (boolean supplier : new boolean[] {false, true})
            for (Group group : Group.values()) rows.add(new Object[] {supplier, group});
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "debtGroups")
    public void matchingGroupKeepsOnlyOwnedDebtAndCorrectBucketTotals(
            boolean supplier, Group group) {
        review(supplier, group, true);
    }

    @Test(dataProvider = "debtGroups")
    public void conflictingGroupExcludesOwnedDealerDebt(boolean supplier, Group group) {
        review(supplier, group, false);
    }

    private void review(boolean supplier, Group group, boolean matched) {
        var input = inputs(supplier);
        var links = matched ? input.target() : input.control();
        var chosen = group == Group.AGENT ? links.agent() : links.area();
        var saved = data.read(input.party());
        Assert.assertEquals(saved.get("agentId"), input.target().agent().id());
        Assert.assertEquals(saved.get("areaId"), input.target().area().id());
        TestSupport.DecimalAmountAssertions.amount(
                data.read(input.invoice()).get("net"), input.net());
        Allure.parameter("المتعامل", supplier ? "المورد" : "العميل");
        Allure.parameter("الفلتر", group.label);
        Allure.parameter(
                "الاختيار", matched ? "مطابق لبيانات المتعامل" : "مختلف عن بيانات المتعامل");
        Allure.parameter("الدين المتوقع قبل الفلتر", input.net());
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير أعمار ديون الموردين" : "تقرير أعمار ديون العملاء",
                    supplier ? "supplierDebtAgingReport" : "customerDebtAgingReport");
            report.choose(supplier ? "المورد" : "العميل", input.party().name());
            report.choose(group.label, chosen.name());
            boolean period = report.asOfDate(input.date(), input.date());
            report.show("استعراض");
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(filters.get("dealerId"), input.party().id());
            Assert.assertEquals(filters.get(group.parameter), chosen.id());
            Assert.assertEquals(filters.get("toDate"), input.date());
            if (period) Assert.assertEquals(filters.get("fromDate"), input.date());
            Assert.assertNull(filters.get(group == Group.AGENT ? "areaId" : "agentId"));
            var cells = report.allPages(10);
            ReportTableAssertions.excludes(cells, input.controlName());
            // An empty preview must still have the report's table heading and total row.
            Assert.assertTrue(
                    cells.stream().anyMatch(c -> c.text().equals("الرصيد الحالي")),
                    "عنوان الرصيد ظاهر");
            Assert.assertTrue(
                    cells.stream().anyMatch(c -> c.text().equals("الإجمالي")), "صف الإجمالي ظاهر");
            if (!matched) {
                ReportTableAssertions.excludes(cells, input.party().name());
                return;
            }
            var row =
                    ReportTableAssertions.row(
                            cells, input.party().name(), supplier ? "المورد" : "العميل");
            ReportTableAssertions.amount(cells, row, "الرصيد الحالي", input.net());
            ReportTableAssertions.total(cells, "الإجمالي", "الرصيد الحالي", input.net());
            for (String heading : DealerDebtAgeBuckets.columns(supplier)) {
                String expected = heading.equals("من1_30") ? input.net() : "0";
                ReportTableAssertions.amount(cells, row, heading, expected);
                ReportTableAssertions.total(cells, "الإجمالي", heading, expected);
            }
        }
    }
}
