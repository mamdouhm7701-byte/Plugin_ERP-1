/* شرح الملف: ست عشرة حالة مستقلة لفلتر المنطقة والمتعامل الرئيسي مع العميل والمورد، تفصيليًا وإجماليًا. تطابق الروابط المحفوظة واسم المنطقة والأرقام، وتستبعد البيانات المخالفة. بيانات المتعاملين ثابتة داخل المجموعة والتنظيف بعد نهايتها. */
package FinancialMovementsTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.FinancialMovements.*;

import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class DealerStatementGroupingFilterTest extends FinancialScenarioTest {
    enum Grouping {
        AREA("المناطق", "areaId"),
        MAIN_DEALER("المتعامل الرئيسي", "mainDealerId");
        final String label, parameter;

        Grouping(String label, String parameter) {
            this.label = label;
            this.parameter = parameter;
        }

        public String toString() {
            return label;
        }
    }

    private FinancialMovementKind selected = FinancialMovementKind.RECEIPT;
    private final Map<Boolean, Inputs> fixtures = new HashMap<>();

    private record Inputs(
            FinancialTestData.Record party,
            FinancialTestData.Record source,
            FinancialDealerFixtures.Links targetLinks,
            FinancialDealerFixtures.Links controlLinks,
            String partyCode,
            String sourceCode,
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

    private FinancialDealerFixtures.Links links(boolean supplier) {
        return new FinancialDealerFixtures.Links(
                null,
                data.fixture("report-area", "Areas", FinancialTestData.fields()),
                data.fixture(
                        "report-main",
                        "MainDealers",
                        FinancialTestData.fields("type", supplier ? "Suppliers" : "Customers")));
    }

    private Inputs inputs(boolean supplier) {
        if (fixtures.containsKey(supplier)) return fixtures.get(supplier);
        selected = supplier ? FinancialMovementKind.PAYMENT : FinancialMovementKind.RECEIPT;
        if (!fixtures.isEmpty()) super.newFinancialScenario();
        var targetLinks = links(supplier);
        new FinancialDealerFixtures(data).createWithLinks(supplier, 1, targetLinks);
        prepare(false);
        fill("100.25", false, false);
        var source = persist(false, "100.25");
        var target = party;
        String partyCode = data.read(target).get("code").toString();
        String sourceCode = data.read(source).get("code").toString();
        String notes = expectedNotes;
        data.beginScenario();
        marker = "QA-FM-" + UUID.randomUUID().toString().substring(0, 12);
        expectedNotes = marker;
        var controlLinks = links(supplier);
        Assert.assertNotEquals(targetLinks.area().id(), controlLinks.area().id());
        Assert.assertNotEquals(targetLinks.mainDealer().id(), controlLinks.mainDealer().id());
        new FinancialDealerFixtures(data).createWithLinks(supplier, 1, controlLinks);
        prepare(false);
        fill("40", false, false);
        persist(false, "40");
        var result =
                new Inputs(
                        target,
                        source,
                        targetLinks,
                        controlLinks,
                        partyCode,
                        sourceCode,
                        notes,
                        party.name(),
                        expectedNotes);
        fixtures.put(supplier, result);
        return result;
    }

    @DataProvider
    public Object[][] reportGroups() {
        var rows = new ArrayList<Object[]>();
        for (boolean supplier : new boolean[] {false, true})
            for (String button : List.of("تفصيلي", "إجمالي"))
                for (Grouping group : Grouping.values())
                    rows.add(new Object[] {supplier, button, group});
        return rows.toArray(Object[][]::new);
    }

    @Test(dataProvider = "reportGroups")
    public void matchingGroupReturnsOwnedDealerRegionAndCorrectAmounts(
            boolean supplier, String button, Grouping group) {
        review(supplier, button, group, true);
    }

    @Test(dataProvider = "reportGroups")
    public void conflictingGroupExcludesOwnedDealerMovement(
            boolean supplier, String button, Grouping group) {
        review(supplier, button, group, false);
    }

    private void review(boolean supplier, String button, Grouping group, boolean matched) {
        var input = inputs(supplier);
        var links = matched ? input.targetLinks() : input.controlLinks();
        var chosen = group == Grouping.AREA ? links.area() : links.mainDealer();
        Allure.parameter("المتعامل", supplier ? "المورد" : "العميل");
        Allure.parameter("طريقة العرض", button);
        Allure.parameter("الفلتر", group.label);
        Allure.parameter(
                "قيمة الفلتر", matched ? "مطابقة لبيانات المتعامل" : "مختلفة عن بيانات المتعامل");
        var stored = data.read(input.party());
        Assert.assertEquals(stored.get("areaId"), input.targetLinks().area().id());
        Assert.assertEquals(stored.get("mainDealerId"), input.targetLinks().mainDealer().id());
        TestSupport.DecimalAmountAssertions.amount(
                data.read(input.source()).get("value"), "100.25");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    supplier ? "تقرير كشف حساب الموردين" : "تقرير كشف حساب العملاء",
                    supplier ? "supplierAccountStatement" : "customerAccountStatement");
            report.choose(supplier ? "المورد" : "العميل", input.party().name());
            report.choose(group.label, chosen.name());
            report.show(button);
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(filters.get("dealerId"), input.party().id());
            Assert.assertEquals(filters.get(group.parameter), chosen.id());
            Assert.assertNull(filters.get(group == Grouping.AREA ? "mainDealerId" : "areaId"));
            var cells = report.allPages(10);
            ReportTableAssertions.excludes(cells, input.controlName());
            ReportTableAssertions.excludes(cells, input.controlNotes());
            if (!matched) {
                ReportTableAssertions.excludes(cells, input.party().name());
                ReportTableAssertions.excludes(cells, input.notes());
                return;
            }
            boolean detail = "تفصيلي".equals(button);
            var row =
                    detail
                            ? ReportTableAssertions.row(cells, input.notes(), "الملاحظات")
                            : ReportTableAssertions.row(
                                    cells,
                                    input.party().name(),
                                    supplier ? "إسم المورد" : "إسم العميل");
            ReportTableAssertions.text(
                    cells,
                    row,
                    detail ? "كود الحركة" : supplier ? "رقم المورد" : "رقم العميل",
                    detail ? input.sourceCode() : input.partyCode());
            if (detail)
                ReportTableAssertions.labeledText(
                        cells, "المنطقة", input.targetLinks().area().name());
            else
                ReportTableAssertions.text(
                        cells, row, "المنطقة", input.targetLinks().area().name());
            String debit = supplier ? "100.25" : "0", credit = supplier ? "0" : "100.25";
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
