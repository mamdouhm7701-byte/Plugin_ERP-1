/* شرح الملف: ثلاث حالات مستقلة لتقرير بيانات عملاء نقاط البيع: مطابقة الكود والاسم والجوال والتاريخ والملاحظات والأرقام، واستبعاد العميل الآخر بفلتر الجوال، وعدم عرض فاتورة عند تعارض كودها مع جوال الفاتورة الأخرى. تُجهز فاتورتان للقراءة وتُنظفان بعد المجموعة. المندوب غير مختار، والعنوان لا يظهر كعمود في هذا التقرير. */
package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.*;
import TestSupport.ReportTableAssertions;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public final class PointCustomerReportContentTest extends SpecialSalesScenario {
    private record Source(String code, String name, String phone, String notes, String date) {}

    private Source owned, control;
    private String beforeTax, vat, net;

    protected SpecialSalesPage createPage() {
        return new PointOfSalePage(driver);
    }

    @Override
    @BeforeMethod(alwaysRun = true)
    public void scenario(java.lang.reflect.Method method) {
        if (control == null) super.scenario(method);
        else requirePreparedSession();
    }

    private void prepareReports() {
        if (control != null) return;
        var expected =
                Plugin_ERP.Business.Calculator.BranchInvoiceCalculator.calculate(
                        List.of(
                                new Plugin_ERP.Business.Calculator.PolicyInvoiceLine(
                                        "point-contact-line",
                                        java.math.BigDecimal.ONE,
                                        new java.math.BigDecimal("100"),
                                        java.math.BigDecimal.ZERO,
                                        Plugin_ERP.Models.DiscountType.VALUE,
                                        !Boolean.TRUE.equals(item.values().get("isTaxable")))),
                        Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                                        driver, java.time.Duration.ofSeconds(30))
                                .taxPolicy(),
                        2,
                        Plugin_ERP.Business.Calculator.BranchInvoiceCalculator.TaxRounding.INVOICE);
        beforeTax = expected.getBeforeTax().toPlainString();
        vat = expected.getTax().toPlainString();
        net = expected.getNet().toPlainString();
        owned = createContact();
        control = createContact();
    }

    private Source createContact() {
        var payment = data.payment();
        restartPage();
        add();
        page.waitNet(net);
        String name = "QA-SP-contact-" + UUID.randomUUID().toString().substring(0, 12);
        String phone =
                "05"
                        + String.format(
                                "%08d",
                                java.util.concurrent.ThreadLocalRandom.current()
                                        .nextInt(100000000));
        ((PointOfSalePage) page).customerContact(name, phone, "QA-SP-owned-address");
        Assert.assertTrue(
                page.document().get("agentId") == null
                        || page.document().get("agentId").toString().isBlank(),
                "الحالة تراجع عمود مندوب فارغ لأن الفاتورة دون مندوب");
        ((PointOfSalePage) page).openPayment();
        page.addOtherPayment(payment.name(), net);
        prepareSave();
        page.save();
        var invoice = saved();
        var source = data.read(invoice);
        if (!Objects.equals(source.get("dealerId"), customer.id())) {
            var generated =
                    new SpecialSalesTestData.Record(
                            "Customers",
                            source.get("dealerId"),
                            name,
                            new LinkedHashMap<>(Map.of("arabicName", name)));
            var stored = data.read(generated);
            Assert.assertNotNull(stored);
            Assert.assertEquals(stored.get("arabicName"), name, "ملكية العميل المنشأ من الفاتورة");
            data.track("Customers", generated.id(), name, stored);
            // Keep the child last so reverse cleanup deletes its invoice before its generated
            // customer.
            data.track(invoice.endpoint(), invoice.id(), invoice.name(), invoice.values());
        }
        Assert.assertEquals(source.get("dealerPhone"), phone, "جوال الفاتورة المحفوظ");
        return new Source(
                source.get("code").toString(),
                name,
                phone,
                invoice.name(),
                source.get("transactionDate").toString().substring(0, 10));
    }

    @Test
    public void codeAndPhoneMatchContactIdentityDateNotesAndInvoiceAmounts() {
        prepareReports();
        try (var report = openReport()) {
            report.text("هاتف العميل", owned.phone());
            report.code(owned.code());
            report.show("استعراض");
            assertOwnedRow(report);
        }
    }

    @Test
    public void matchingPhoneKeepsOwnInvoiceAndExcludesOtherContact() {
        prepareReports();
        try (var report = openReport()) {
            report.text("هاتف العميل", owned.phone());
            report.show("استعراض");
            assertOwnedRow(report);
        }
    }

    @Test
    public void conflictingPhoneAndInvoiceCodeExcludeBothContactRows() {
        prepareReports();
        try (var report = openReport()) {
            report.text("هاتف العميل", control.phone());
            report.code(owned.code());
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, owned.name());
            ReportTableAssertions.excludes(cells, control.name());
            ReportTableAssertions.excludes(cells, owned.notes());
            ReportTableAssertions.excludes(cells, control.notes());
        }
    }

    private ReportCataloguePage openReport() {
        var report = new ReportCataloguePage(driver);
        report.open(
                "customers-and-suppliers",
                "تقارير العملاء والموردين",
                "بيانات العملاء المضافة بفاتورة نقاط بيع",
                "salesPointsDealerDataReport");
        return report;
    }

    private void assertOwnedRow(ReportCataloguePage report) {
        var cells = report.cells();
        ReportTableAssertions.excludes(cells, control.name());
        ReportTableAssertions.excludes(cells, control.notes());
        var row = ReportTableAssertions.row(cells, owned.name(), "العميل");
        ReportTableAssertions.text(cells, row, "الكود", owned.code());
        ReportTableAssertions.text(cells, row, "رقم الهاتف", owned.phone());
        ReportTableAssertions.text(cells, row, "التاريخ", owned.date());
        ReportTableAssertions.text(cells, row, "الملاحظات", owned.notes());
        ReportTableAssertions.blank(cells, row, "المندوب");
        ReportTableAssertions.amount(cells, row, "الصافى قبل الضريبة", beforeTax);
        ReportTableAssertions.amount(cells, row, "الضريبه", vat);
        ReportTableAssertions.amount(cells, row, "الاجمالي", net);
    }
}
