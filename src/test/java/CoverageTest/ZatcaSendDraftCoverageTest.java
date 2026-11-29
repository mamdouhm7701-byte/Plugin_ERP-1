package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ZatcaSendDraftPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import Plugin_ERP.Util.DocumentDates;

import io.qameta.allure.Story;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.util.Map;

public final class ZatcaSendDraftCoverageTest extends BaseTest {
    private ZatcaSendDraftPage open() {
        var page = new ZatcaSendDraftPage(driver);
        page.open();
        return page;
    }

    private void noSend(ZatcaSendDraftPage page) {
        Assert.assertEquals(page.sendRequests(), 0L, "Unsubmitted draft must not send invoices");
    }

    private void defaults(ZatcaSendDraftPage page) {
        Map<String, Object> draft = page.draft();
        Assert.assertEquals(draft.get("includeSales"), false);
        Assert.assertEquals(draft.get("includeReturnSales"), false);
        Assert.assertEquals(String.valueOf(draft.get("fromCode")), "0");
        Assert.assertEquals(String.valueOf(draft.get("toCode")), "0");
        for (String date : new String[] {"fromDate", "toDate"}) {
            Assert.assertEquals(LocalDate.parse(page.modelDate(date)), LocalDate.now());
            Assert.assertEquals(DocumentDates.parse(page.displayedDate(date)), LocalDate.now());
        }
        noSend(page);
    }

    @Test
    @Story("مسودة إرسال الفواتير تبدأ بيوم التشغيل دون اختيار مبيعات أو مرتجعات")
    public void initialDraftUsesTodayAndNeitherDocumentKindSelected() {
        defaults(open());
    }

    @DataProvider
    public Object[][] documentKinds() {
        return new Object[][] {
            {"includeSales", "includeReturnSales"}, {"includeReturnSales", "includeSales"}
        };
    }

    @Test(dataProvider = "documentKinds")
    @Story("اختيار نوع المستند يغير علامته وحدها داخل المسودة دون إرسال")
    public void documentKindCheckboxControlsOnlyItsOwnRequestFlag(String selected, String other) {
        var page = open();
        page.kind(selected, true);
        Assert.assertEquals(page.draft().get(selected), true);
        Assert.assertEquals(page.draft().get(other), false);
        page.kind(selected, false);
        Assert.assertEquals(page.draft().get(selected), false);
        Assert.assertEquals(page.draft().get(other), false);
        noSend(page);
    }

    private void changeRange(ZatcaSendDraftPage page) {
        String from = LocalDate.now().minusDays(2).toString();
        String to = LocalDate.now().minusDays(1).toString();
        page.codeRange("100", "200");
        page.period(from, to);
        Assert.assertEquals(String.valueOf(page.draft().get("fromCode")), "100");
        Assert.assertEquals(String.valueOf(page.draft().get("toCode")), "200");
        Assert.assertEquals(page.modelDate("fromDate"), from);
        Assert.assertEquals(page.modelDate("toDate"), to);
        Assert.assertEquals(DocumentDates.parse(page.displayedDate("fromDate")).toString(), from);
        Assert.assertEquals(DocumentDates.parse(page.displayedDate("toDate")).toString(), to);
        noSend(page);
    }

    @Test
    @Story("نطاق الأكواد والتاريخ يرتبط بحدوده الصحيحة داخل مسودة الإرسال")
    public void dateAndCodeRangeUpdatesDraftWithoutSending() {
        changeRange(open());
    }

    @Test
    @Story("إعادة فتح الشاشة تلغي نطاق الإرسال وأنواع المستندات غير المرسلة")
    public void reloadDiscardsUnsubmittedRangeAndFlags() {
        var page = open();
        changeRange(page);
        page.kind("includeSales", true);
        page.kind("includeReturnSales", true);
        Assert.assertEquals(page.draft().get("includeSales"), true);
        Assert.assertEquals(page.draft().get("includeReturnSales"), true);
        noSend(page);
        page.open();
        defaults(page);
    }
}
