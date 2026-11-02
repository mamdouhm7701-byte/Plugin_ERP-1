/* شرح الملف: اثنتا عشرة حالة مستقلة لحدود تاريخ كشف العميل والمورد، تفصيليًا وإجماليًا. تراجع يوم السند والفترة السابقة واللاحقة، وتفرق بين حركة الفترة والرصيد السابق. سند ثابت لكل نوع للقراءة فقط، وتنظيف بعد انتهاء المجموعة. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public final class DealerStatementDateFilterTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;
    private final Map<Boolean, Inputs> fixtures = new HashMap<>();

    private record Inputs(
            FinancialTestData.Record source,
            FinancialTestData.Record party,
            LocalDate date,
            String code,
            String partyCode,
            String notes) {}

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
        prepare(false);
        fill("100.25", false, false);
        var source = persist(false, "100.25");
        var saved = data.read(source);
        var value =
                new Inputs(
                        source,
                        party,
                        LocalDate.parse(saved.get("transactionDate").toString().substring(0, 10)),
                        saved.get("code").toString(),
                        data.read(party).get("code").toString(),
                        expectedNotes);
        fixtures.put(supplier, value);
        return value;
    }

    @DataProvider
    public Object[][] reportViews() {
        return new Object[][] {
            {false, "تفصيلي"}, {false, "إجمالي"}, {true, "تفصيلي"}, {true, "إجمالي"}
        };
    }

    @Test(dataProvider = "reportViews")
    public void sameDayPeriodIncludesMovementOnBothDateBoundaries(boolean supplier, String button) {
        review(supplier, button, 0);
    }

    @Test(dataProvider = "reportViews")
    public void earlierPeriodDoesNotIncludeFutureMovement(boolean supplier, String button) {
        review(supplier, button, -1);
    }

    @Test(dataProvider = "reportViews")
    public void laterPeriodCarriesPreviousBalanceWithoutRepeatingMovement(
            boolean supplier, String button) {
        review(supplier, button, 1);
    }

    private void review(boolean supplier, String button, int shift) {
        var input = inputs(supplier);
        LocalDate date = input.date().plusDays(shift);
        var expected =
                DealerStatementPeriodExpectation.calculate(
                        supplier, input.date(), date, date, new BigDecimal("100.25"));
        Allure.parameter("المتعامل", supplier ? "المورد" : "العميل");
        Allure.parameter("طريقة العرض", button);
        Allure.parameter("تاريخ السند", input.date().toString());
        Allure.parameter("بداية ونهاية الفترة", date.toString());
        var source = data.read(input.source());
        TestSupport.DecimalAmountAssertions.amount(source.get("value"), "100.25");
        Assert.assertEquals(
                source.get("transactionDate").toString().substring(0, 10), input.date().toString());
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير كشف حساب الموردين" : "تقرير كشف حساب العملاء",
                    supplier ? "supplierAccountStatement" : "customerAccountStatement");
            report.choose(supplier ? "المورد" : "العميل", input.party().name());
            report.checkbox("اخفاء الارصدة الصفرية", false);
            report.date("من تاريخ", date.toString());
            report.date("الي تاريخ", date.toString());
            report.show(button);
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(filters.get("dealerId"), input.party().id());
            Assert.assertEquals(filters.get("fromDate"), date.toString());
            Assert.assertEquals(filters.get("toDate"), date.toString());
            DealerStatementPeriodAssertions.verify(
                    report.allPages(10),
                    supplier,
                    button,
                    input.party().name(),
                    input.partyCode(),
                    input.notes(),
                    input.code(),
                    input.date(),
                    expected);
        }
    }
}
