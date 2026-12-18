/* شرح الملف: اثنتان وثلاثون حالة مستقلة لحدود أعمار ديون العميل والمورد. فاتورة واحدة ثابتة لكل نوع في بداية السنة، وتغيير تاريخ التقرير فقط؛ كل مراجعة تطابق الرصيد والفئة المطلوبة وباقي الفئات الصفرية والإجماليات، ثم التنظيف بعد المجموعة. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import TestSupport.ReportTableAssertions;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class DealerDebtAgeBoundaryTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;
    private final Map<Boolean, Inputs> fixtures = new HashMap<>();

    private record Inputs(
            FinancialTestData.Record invoice,
            FinancialTestData.Record party,
            LocalDate date,
            String code,
            String net) {}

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

    private Inputs inputs(boolean supplier) {
        if (fixtures.containsKey(supplier)) return fixtures.get(supplier);
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        if (!fixtures.isEmpty()) super.newFinancialScenario();
        LocalDate date = LocalDate.now().withDayOfYear(10);
        var invoice =
                new FinancialFixtureDefinitions(data)
                        .invoice(
                                supplier,
                                new BigDecimal("50"),
                                "age-" + UUID.randomUUID().toString().substring(0, 8),
                                date.toString());
        var party = supplier ? data.supplier(1) : data.customer(1);
        var stored = data.read(invoice);
        Assert.assertEquals(stored.get("paymentType"), "Credit");
        Assert.assertEquals(
                stored.get("transactionDate").toString().substring(0, 10), date.toString());
        var policy =
                Plugin_ERP.BranchProfiles.BranchProfiles.selected()
                        .orElseThrow()
                        .expected()
                        .taxPolicy();
        var expected =
                Plugin_ERP.Business.Calculator.BranchInvoiceCalculator.calculate(
                        List.of(
                                new Plugin_ERP.Business.Calculator.PolicyInvoiceLine(
                                        "age-line",
                                        BigDecimal.ONE,
                                        new BigDecimal("100"),
                                        BigDecimal.ZERO,
                                        Plugin_ERP.Models.DiscountType.VALUE,
                                        true)),
                        policy,
                        2,
                        Plugin_ERP.Business.Calculator.BranchInvoiceCalculator.TaxRounding.INVOICE);
        String net = expected.getNet().toPlainString();
        TestSupport.DecimalAmountAssertions.amount(stored.get("net"), net);
        var input = new Inputs(invoice, party, date, stored.get("code").toString(), net);
        fixtures.put(supplier, input);
        return input;
    }

    private void selectDealer(ReportCataloguePage report, boolean supplier, String name) {
        for (int attempt = 0; attempt < 2; attempt++) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير أعمار ديون الموردين" : "تقرير أعمار ديون العملاء",
                    supplier ? "supplierDebtAgingReport" : "customerDebtAgingReport");
            try {
                report.choose(supplier ? "المورد" : "العميل", name);
                return;
            } catch (org.openqa.selenium.TimeoutException timeout) {
                if (attempt != 0) throw timeout;
                Allure.step(
                        "انتهت مهلة اختيار المتعامل. إعادة فتح التقرير واختيار نفس المتعامل مرة واحدة قبل الاستعراض");
            }
        }
    }

    @DataProvider
    public Object[][] ageEdges() {
        var rows = new ArrayList<Object[]>();
        for (boolean supplier : new boolean[] {false, true})
            for (int days :
                    new int[] {0, 29, 30, 31, 44, 45, 46, 59, 60, 61, 89, 90, 91, 119, 120, 121})
                rows.add(new Object[] {supplier, days});
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "ageEdges")
    public void asOfDatePlacesUnpaidInvoiceInOneBucketAndPreservesTotals(
            boolean supplier, int days) {
        var input = inputs(supplier);
        LocalDate asOf = input.date().plusDays(days);
        Assert.assertEquals(asOf.getYear(), input.date().getYear(), "حدود العمر داخل نفس السنة");
        var stored = data.read(input.invoice());
        Assert.assertEquals(stored.get("code").toString(), input.code());
        Assert.assertEquals(
                stored.get("transactionDate").toString().substring(0, 10), input.date().toString());
        TestSupport.DecimalAmountAssertions.amount(stored.get("net"), input.net());
        String bucket = DealerDebtAgeBuckets.column(supplier, input.date(), asOf);
        Allure.parameter("المتعامل", supplier ? "المورد" : "العميل");
        Allure.parameter("عدد الأيام", days);
        Allure.parameter("تاريخ الفاتورة", input.date().toString());
        Allure.parameter("إلى تاريخ", asOf.toString());
        Allure.parameter("الفئة المطلوبة", bucket);
        try (var report = new ReportCataloguePage(driver)) {
            selectDealer(report, supplier, input.party().name());
            boolean period = report.asOfDate(input.date().toString(), asOf.toString());
            report.show("استعراض");
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(filters.get("dealerId"), input.party().id());
            Assert.assertEquals(filters.get("toDate"), asOf.toString());
            if (period) Assert.assertEquals(filters.get("fromDate"), input.date().toString());
            var cells = report.allPages(10);
            var row =
                    ReportTableAssertions.row(
                            cells, input.party().name(), supplier ? "المورد" : "العميل");
            ReportTableAssertions.amount(cells, row, "الرصيد الحالي", input.net());
            ReportTableAssertions.total(cells, "الإجمالي", "الرصيد الحالي", input.net());
            for (String heading : DealerDebtAgeBuckets.columns(supplier)) {
                String amount = heading.equals(bucket) ? input.net() : "0";
                ReportTableAssertions.amount(cells, row, heading, amount);
                ReportTableAssertions.total(cells, "الإجمالي", heading, amount);
            }
        }
    }
}
