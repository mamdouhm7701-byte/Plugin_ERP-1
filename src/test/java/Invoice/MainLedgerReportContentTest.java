/* شرح الملف: حالتان مستقلتان لكشف الأستاذ بالحساب الرئيسي، تفصيلي وإجمالي. يجهز فاتورتين لنفس حساب العميل، يرحل الأولى فقط، ويطابق الحساب الفرعي ومدينه ودائنه ورصيده دون الفاتورة غير المرحلة. يلغي الترحيل ويرجع الربط قبل تنظيف البيانات. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class MainLedgerReportContentTest extends SalesScenarioTest {
    private OwnedReportPosting posting;
    private SalesTestData.Record posted, unposted, account;
    private String parentName, parentCode, accountCode, net;

    @Override
    @BeforeMethod(alwaysRun = true)
    public void beginSalesScenario() {
        if (posting == null) super.beginSalesScenario();
        else {
            requirePreparedSession();
            Assert.assertEquals(
                    data.read(posted).get("isPosted"),
                    true,
                    "فاتورة قراءة التقرير تظل مرحلة حتى انتهاء المجموعة");
        }
    }

    private void prepareLedger() throws Exception {
        if (posting != null) return;
        prepare("Credit");
        fill("picker");
        posted = save(false);
        account = data.account("customer");
        accountCode = account.values().get("code").toString();
        var parent = data.lookup("Accounts/" + account.values().get("parentId"));
        parentName = parent.get("arabicName").toString();
        parentCode = parent.get("code").toString();
        Assert.assertTrue(parentName.startsWith("QA-SL-"), "الحساب الرئيسي مملوك للتجربة");
        net = salesNet("300");
        marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
        prepare("Credit");
        fill("picker");
        page.slQuantity(item.name(), "1");
        page.slWaitNet(salesNet("100"));
        unposted = save(false);
        Assert.assertEquals(
                data.read(customer).get("accountId"),
                account.id(),
                "الفاتورة غير المرحلة تخص نفس حساب العميل");
        posting = new OwnedReportPosting(driver, data, posted, account);
        posting.post();
    }

    @Test
    public void detailedMainLedgerShowsPostedChildAndIndependentBalance() throws Exception {
        review("استعراض تفصيلي");
    }

    @Test
    public void totalMainLedgerShowsPostedChildAndIndependentBalance() throws Exception {
        review("استعراض اجمالي");
    }

    private void review(String button) throws Exception {
        prepareLedger();
        Assert.assertEquals(
                data.read(unposted).get("isPosted"),
                false,
                "فاتورة المقارنة لا تدخل التقارير المحاسبية");
        verifyPostedChildInStandardLedger();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "accounts-reports",
                    "تقارير الحسابات",
                    "تقرير كشف حساب الاستاذ بالرئيسي",
                    "accountStatementMain");
            report.choose("اسم الحساب", parentName);
            report.show(button);
            var cells = report.cells();
            var filters = (Map<?, ?>) report.requestedFilters().get("filters");
            Assert.assertEquals(
                    filters.get("code"),
                    parentCode,
                    "طلب التقرير يخص الحساب الرئيسي المختار فعليًا");
            Allure.addAttachment(
                    "خلايا كشف الأستاذ بالرئيسي",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(
                            cells.stream()
                                    .map(
                                            c ->
                                                    Map.of(
                                                            "text",
                                                            c.text(),
                                                            "x",
                                                            c.x(),
                                                            "y",
                                                            c.y(),
                                                            "width",
                                                            c.width(),
                                                            "height",
                                                            c.height(),
                                                            "page",
                                                            c.page()))
                                    .toList()),
                    ".json");
            ReportTableAssertions.excludes(cells, unposted.name());
            if (cells.stream().noneMatch(c -> c.text().equals(account.name())))
                throw new AssertionError(
                        "MAIN_LEDGER_POSTED_CHILD_MISSING: كشف الأستاذ بالرئيسي "
                                + button
                                + " لا يعرض الحساب رغم ظهوره في كشف الأستاذ العادي بمدين ورصيد "
                                + net
                                + "، مع مطابقة كود الرئيسي واستبعاد الفاتورة غير المرحلة");
            var row = ReportTableAssertions.row(cells, account.name(), "اسم الحساب");
            ReportTableAssertions.text(cells, row, "رقم الحساب", accountCode);
            ReportTableAssertions.amount(cells, row, "الرصيد السابق", "0");
            for (var column : Map.of("مدين", net, "دائن", "0", "الرصيد", net).entrySet()) {
                ReportTableAssertions.amount(cells, row, column.getKey(), column.getValue());
                ReportTableAssertions.total(cells, "الاجمالي", column.getKey(), column.getValue());
            }
        }
    }

    private void verifyPostedChildInStandardLedger() {
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "accounts-reports",
                    "تقارير الحسابات",
                    "تقرير كشف حساب الأستاذ",
                    "accountStatementDetails");
            report.choose("اسم الحساب", account.name());
            report.show("استعراض اجمالي");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, unposted.name());
            var row = ReportTableAssertions.row(cells, account.name(), "اسم الحساب");
            ReportTableAssertions.text(cells, row, "رقم الحساب", accountCode);
            ReportTableAssertions.amount(cells, row, "مدين", net);
            ReportTableAssertions.amount(cells, row, "دائن", "0");
            ReportTableAssertions.amount(cells, row, "الرصيد", net);
        }
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retrySalesCleanup() {
        if (posting != null) {
            try {
                posting.close();
            } catch (Exception failure) {
                throw new AssertionError(
                        "لم يكتمل استرجاع الترحيل؛ احتفظ بسجله ولا تحذف الحسابات", failure);
            }
            if (!posting.restored())
                throw new AssertionError("الترحيل غير محسوم؛ لا تحذف الحسابات أو سجل الاسترجاع");
        }
        super.retrySalesCleanup();
    }
}
