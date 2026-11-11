/* شرح الملف: تجهيز حسابين مستقلين وقيد متزن للتجربة، ثم مطابقة حساباته ومدينه ودائنه ووصفه. تستخدمه مراجعات القيد اليومية المنفصلة، ويترك تنظيف القيود قبل الحسابات للتجهيز المشترك. */
package GenralAccountantTest;

import Plugin_ERP.System_Modules.Login.GenralAccountant.*;
import TestSupport.*;
import io.qameta.allure.Allure;
import java.math.BigDecimal;
import java.util.*;
import org.testng.Assert;

abstract class VoucherContentScenario extends VouchersCaseSupport {
    protected record OwnedVoucher(
            BasicDataFixtures.Record record,
            BasicDataFixtures.Record debit,
            BasicDataFixtures.Record credit,
            String marker,
            String amount) {}

    protected OwnedVoucher createBalancedVoucher(String amount, String role) {
        var debit = voucherAccount(role, "debit");
        var credit = voucherAccount(role, "credit");
        String marker = caseName("Vouchers", role);
        var list = new VoucherListValuesPage(driver);
        list.openList();
        list.click("جديد");
        waitForVoucherForm();
        var page = new VouchersPage(driver);
        page.selectAccountByCode(debit.values().get("code").toString());
        page.selectAccountByCode(credit.values().get("code").toString());
        page.setDebit(1, amount);
        page.setCredit(2, amount);
        page.setLineNotes(1, marker + " debit");
        page.setLineNotes(2, marker + " credit");
        page.setNotes(marker);
        page.assertTotals(amount, amount);
        caseData().installCapture();
        page.ClickSaveButton();
        var record = caseData().awaitSaved("Vouchers", marker);
        var owned = new OwnedVoucher(record, debit, credit, marker, amount);
        verifyStored(owned, amount);
        return owned;
    }

    private BasicDataFixtures.Record voucherAccount(String role, String side) {
        String key = role + "-" + side;
        if (("list".equals(role) || "reopen".equals(role))
                && "class".equals(System.getProperty("fixture.voucher.parents.scope", "case")))
            return caseData().accountWithParentRole(key, "voucher-read-" + side);
        return caseData().account(key);
    }

    protected void verifyStored(OwnedVoucher owned, String amount) {
        var stored = caseData().read(owned.record());
        Assert.assertNotNull(stored);
        Assert.assertEquals(stored.get("id"), owned.record().id());
        Assert.assertEquals(stored.get("description"), owned.marker());
        Assert.assertEquals(stored.get("voucherType"), "JournalVoucher");
        Assert.assertEquals(stored.get("isClosed"), Boolean.FALSE);
        Assert.assertEquals(stored.get("isCanceled"), Boolean.FALSE);
        Assert.assertNull(stored.get("sourceTransactionId"));
        var lines =
                ((List<?>) stored.get("lines"))
                        .stream()
                                .map(v -> (Map<?, ?>) v)
                                .filter(v -> v.get("accountId") != null)
                                .toList();
        Assert.assertEquals(lines.size(), 2);
        Assert.assertEquals(
                new HashSet<>(lines.stream().map(v -> v.get("accountId")).toList()),
                Set.of(owned.debit().id(), owned.credit().id()));
        var debit =
                lines.stream()
                        .filter(v -> owned.debit().id().equals(v.get("accountId")))
                        .findFirst()
                        .orElseThrow();
        var credit =
                lines.stream()
                        .filter(v -> owned.credit().id().equals(v.get("accountId")))
                        .findFirst()
                        .orElseThrow();
        exact(debit.get("debit"), amount);
        exact(debit.get("credit"), "0");
        exact(credit.get("credit"), amount);
        exact(credit.get("debit"), "0");
        exact(stored.get("debentureValue"), amount);
        Assert.assertEquals(debit.get("description"), owned.marker() + " debit");
        Assert.assertEquals(credit.get("description"), owned.marker() + " credit");
        Allure.addAttachment(
                "بيانات قيد التجربة المحفوظ",
                "application/json",
                new org.json.JSONObject(stored).toString(),
                ".json");
    }

    protected String code(OwnedVoucher owned) {
        return caseData().read(owned.record()).get("code").toString();
    }

    protected VouchersPage edit(OwnedVoucher owned) {
        new VoucherListValuesPage(driver).openList();
        var page = new VouchersPage(driver);
        page.editVoucherListRowByMarker(owned.marker());
        return page;
    }

    protected void verifyRow(OwnedVoucher owned, String amount) {
        var list = new VoucherListValuesPage(driver);
        list.openList();
        var row = list.values(code(owned));
        DisplayedRowAssertions.text(row, code(owned), "رقم القيد");
        Assert.assertEquals(
                Plugin_ERP.Util.DocumentDates.parse(DisplayedRowAssertions.column(row, "التاريخ")),
                java.time.LocalDate.now());
        DisplayedRowAssertions.amount(row, amount, "القيمة");
        DisplayedRowAssertions.text(row, owned.marker(), "الملاحظات");
        DisplayedRowAssertions.text(row, "قيد يدوي", "نوع الحركة المرجعية");
        DisplayedRowAssertions.text(row, "", "المرجع");
        Allure.addAttachment(
                "صف قيد اليومية الظاهر",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }

    protected void exact(Object actual, String expected) {
        Assert.assertNotNull(actual);
        Assert.assertEquals(
                new BigDecimal(actual.toString()).compareTo(new BigDecimal(expected)), 0);
    }
}
