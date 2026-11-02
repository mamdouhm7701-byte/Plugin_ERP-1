/* شرح الملف: ثماني حالات مستقلة تجمع فلتر المتعامل مع المندوب في كشف العميل والمورد، تفصيليًا وإجماليًا. تستخدم متعاملين ومندوبين مرتبطين بوضوح: المتوافق يعرض السند وأرقامه، والمختلف يستبعده. بيانات كل نوع ثابتة للقراءة داخل المجموعة فقط، والتنظيف مرة بعد انتهائها. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;
import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;

import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class DealerStatementAgentFilterTest extends FinancialScenarioTest {
    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;
    private final Map<Boolean, Inputs> fixtures = new HashMap<>();

    private record Inputs(
            FinancialTestData.Record target,
            FinancialTestData.Record source,
            FinancialTestData.Record agent,
            FinancialTestData.Record otherAgent,
            String notes,
            String controlName,
            String controlNotes) {}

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
        // Keep the last written movement kind for the inherited capture/cleanup callbacks.
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        if (!fixtures.isEmpty()) super.newFinancialScenario();
        var agent = data.agent(supplier);
        new FinancialDealerFixtures(data).create(supplier, 1, agent);
        prepare(false);
        fill("100.25", false, false);
        var source = persist(false, "100.25");
        var target = party;
        String notes = expectedNotes;
        data.beginScenario();
        marker = "QA-FM-" + UUID.randomUUID().toString().substring(0, 12);
        expectedNotes = marker;
        var otherAgent = data.agent(supplier);
        Assert.assertNotEquals(agent.id(), otherAgent.id(), "مندوب مستقل لبيانات المقارنة");
        new FinancialDealerFixtures(data).create(supplier, 1, otherAgent);
        prepare(false);
        fill("40", false, false);
        persist(false, "40");
        var result =
                new Inputs(target, source, agent, otherAgent, notes, party.name(), expectedNotes);
        fixtures.put(supplier, result);
        return result;
    }

    @DataProvider
    public Object[][] reportViews() {
        return new Object[][] {
            {false, "تفصيلي"}, {false, "إجمالي"}, {true, "تفصيلي"}, {true, "إجمالي"}
        };
    }

    @Test(dataProvider = "reportViews")
    public void matchingMasterAgentIncludesOnlyTheOwnedMovement(boolean supplier, String button) {
        review(supplier, button, true);
    }

    @Test(dataProvider = "reportViews")
    public void conflictingMasterAgentExcludesTheOwnedMovement(boolean supplier, String button) {
        review(supplier, button, false);
    }

    private void review(boolean supplier, String button, boolean matched) {
        var input = inputs(supplier);
        Allure.parameter("المتعامل", supplier ? "المورد" : "العميل");
        Allure.parameter("طريقة العرض", button);
        Allure.parameter("اختيار المندوب", matched ? "المندوب المرتبط بالمتعامل" : "مندوب آخر");
        var target = data.read(input.target());
        Assert.assertEquals(
                target.get("agentId"), input.agent().id(), "ربط المتعامل الثابت بالمندوب لم يتغير");
        var source = data.read(input.source());
        Assert.assertEquals(source.get("agentId"), input.agent().id(), "مندوب السند المحفوظ");
        TestSupport.DecimalAmountAssertions.amount(source.get("value"), "100.25");
        var chosen = matched ? input.agent() : input.otherAgent();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير كشف حساب الموردين" : "تقرير كشف حساب العملاء",
                    supplier ? "supplierAccountStatement" : "customerAccountStatement");
            report.choose(supplier ? "المورد" : "العميل", input.target().name());
            report.choose("مندوب", chosen.name());
            report.show(button);
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(filters.get("dealerId"), input.target().id());
            Assert.assertEquals(filters.get("agentId"), chosen.id());
            var cells = report.allPages(10);
            ReportTableAssertions.excludes(cells, input.controlName());
            ReportTableAssertions.excludes(cells, input.controlNotes());
            if (!matched) {
                ReportTableAssertions.excludes(cells, input.notes());
                ReportTableAssertions.excludes(cells, input.target().name());
                return;
            }
            boolean detail = "تفصيلي".equals(button);
            Cell row =
                    detail
                            ? ReportTableAssertions.row(cells, input.notes(), "الملاحظات")
                            : ReportTableAssertions.row(
                                    cells,
                                    input.target().name(),
                                    supplier ? "إسم المورد" : "إسم العميل");
            ReportTableAssertions.text(
                    cells,
                    row,
                    detail ? "كود الحركة" : supplier ? "رقم المورد" : "رقم العميل",
                    (detail ? source : target).get("code").toString());
            String debit = supplier ? "100.25" : "0";
            String credit = supplier ? "0" : "100.25";
            String balance = supplier ? "100.25" : "-100.25";
            ReportTableAssertions.amount(cells, row, "مدين", debit);
            ReportTableAssertions.amount(cells, row, "دائن", credit);
            ReportTableAssertions.amount(cells, row, "الرصيد", balance);
            for (String total :
                    detail ? List.of("الإجمالى", "إجمالي الفترة") : List.of("الاجمالي")) {
                ReportTableAssertions.total(cells, total, "مدين", debit);
                ReportTableAssertions.total(cells, total, "دائن", credit);
                ReportTableAssertions.total(cells, total, "الرصيد", balance);
            }
        }
    }
}
