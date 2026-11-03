/* شرح الملف: يجهز أمر بيع نقديًا مدفوعًا٣٤٥ دون صرف مخزون، ثم يراجع ظهوره كدفعة مقدمة لم تُستهلك في التقرير. يفصل فلتر العميل والعميل المخالف وحدود التاريخ. يثبت ظهور الأمر أولًا قبل أي استبعاد، ويحفظ دليل رصيد العميل للمقارنة مع مشكلة الأثر المالي المعروفة. */
package Invoice;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.Util.DocumentDates;
import TestSupport.ReportTableAssertions;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class AdvanceConsumptionReportContentTest extends SalesScenarioTest {
    private String code, dealer, otherDealer, date;
    private boolean sourceAttempted;
    private Object dealerId;

    protected SalesDocumentKind kind() {
        return SalesDocumentKind.ORDER;
    }

    private void prepareReport() {
        if (code != null) return;
        if (sourceAttempted)
            throw new IllegalStateException("لم يكتمل تجهيز أمر البيع النقدي؛ راجع الفشل الأول");
        sourceAttempted = true;
        var branch = BranchProfileReader.capture(driver, Duration.ofSeconds(30));
        Assert.assertEquals(branch.activityType(), ActivityType.PUBLIC);
        Assert.assertEquals(branch.taxPolicy(), TaxPolicy.NET_BASED);
        prepare("Cash");
        fill("picker");
        var invoice = save(false);
        assertStock("0");
        var stored = data.read(invoice);
        Assert.assertEquals(stored.get("paymentType"), "Cash");
        Assert.assertEquals(
                number(stored.get("paid")).compareTo(new java.math.BigDecimal("345")), 0);
        Assert.assertEquals(
                number(stored.get("net")).compareTo(new java.math.BigDecimal("345")), 0);
        io.qameta.allure.Allure.addAttachment(
                "أمر البيع النقدي ورصيد عميل التجربة",
                "application/json",
                org.json.simple.JSONValue.toJSONString(
                        Map.of("order", stored, "customer", data.read(customer))),
                ".json");
        String savedCode = stored.get("code").toString();
        date = stored.get("transactionDate").toString().substring(0, 10);
        dealer = customer.name();
        dealerId = customer.id();
        data.beginScenario();
        otherDealer = data.customer().name();
        code = savedCode;
    }

    private ReportCataloguePage open() {
        prepareReport();
        var report = new ReportCataloguePage(driver);
        try {
            report.open(
                    "sales-reports",
                    "تقارير المبيعات",
                    "تقرير استهلاك الدفعة المقدمة",
                    "advancePaymentConsumptionReport");
            report.choose("العميل", dealer);
            return report;
        } catch (RuntimeException | AssertionError failure) {
            report.close();
            throw failure;
        }
    }

    private void verify(ReportCataloguePage report) {
        Object requested =
                Plugin_ERP.Util.VueComponentAccess.execute(
                        driver,
                        """
                        const q=new URL(location.href).searchParams.get('q');
                        const p=JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(q),c=>c.charCodeAt(0))));
                        return p.dealerId??null;
                        """);
        Assert.assertEquals(requested, dealerId, "معرف العميل المرسل لتقرير الدفعة المقدمة");
        var cells = report.cells();
        Plugin_ERP.Util.PrintedInvoiceAssertions.Cell row;
        try {
            row = ReportTableAssertions.row(cells, code, "كود الحركة", "التاريخ", date);
        } catch (AssertionError missing) {
            throw new AssertionError(
                    "ADVANCE_CONSUMPTION_CASH_ORDER_MISSING: owned cash order paid345 net345 with"
                            + " unchanged stock verified; own customer selected but order row absent",
                    missing);
        }
        Assert.assertEquals(
                DocumentDates.parse(ReportTableAssertions.column(cells, row, "التاريخ")),
                LocalDate.parse(date));
        ReportTableAssertions.amount(cells, row, "دفعة مقدمة", "345");
        ReportTableAssertions.amount(cells, row, "رصيد الدفعة المقدمة", "345");
        ReportTableAssertions.amount(cells, row, "خصم الدفعة المقدمة", "0");
        ReportTableAssertions.amount(cells, row, "قيمة الاعمال المنفذة", "0");
        ReportTableAssertions.excludes(cells, otherDealer);
    }

    @Test
    public void cashOrderShowsPaidAdvanceAndFullUnconsumedBalance() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
        }
    }

    @Test
    public void conflictingCustomerExcludesPreviouslyVisibleCashOrder() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.choose("العميل", otherDealer);
            report.show("استعراض");
            ReportTableAssertions.excludesRow(report.cells(), code, "كود الحركة", "التاريخ", date);
        }
    }

    @Test
    public void earlierEndDateExcludesPreviouslyVisibleCashOrder() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.date("الى تاريخ", LocalDate.parse(date).minusDays(1).toString());
            report.show("استعراض");
            ReportTableAssertions.excludesRow(report.cells(), code, "كود الحركة", "التاريخ", date);
        }
    }

    @Test
    public void laterStartDateExcludesPreviouslyVisibleCashOrder() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.date("من تاريخ", LocalDate.parse(date).plusDays(1).toString());
            report.show("استعراض");
            ReportTableAssertions.excludesRow(report.cells(), code, "كود الحركة", "التاريخ", date);
        }
    }
}
