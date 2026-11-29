package GenralAccountantTest;

import Plugin_ERP.BranchProfiles.BranchProfileScope;
import Plugin_ERP.System_Modules.Login.GenralAccountant.ClosedVoucherPreviewPage;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.DocumentDates;

import TestSupport.BasicDataFixtures;
import TestSupport.DecimalAmountAssertions;
import TestSupport.DisplayedRowAssertions;

import io.qameta.allure.Story;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class ClosedVoucherPreviewTest extends VouchersCaseSupport {
    private BasicDataFixtures.Record income, cash, sourceVoucher;
    private String marker;

    private String code(BasicDataFixtures.Record record) {
        return record.values().get("code").toString();
    }

    private ClosedVoucherPreviewPage prepared() {
        var profile = BranchProfileScope.currentOrSelected().orElseThrow();
        Assert.assertTrue(
                profile.name().matches("business-[a-f0-9]{16}"),
                "Closing preview requires a fresh run-owned branch");
        if (sourceVoucher == null) {
            income = caseData().incomeStatementAccount("closing-expense");
            cash = caseData().account("closing-cash-control");
            var page = openNewVoucher();
            page.selectAccountByCode(code(income));
            page.selectAccountByCode(code(cash));
            page.setDebit(1, "100");
            page.setCredit(2, "100");
            marker = caseName("Vouchers", "closing-source");
            page.setNotes(marker);
            page.assertTotals("100", "100");
            page.ClickSaveButton();
            sourceVoucher = caseData().awaitSaved("Vouchers", marker);
        }
        verifySource();
        var closing = new ClosedVoucherPreviewPage(driver);
        closing.open(code(income));
        return closing;
    }

    @SuppressWarnings("unchecked")
    private void verifySource() {
        var stored = caseData().read(sourceVoucher);
        Assert.assertNotNull(stored);
        Assert.assertEquals(stored.get("id"), sourceVoucher.id());
        Assert.assertEquals(stored.get("description"), marker);
        var lines = (List<Map<String, Object>>) stored.get("lines");
        Assert.assertEquals(lines.size(), 2);
        var debit =
                lines.stream()
                        .filter(l -> income.id().equals(l.get("accountId")))
                        .findFirst()
                        .orElseThrow();
        var credit =
                lines.stream()
                        .filter(l -> cash.id().equals(l.get("accountId")))
                        .findFirst()
                        .orElseThrow();
        DecimalAmountAssertions.amount(debit.get("debit").toString(), "100");
        DecimalAmountAssertions.amount(debit.get("credit").toString(), "0");
        DecimalAmountAssertions.amount(credit.get("credit").toString(), "100");
        DecimalAmountAssertions.amount(credit.get("debit").toString(), "0");
    }

    private void expectedDraft(ClosedVoucherPreviewPage closing) {
        var row = DisplayedTableRow.findByText(driver, "الكود", code(income));
        DisplayedRowAssertions.text(row, income.name(), "الاسم");
        int index = closing.lineIndex(code(income));
        DecimalAmountAssertions.amount(closing.voucher().getDebitValue(index), "0");
        DecimalAmountAssertions.amount(closing.voucher().getCreditValue(index), "100");
        Assert.assertFalse(
                closing.containsAccount(code(cash)),
                "Budget account must not be preloaded as income");
        DecimalAmountAssertions.amount(closing.incomeBalance(income.id()).toString(), "100");
        verifySource();
    }

    @Test
    @Story("مسودة إغلاق السنة تعكس رصيد حساب قائمة الدخل وتستبعد حساب الميزانية")
    public void closingDraftReversesKnownIncomeBalanceWithoutSaving() {
        expectedDraft(prepared());
    }

    @Test
    @Story("تاريخ مسودة الإغلاق هو آخر يوم في السنة المالية المختارة")
    public void closingDateUsesLastDayOfSelectedFiscalYear() {
        var closing = prepared();
        Assert.assertEquals(
                DocumentDates.parse(closing.voucher().getVoucherDate()),
                LocalDate.of(closing.fiscalYear(), 12, 31));
        Assert.assertTrue(
                closing.voucher().getNotes().contains(String.valueOf(closing.fiscalYear())));
        expectedDraft(closing);
    }

    @Test
    @Story("إعادة فتح مسودة الإغلاق تلغي تعديل مبلغ غير محفوظ وتحافظ على رصيد الحساب")
    public void reopeningDiscardsUnsavedClosingAmountWithoutChangingLedger() {
        var closing = prepared();
        int index = closing.lineIndex(code(income));
        closing.voucher().setCredit(index, "75");
        DecimalAmountAssertions.amount(closing.voucher().getCreditValue(index), "75");
        closing.open(code(income));
        expectedDraft(closing);
    }
}
