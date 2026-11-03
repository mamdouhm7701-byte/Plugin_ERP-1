/* شرح الملف: يجهز فاتورتي بيع لعميلين وصنفين مختلفين، ثم يراجع تقرير ركود الأصناف: الصنف والباركود والمخزن والعميل والمندوب وآخر تاريخ بيع وكمية٣ وقيمة٣٠٠ ويوم ركود واحد. يفصل فلتر العميل وتعارض المندوب واستبعاد التاريخ إلى حالات مستقلة. النطاق الحالي نشاط عام وضريبة على الصافي فقط. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BranchProfileReader;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.*;
import java.util.*;

public final class ItemStagnationReportContentTest extends SalesScenarioTest {
    private record Source(
            String item,
            String barcode,
            String customer,
            String agent,
            String store,
            LocalDate date) {}

    private Source owned, control;

    private Source sale() {
        marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
        var invoice = create("picker", "Credit", false);
        return new Source(
                item.name(),
                item.values().get("mainUnitBarcode").toString(),
                customer.name(),
                agent.name(),
                data.store(1).name(),
                LocalDate.parse(
                        data.read(invoice).get("transactionDate").toString().substring(0, 10)));
    }

    private void prepareReports() {
        if (owned != null) return;
        var branch = BranchProfileReader.capture(driver, Duration.ofSeconds(30));
        Assert.assertEquals(branch.activityType(), ActivityType.PUBLIC, "نطاق النشاط المؤهل");
        Assert.assertEquals(branch.taxPolicy(), TaxPolicy.NET_BASED, "نطاق سياسة الضريبة المؤهل");
        owned = sale();
        data.beginScenario();
        control = sale();
    }

    private ReportCataloguePage open(boolean selectItem) {
        prepareReports();
        var report = new ReportCataloguePage(driver);
        try {
            report.open(
                    "items-reports",
                    "تقارير الأصناف",
                    "تقرير ركود الاصناف",
                    "itemStagnationReport");
            report.choose("المخزن", owned.store());
            report.checkbox("اظهار جميع الاصناف", true);
            report.date("الى تاريخ", owned.date().plusDays(1).toString());
            if (selectItem) report.addItem(owned.item());
            return report;
        } catch (RuntimeException | AssertionError failure) {
            try {
                report.close();
            } catch (RuntimeException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    private void verify(ReportCataloguePage report) {
        verify(report, "1");
    }

    private void verify(ReportCataloguePage report, String days) {
        var cells = report.cells();
        var row = ReportTableAssertions.row(cells, owned.item(), "اسم الصنف");
        ReportTableAssertions.text(cells, row, "كود الصنف", owned.barcode());
        ReportTableAssertions.text(cells, row, "المخزن", owned.store());
        ReportTableAssertions.text(cells, row, "العميل", owned.customer());
        ReportTableAssertions.text(cells, row, "تاريخ اخر حركة", owned.date().toString());
        ReportTableAssertions.amount(cells, row, "الكمية", "3");
        ReportTableAssertions.amount(cells, row, "القيمة", "300");
        ReportTableAssertions.amount(cells, row, "مدة الركود (أيام)", days);
        ReportTableAssertions.labeledText(cells, "المندوب", owned.agent());
        for (String total : List.of("الاجمالي", "الاجمالي العام")) {
            ReportTableAssertions.total(cells, total, "الكمية", "3");
            ReportTableAssertions.total(cells, total, "القيمة", "300");
        }
        ReportTableAssertions.excludes(cells, control.item());
        ReportTableAssertions.excludes(cells, control.customer());
        ReportTableAssertions.excludes(cells, control.agent());
    }

    @Test
    public void selectedItemMatchesLastSaleIdentityQuantityValueDateAndOneStagnantDay() {
        try (var report = open(true)) {
            report.show("استعراض");
            verify(report);
        }
    }

    @Test
    public void customerFilterKeepsOwnSaleAndExcludesOtherCustomersItem() {
        try (var report = open(false)) {
            report.choose("العميل", owned.customer());
            report.show("استعراض");
            verify(report);
        }
    }

    @Test
    public void conflictingAgentAndSelectedItemExcludeBothSales() {
        try (var report = open(true)) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.choose("مندوب", control.agent());
            report.show("استعراض");
            for (String item : List.of(owned.item(), control.item()))
                ReportTableAssertions.excludes(report.cells(), item);
        }
    }

    @Test
    public void conflictingCustomerRemovesPreviouslyVisibleSelectedItem() {
        try (var report = open(true)) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.choose("العميل", control.customer());
            report.show("استعراض");
            ReportTableAssertions.excludes(report.cells(), owned.item());
            ReportTableAssertions.excludes(report.cells(), control.item());
        }
    }

    @Test
    public void earlierEndDateRemovesPreviouslyVisibleSale() {
        try (var report = open(true)) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.date("الى تاريخ", owned.date().minusDays(1).toString());
            report.show("استعراض");
            ReportTableAssertions.excludes(report.cells(), owned.item());
            ReportTableAssertions.excludes(report.cells(), control.item());
        }
    }

    @Test
    public void sameDayEndDateIncludesPreviouslyVisibleSale() {
        try (var report = open(true)) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.date("الى تاريخ", owned.date().toString());
            report.show("استعراض");
            Assert.assertTrue(
                    report.cells().stream().anyMatch(cell -> cell.text().equals(owned.item())),
                    "ITEM_STAGNATION_END_DAY_EXCLUDES_SAVED_SALE: selected end day equals the"
                            + " saved sale day; the same sale was visible with next-day end date");
            verify(report, "0");
        }
    }
}
