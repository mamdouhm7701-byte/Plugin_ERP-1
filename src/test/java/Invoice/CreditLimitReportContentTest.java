/* شرح الملف: يراجع عميلًا رصيده أكبر من الحد الائتماني، وعميلًا أقل من الحد، وعميلًا متجاوزًا يتبع مندوبًا آخر. يطابق كود العميل واسمه ورصيده وحده، ثم يختبر فلتر المندوب بحالة مستقلة. تُستبعد حالة مساواة الرصيد بالحد في التقرير العام وفلتر المندوب. تُجهز الفواتير مرة واحدة للمراجعتين وتُنظف بعدها. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import TestSupport.ReportTableAssertions;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.UUID;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class CreditLimitReportContentTest extends SalesScenarioTest {
    private record Source(String name, String code, String agent, String limit, String balance) {}

    private Source exceeded, belowLimit, equalToLimit, otherAgent;
    private final java.util.List<SalesTestData.Record> invoices = new java.util.ArrayList<>();
    private final java.util.List<SalesTestData.Record> customers = new java.util.ArrayList<>();

    private void prepareReports() {
        if (otherAgent != null) return;
        exceeded = createCustomer("100", null);
        var selectedAgent = data.agent();
        data.beginScenario();
        belowLimit = createCustomer("1000", selectedAgent);
        data.beginScenario();
        equalToLimit = createCustomer(salesNet("300"), selectedAgent);
        data.beginScenario();
        otherAgent = createCustomer("50", null);
    }

    private Source createCustomer(String limit, SalesTestData.Record linkedAgent) {
        marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
        invoices.add(create("picker", "Credit", false));
        customers.add(customer);
        String balance = salesNet("300");
        var selectedAgent = linkedAgent == null ? data.agent() : linkedAgent;
        var values = new LinkedHashMap<String, Object>(data.read(customer));
        Assert.assertEquals(values.get("arabicName"), customer.name());
        exactBalance(values, balance);
        values.put("creditLimit", new BigDecimal(limit));
        values.put("agentId", selectedAgent.id());
        data.call("update", "Customers", values);
        var saved = data.read(customer);
        Assert.assertEquals(saved.get("agentId"), selectedAgent.id(), "مندوب العميل المحفوظ");
        Assert.assertEquals(
                new BigDecimal(saved.get("creditLimit").toString())
                        .compareTo(new BigDecimal(limit)),
                0,
                "الحد الائتماني المحفوظ");
        exactBalance(saved, balance);
        return new Source(
                customer.name(),
                values.get("code").toString(),
                selectedAgent.name(),
                limit,
                balance);
    }

    private void exactBalance(java.util.Map<String, Object> saved, String expected) {
        Assert.assertEquals(
                customerBalance(saved).compareTo(new BigDecimal(expected)),
                0,
                "رصيد العميل يطابق الفاتورة الآجلة ولا يتغير بتعديل الحد والمندوب");
    }

    @Test
    public void globalReportShowsExceededCustomersAndExcludesBelowLimitCustomer() {
        prepareReports();
        try (var report = openReport()) {
            report.show("استعراض");
            assertRow(report, exceeded);
            assertRow(report, otherAgent);
            ReportTableAssertions.excludes(report.cells(), belowLimit.name());
            ReportTableAssertions.excludes(report.cells(), equalToLimit.name());
        }
    }

    @Test
    public void agentFilterShowsLinkedExceededCustomerAndExcludesOtherAgent() {
        prepareReports();
        try (var report = openReport()) {
            report.choose("مندوب", exceeded.agent());
            report.show("استعراض");
            assertRow(report, exceeded);
            ReportTableAssertions.excludes(report.cells(), belowLimit.name());
            ReportTableAssertions.excludes(report.cells(), equalToLimit.name());
            ReportTableAssertions.excludes(report.cells(), otherAgent.name());
        }
    }

    private ReportCataloguePage openReport() {
        var report = new ReportCataloguePage(driver);
        report.open(
                "customers-and-suppliers",
                "تقارير العملاء والموردين",
                "العملاء اللذين تعدو الحد الإئتماني",
                "customersWithLimitExceededReport");
        return report;
    }

    private void assertRow(ReportCataloguePage report, Source source) {
        var cells = report.cells();
        var row = ReportTableAssertions.row(cells, source.name(), "اسم العميل");
        ReportTableAssertions.text(cells, row, "كود العميل", source.code());
        ReportTableAssertions.amount(cells, row, "رصيد العميل", source.balance());
        ReportTableAssertions.amount(cells, row, "الحد الإئتماني", source.limit());
    }

    @Override
    @org.testng.annotations.AfterClass(alwaysRun = true)
    public void retrySalesCleanup() {
        // Customer assignment adds a dependency that the legacy reverse creation order lacks.
        // Preserve journals and stop if an owned child cannot be removed.
        for (var invoice : invoices.reversed()) data.deleteOwned(invoice);
        for (var customer : customers.reversed()) data.deleteOwned(customer);
        super.retrySalesCleanup();
    }
}
