/* شرح الملف: ثلاث حالات مستقلة لكشف الأستاذ التفصيلي والإجمالي وصف الحساب في ميزان المراجعة. ينشئ فاتورتين لنفس العميل والحساب، يرحل واحدة فقط، ويطابق مدين ودائن ورصيد التقرير بقيمة الفاتورة المرحلة دون غير المرحلة. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class AccountingReportContentTest extends SalesScenarioTest {
    private OwnedReportPosting activePosting;

    enum Report {
        DETAIL("استعراض تفصيلي"),
        TOTAL("استعراض اجمالي"),
        TRIAL("استعراض");
        final String button;

        Report(String button) {
            this.button = button;
        }

        public String toString() {
            return this == TRIAL ? "ميزان المراجعة" : "كشف الأستاذ — " + button;
        }
    }

    @DataProvider
    public Object[][] accountReports() {
        return Arrays.stream(Report.values()).map(r -> new Object[] {r}).toArray(Object[][]::new);
    }

    @Test(dataProvider = "accountReports")
    public void ledgerIncludesPostedInvoiceAndExcludesUnpostedInvoiceOnSameAccount(Report kind)
            throws Exception {
        if (activePosting != null && !activePosting.restored())
            throw new AssertionError("استرجاع ترحيل الحالة السابقة لم يكتمل؛ لا تبدأ حالة جديدة");
        Allure.parameter("التقرير", kind.toString());
        prepare("Credit");
        var seededStore =
                ((List<?>) data.read(item).get("stores"))
                        .stream()
                                .map(value -> (Map<?, ?>) value)
                                .filter(value -> data.store(1).id().equals(value.get("storeId")))
                                .findFirst()
                                .orElseThrow();
        sameNumber(seededStore.get("costPrice"), "80");
        fill("picker");
        var posted = save(false);
        var targetCustomer = customer;
        var account = data.account("customer");
        String net = salesNet("300");
        String postedCode = data.read(posted).get("code").toString();
        String postedDate = data.read(posted).get("transactionDate").toString().substring(0, 10);
        marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
        prepare("Credit");
        fill("picker");
        page.slQuantity(item.name(), "1");
        page.slWaitNet(salesNet("100"));
        var control = save(false);
        Assert.assertNotEquals(
                control.name(),
                posted.name(),
                "تمييز ملاحظات الفاتورتين قبل البحث عنهما في التقرير");
        Assert.assertEquals(
                customer.id(), targetCustomer.id(), "الفاتورتان يجب أن تخصا نفس العميل");
        Assert.assertEquals(
                data.read(targetCustomer).get("accountId"),
                account.id(),
                "نفس حساب العميل للفواتير");
        Allure.step(
                "فاتورة ثلاث وحدات قيمتها "
                        + net
                        + " يتم ترحيلها، وفاتورة وحدة واحدة لنفس العميل تظل غير مرحلة");
        activePosting = new OwnedReportPosting(driver, data, posted, account);
        try (var posting = activePosting) {
            posting.post();
            Assert.assertEquals(
                    data.read(control).get("isPosted"), false, "فاتورة المقارنة لا ترحل");
            try (var report = new ReportCataloguePage(driver)) {
                report.open(
                        "accounts-reports",
                        "تقارير الحسابات",
                        kind == Report.TRIAL ? "تقرير ميزان المراجعة" : "تقرير كشف حساب الأستاذ",
                        kind == Report.TRIAL ? "trialBalance" : "accountStatementDetails");
                if (kind != Report.TRIAL) report.choose("اسم الحساب", account.name());
                report.show(kind.button);
                var cells =
                        kind == Report.TRIAL
                                ? report.pageContaining(account.name())
                                : report.cells();
                ReportTableAssertions.excludes(cells, control.name());
                if (kind == Report.TRIAL) {
                    var row = ReportTableAssertions.row(cells, account.name(), "اسم الحساب");
                    ReportTableAssertions.text(
                            cells, row, "رقم الحساب", account.values().get("code").toString());
                    for (String group : List.of("الرصيد", "الرصيد بالمجاميع", "الرصيد الحالي")) {
                        ReportTableAssertions.groupedAmount(cells, row, group, "مدين", net);
                        ReportTableAssertions.groupedAmount(cells, row, group, "دائن", "0");
                    }
                    for (String heading : List.of("مدين", "دائن"))
                        ReportTableAssertions.groupedAmount(
                                cells, row, "الرصيد السابق", heading, "0");
                    int lastPage = Plugin_ERP.Util.ReportPageFooter.totalPages(cells).orElseThrow();
                    report.goToPage(lastPage);
                    var finalCells = report.cells();
                    var totalRows =
                            finalCells.stream()
                                    .filter(cell -> cell.text().equals("الاجمالي"))
                                    .toList();
                    Assert.assertEquals(
                            totalRows.size(), 1, "صف إجمالي واحد في آخر صفحة من ميزان المراجعة");
                    String totalAmount =
                            new java.math.BigDecimal(net)
                                    .add(
                                            Plugin_ERP.BranchProfiles.BranchProfiles.selected()
                                                                    .orElseThrow()
                                                                    .expected()
                                                                    .stocktakingMethod()
                                                            == Plugin_ERP.BranchProfiles
                                                                    .BranchPolicies
                                                                    .StocktakingMethod.CONTINUOUS
                                                    ? new java.math.BigDecimal("240")
                                                    : java.math.BigDecimal.ZERO)
                                    .toPlainString();
                    Allure.step(
                            "مطابقة إجماليات ميزان المراجعة: المدين والدائن "
                                    + totalAmount
                                    + "؛ الجرد المستمر يضيف تكلفة بيع3 وحدات بتكلفة80 للوحدة");
                    for (String group : List.of("الرصيد", "الرصيد بالمجاميع", "الرصيد الحالي"))
                        for (String heading : List.of("مدين", "دائن"))
                            ReportTableAssertions.groupedAmount(
                                    finalCells, totalRows.getFirst(), group, heading, totalAmount);
                    for (String heading : List.of("مدين", "دائن"))
                        ReportTableAssertions.groupedAmount(
                                finalCells, totalRows.getFirst(), "الرصيد السابق", heading, "0");
                } else if (kind == Report.DETAIL) {
                    ReportTableAssertions.labeledText(cells, "الحساب:", account.name());
                    ReportTableAssertions.labeledText(
                            cells, "رقم الحساب:", account.values().get("code").toString());
                    var row =
                            ReportTableAssertions.row(
                                    cells,
                                    "حركة مبيعات رقم " + postedCode + " - " + posted.name(),
                                    "الملاحظات");
                    ReportTableAssertions.text(
                            cells, row, "تاريخ القيد", postedDate.replace('-', '/'));
                    ReportTableAssertions.amount(cells, row, "مدين", net);
                    ReportTableAssertions.amount(cells, row, "دائن", "0");
                    ReportTableAssertions.amount(cells, row, "الرصيد", net);
                    for (String heading : List.of("مدين", "الرصيد"))
                        ReportTableAssertions.total(cells, "الاجمالي العام", heading, net);
                    ReportTableAssertions.total(cells, "الاجمالي العام", "دائن", "0");
                } else {
                    var row = ReportTableAssertions.row(cells, account.name(), "اسم الحساب");
                    ReportTableAssertions.text(
                            cells, row, "رقم الحساب", account.values().get("code").toString());
                    ReportTableAssertions.amount(cells, row, "الرصيد السابق", "0");
                    ReportTableAssertions.amount(cells, row, "مدين", net);
                    ReportTableAssertions.amount(cells, row, "دائن", "0");
                    ReportTableAssertions.amount(cells, row, "الرصيد", net);
                    ReportTableAssertions.total(cells, "الاجمالي", "مدين", net);
                    ReportTableAssertions.total(cells, "الاجمالي", "دائن", "0");
                    ReportTableAssertions.total(cells, "الاجمالي", "الرصيد", net);
                }
            }
            Assert.assertEquals(
                    data.read(control).get("isPosted"),
                    false,
                    "عرض التقرير لا يرحل فاتورة المقارنة");
        } finally {
            if (activePosting.restored()) activePosting = null;
        }
        Assert.assertEquals(
                data.read(posted).get("isPosted"), false, "إلغاء ترحيل فاتورة التجربة قبل تنظيفها");
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retrySalesCleanup() {
        if (activePosting != null && !activePosting.restored())
            throw new AssertionError(
                    "بيانات الترحيل غير محسومة؛ سجل الاسترجاع محفوظ ولا تحذف الحسابات المرتبطة");
        super.retrySalesCleanup();
    }
}
