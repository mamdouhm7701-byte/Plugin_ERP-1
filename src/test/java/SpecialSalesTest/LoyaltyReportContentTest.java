/* شرح الملف: يجهز بيعين بهاتفين خاصين بالتجربة، ويحسب النقاط من إعدادات الولاء المقروءة دون تغييرها. يراجع كشف الهاتف بكود الحركة والتاريخ والملاحظات وقيمة البيع والنقاط والرصيد والإجماليات، ويفصل فلتر الكود وتعارض الهاتف والتاريخ لحالات مستقلة. ينظف الفواتير ويثبت رجوع نقاط الهاتفين للصفر قبل إنهاء التجربة. */
package SpecialSalesTest;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.*;
import Plugin_ERP.Util.VueComponentAccess;
import TestSupport.*;
import java.math.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class LoyaltyReportContentTest extends SpecialSalesScenario {
    private record Source(String phone, String code, String notes, String date) {}

    private final List<String> phones = new ArrayList<>();
    private Source own, control;
    private OwnedBranchOptions options;
    private Path ledger;
    private BigDecimal expectedPoints, expectedAmount;
    private boolean sourceAttempted;

    protected SpecialSalesPage createPage() {
        return new PointOfSalePage(driver);
    }

    @BeforeMethod(alwaysRun = true)
    @Override
    public void scenario(java.lang.reflect.Method method) {
        if (own == null) super.scenario(method);
    }

    private void prepareReports() throws Exception {
        if (own != null && control != null) return;
        if (sourceAttempted)
            throw new IllegalStateException(
                    "تجهيز تجربة الولاء لم يكتمل؛ راجع فشل التجهيز الأول وسجلات الاسترجاع");
        sourceAttempted = true;
        var branch = BranchProfileReader.capture(driver, Duration.ofSeconds(30));
        Assert.assertEquals(branch.activityType(), ActivityType.PUBLIC);
        Assert.assertEquals(branch.taxPolicy(), TaxPolicy.ITEM_BASED);
        Assert.assertEquals(
                data.read(item).get("isTaxable"), false, "الصنف المعفى في سياسة الأصناف");
        options = new OwnedBranchOptions(driver, Map.of("enableLoyaltyPointsSystem", true));
        var rules =
                (Map<?, ?>)
                        VueComponentAccess.executeAsync(
                                driver,
                                """
                                const done=arguments[arguments.length-1];
                                erpVue.root().$store.dispatch('app/get',{url:'LoyaltyPoints/@current'}).then(raw=>{
                                  const v=raw?.data||raw;done(Object.fromEntries(['collectAmount','collectPoints','replaceAmount','replacePoints'].map(k=>[k,v?.[k]??null])));
                                },()=>done({}));
                                """);
        BigDecimal collectAmount = positive(rules.get("collectAmount"));
        expectedPoints =
                new BigDecimal("1000")
                        .multiply(positive(rules.get("collectPoints")))
                        .divide(collectAmount, MathContext.DECIMAL128);
        expectedAmount =
                expectedPoints
                        .multiply(positive(rules.get("replaceAmount")))
                        .divide(positive(rules.get("replacePoints")), MathContext.DECIMAL128);
        Assert.assertTrue(
                expectedPoints.stripTrailingZeros().scale() <= 0,
                "نطاق الحالة يحتاج نقاطًا صحيحة لتجنب افتراض قاعدة تقريب غير معتمدة");
        io.qameta.allure.Allure.addAttachment(
                "إعدادات النقاط المقروءة والحساب المستقل",
                "application/json",
                org.json.simple.JSONValue.toJSONString(
                        Map.of(
                                "rules",
                                rules,
                                "invoice",
                                1000,
                                "points",
                                expectedPoints,
                                "amount",
                                expectedAmount)),
                ".json");
        ledger = Path.of("target/posting-recovery/loyalty-report-" + UUID.randomUUID() + ".json");
        own = sell();
        control = sell();
    }

    private BigDecimal positive(Object value) {
        Assert.assertNotNull(value, "إعداد الولاء المطلوب غير موجود");
        BigDecimal result = new BigDecimal(value.toString());
        Assert.assertTrue(result.signum() > 0, "إعداد نقاط الولاء المطلوب موجب");
        return result;
    }

    private Source sell() throws Exception {
        String phone;
        do {
            phone =
                    "05"
                            + String.format(
                                    "%08d",
                                    java.util.concurrent.ThreadLocalRandom.current()
                                            .nextInt(100000000));
        } while (phones.contains(phone));
        var before = points(phone);
        number(before.get("points"), "0");
        number(before.get("amount"), "0");
        phones.add(phone);
        journal();
        var payment = data.payment();
        restartPage();
        add();
        page.quantity(item.name(), "10");
        page.waitNet("1000");
        ((PointOfSalePage) page).customerContact(customer.name(), phone, "QA-SP-owned-loyalty");
        ((PointOfSalePage) page).openPayment();
        page.addOtherPayment(payment.name(), "1000");
        prepareSave();
        page.save();
        var invoice = saved();
        var stored = data.read(invoice);
        number(stored.get("net"), "1000");
        if (!Objects.equals(stored.get("dealerId"), customer.id())) {
            var generated =
                    new SpecialSalesTestData.Record(
                            "Customers",
                            stored.get("dealerId"),
                            customer.name(),
                            Map.of("arabicName", customer.name()));
            var actual = data.read(generated);
            Assert.assertEquals(actual.get("arabicName"), customer.name());
            data.track("Customers", generated.id(), customer.name(), actual);
            data.track(invoice.endpoint(), invoice.id(), invoice.name(), invoice.values());
        }
        var balance = points(phone);
        number(balance.get("points"), expectedPoints.toPlainString());
        number(balance.get("amount"), expectedAmount.toPlainString());
        return new Source(
                phone,
                stored.get("code").toString(),
                invoice.name(),
                stored.get("transactionDate").toString().substring(0, 10));
    }

    private void journal() throws Exception {
        var profile = BranchProfiles.selected().orElseThrow();
        FixtureJournals.write(
                ledger,
                phones.stream()
                        .map(
                                phone ->
                                        Map.of(
                                                "kind",
                                                "OWNED_LOYALTY_REPORT",
                                                "origin",
                                                profile.expected().origin(),
                                                "branchId",
                                                profile.expected().branchId(),
                                                "phone",
                                                phone))
                        .toList());
    }

    private Map<?, ?> points(String phone) {
        var value =
                (Map<?, ?>)
                        VueComponentAccess.executeAsync(
                                driver,
                                """
                                const done=arguments[arguments.length-1];
                                erpVue.root().$store.dispatch('app/get',{url:'PhoneLoyaltyPoints/phone-loyalty-points?phone='+encodeURIComponent(arguments[0])})
                                  .then(raw=>{const v=raw?.data||raw;done({points:v?.points??0,amount:v?.amount??0})},
                                    e=>done({error:true,status:e?.response?.status||e?.status||0}));
                                """,
                                phone);
        if (Boolean.TRUE.equals(value.get("error"))) {
            if (Integer.valueOf(404).equals(value.get("status")))
                return Map.of("points", 0, "amount", 0);
            throw new IllegalStateException("تعذر التحقق من رصيد نقاط هاتف التجربة");
        }
        return value;
    }

    private ReportCataloguePage open() throws Exception {
        prepareReports();
        var report = new ReportCataloguePage(driver);
        try {
            report.open(
                    "customers-and-suppliers",
                    "تقارير العملاء والموردين",
                    "كشف حساب نقاط ولاء",
                    "loyaltyAccountStatementReport");
            report.text("هاتف العميل", own.phone());
            return report;
        } catch (RuntimeException | AssertionError failure) {
            report.close();
            throw failure;
        }
    }

    private void verify(ReportCataloguePage report) {
        var cells = report.cells();
        var row = ReportTableAssertions.row(cells, own.notes(), "الملاحظات");
        ReportTableAssertions.text(cells, row, "الكود", own.code());
        ReportTableAssertions.text(cells, row, "التاريخ", own.date());
        ReportTableAssertions.text(cells, row, "نوع الحركة", "مبيعات");
        ReportTableAssertions.amount(cells, row, "قيمة الفاتورة", "1000");
        ReportTableAssertions.amount(cells, row, "النقاط المكتسبة", expectedPoints.toPlainString());
        ReportTableAssertions.amount(cells, row, "النقاط المستخدمة", "0");
        ReportTableAssertions.amount(cells, row, "الرصيد", expectedPoints.toPlainString());
        for (String total : List.of("الاجمالي", "الاجمالي العام")) {
            ReportTableAssertions.total(cells, total, "قيمة الفاتورة", "1000");
            ReportTableAssertions.total(
                    cells, total, "النقاط المكتسبة", expectedPoints.toPlainString());
            ReportTableAssertions.total(cells, total, "الرصيد", expectedPoints.toPlainString());
        }
        ReportTableAssertions.excludes(cells, control.notes());
    }

    @Test
    public void phoneStatementMatchesOwnInvoicePointsBalanceAndTotals() throws Exception {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
        }
    }

    @Test
    public void matchingPhoneAndTransactionCodeKeepExactMovement() throws Exception {
        try (var report = open()) {
            report.text("كود الحركة", own.code());
            report.show("استعراض");
            verify(report);
        }
    }

    @Test
    public void conflictingPhoneAndOtherTransactionCodeExcludeBothInvoices() throws Exception {
        try (var report = open()) {
            report.text("كود الحركة", control.code());
            report.show("استعراض");
            ReportTableAssertions.excludes(report.cells(), own.notes());
            ReportTableAssertions.excludes(report.cells(), control.notes());
        }
    }

    @Test
    public void earlierEndDateExcludesPreviouslyVisiblePointsMovement() throws Exception {
        try (var report = open()) {
            report.show("استعراض");
            verify(report);
            report.close();
            report.date("الى تاريخ", LocalDate.parse(own.date()).minusDays(1).toString());
            report.show("استعراض");
            ReportTableAssertions.excludes(report.cells(), own.notes());
            ReportTableAssertions.excludes(report.cells(), control.notes());
        }
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void cleanup() {
        super.cleanup();
        try {
            for (String phone : phones) {
                var remaining = points(phone);
                number(remaining.get("points"), "0");
                number(remaining.get("amount"), "0");
            }
            if (ledger != null) FixtureJournals.write(ledger, List.of());
        } catch (Exception failure) {
            throw new IllegalStateException(
                    "لم يكتمل استرجاع تجربة الولاء؛ سجل الهواتف محفوظ", failure);
        } finally {
            if (options != null) {
                try {
                    options.close();
                } catch (Exception failure) {
                    throw new IllegalStateException(
                            "لم يكتمل استرجاع إعداد الولاء؛ سجله محفوظ", failure);
                }
            }
        }
    }
}
