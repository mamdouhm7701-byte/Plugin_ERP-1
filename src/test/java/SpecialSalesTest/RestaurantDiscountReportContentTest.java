/* شرح الملف: يجهز فاتورة مطعم مقفولة بخصم١٠٪، ويراجع تقرير الخصم بقيمة١٠٠ وخصم١٠ وصافي قبل الضريبة٩٠ وضريبة١٣٫٥ وصافي١٠٣٫٥. يفصل فلتر العميل ونوع الخصم والعميل المخالف ونهاية الفترة. كل فلتر استبعاد يبدأ بإثبات ظهور الفاتورة، فلا ينجح تقرير فارغ بالخطأ. */
package SpecialSalesTest;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.*;
import Plugin_ERP.Util.VueComponentAccess;
import TestSupport.ReportTableAssertions;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class RestaurantDiscountReportContentTest extends SpecialSalesScenario {
    private SpecialSalesTestData.Record discount;
    private String code, date;
    private boolean sourceAttempted;

    protected SpecialSalesPage createPage() {
        return new RestaurantInvoicePage(driver);
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void scenario(java.lang.reflect.Method method) {
        if (!sourceAttempted) super.scenario(method);
    }

    private void prepareReport() {
        if (code != null) return;
        if (sourceAttempted)
            throw new IllegalStateException("لم يكتمل تجهيز فاتورة خصم المطعم؛ راجع الفشل الأول");
        sourceAttempted = true;
        var branch = BranchProfileReader.capture(driver, Duration.ofSeconds(30));
        Assert.assertEquals(branch.activityType(), ActivityType.RESTAURANT);
        Assert.assertEquals(branch.taxPolicy(), TaxPolicy.NET_BASED);
        Assert.assertFalse(
                Boolean.TRUE.equals(
                        VueComponentAccess.execute(
                                driver,
                                "return"
                                        + " erpVue.root().$store.getters['app/currentBranch'].enableAdditionalTax")));
        Object user =
                VueComponentAccess.execute(
                        driver, "return erpVue.root().$store.state.auth.profile.userId");
        discount =
                data.fixture(
                        "report-discount-ten",
                        "DiscountTypes",
                        SpecialSalesTestData.fields(
                                "percentage",
                                10,
                                "secretCode",
                                UUID.randomUUID().toString(),
                                "isActive",
                                true,
                                "users",
                                List.of(SpecialSalesTestData.fields("userId", user))));
        var payment = data.payment();
        restartPage();
        var restaurant = (RestaurantInvoicePage) page;
        String table = data.read(data.table()).get("code").toString();
        restaurant.type("داخلية");
        restaurant.selectTable(table);
        add();
        page.waitTotal("100");
        prepareSave();
        restaurant.hold();
        var held = saved();
        restaurant.type("داخلية");
        restaurant.selectTable(table);
        restaurant.awaitInvoice(held.id());
        page.notes(page.captureMarker());
        restaurant.openPayment();
        restaurant.chooseMovementDiscountType(discount.name());
        page.waitNet("103.5");
        Assert.assertEquals(
                page.document().get("discountTypeId"),
                discount.id(),
                "نوع الخصم المختار قبل الإقفال");
        page.addOtherPayment(payment.name(), "103.5");
        prepareSave();
        restaurant.payAndClose();
        var invoice = saved();
        var stored = data.read(invoice);
        Assert.assertEquals(stored.get("isComplete"), true);
        Assert.assertEquals(stored.get("isOnHold"), false);
        number(stored.get("total"), "100");
        number(stored.get("discountValue"), "10");
        number(stored.get("netBeforeTaxes"), "90");
        number(stored.get("totalTaxes"), "13.5");
        number(stored.get("net"), "103.5");
        number(stored.get("paid"), "103.5");
        io.qameta.allure.Allure.addAttachment(
                "فاتورة خصم المطعم المحفوظة قبل التقرير",
                "application/json",
                org.json.simple.JSONValue.toJSONString(
                        Map.of("expectedDiscountTypeId", discount.id(), "stored", stored)),
                ".json");
        code = stored.get("code").toString();
        date = stored.get("transactionDate").toString().substring(0, 10);
    }

    private ReportCataloguePage open() {
        prepareReport();
        var report = new ReportCataloguePage(driver);
        try {
            report.open(
                    "sales-reports", "تقارير المبيعات", "تقرير خصومات المطاعم", "restaurantReport");
            report.choose("العميل", customer.name());
            return report;
        } catch (RuntimeException | AssertionError failure) {
            report.close();
            throw failure;
        }
    }

    private void verify(ReportCataloguePage report) {
        Object dealer =
                VueComponentAccess.execute(
                        driver,
                        """
                        const q=new URL(location.href).searchParams.get('q');
                        const p=JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(q),c=>c.charCodeAt(0))));
                        return p.dealerId??null;
                        """);
        Assert.assertEquals(dealer, customer.id(), "معرف عميل التجربة المرسل للتقرير");
        var cells = report.cells();
        Plugin_ERP.Util.PrintedInvoiceAssertions.Cell row;
        try {
            row = ReportTableAssertions.row(cells, code, "رقم الفاتورة");
        } catch (AssertionError missing) {
            throw new AssertionError(
                    "RESTAURANT_DISCOUNT_REPORT_SAVED_INVOICE_MISSING: own paid closed invoice100"
                            + " discount10 VAT13.5 net103.5 verified; own customer selected but invoice"
                            + " row absent",
                    missing);
        }
        ReportTableAssertions.text(cells, row, "اسم الخصم", discount.name());
        for (var amount :
                Map.of(
                                "قيمة الفاتورة",
                                "100",
                                "قيمة الخصم",
                                "10",
                                "الصافي قبل الضريبة",
                                "90",
                                "الضريبة",
                                "13.5",
                                "صافي الفاتورة",
                                "103.5")
                        .entrySet()) {
            ReportTableAssertions.amount(cells, row, amount.getKey(), amount.getValue());
            ReportTableAssertions.total(
                    cells, "الإجمالى العام", amount.getKey(), amount.getValue());
        }
    }

    @Test
    public void selectedCustomerShowsClosedDiscountInvoiceAmountsAndTotals() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
        }
    }

    @Test
    public void selectedDiscountTypeShowsItsClosedInvoice() {
        try (var report = open()) {
            report.choose("نوع الخصم", discount.name());
            report.show("استعراض");
            verify(report);
        }
    }

    @Test
    public void conflictingCustomerRemovesPreviouslyVisibleDiscountInvoice() {
        prepareReport();
        var other = data.registeredCustomer();
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.choose("العميل", other.name());
            report.show("استعراض");
            ReportTableAssertions.excludes(report.cells(), discount.name());
        }
    }

    @Test
    public void earlierEndDateRemovesPreviouslyVisibleDiscountInvoice() {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.text("الي تاريخ", LocalDate.parse(date).minusDays(1) + " 23:59");
            report.show("استعراض");
            ReportTableAssertions.excludes(report.cells(), discount.name());
        }
    }
}
