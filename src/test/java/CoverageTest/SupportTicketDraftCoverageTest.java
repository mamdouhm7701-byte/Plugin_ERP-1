package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.SupportTicketDraftPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;

import io.qameta.allure.Story;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class SupportTicketDraftCoverageTest extends BaseTest {
    private SupportTicketDraftPage open() {
        var page = new SupportTicketDraftPage(driver);
        page.open();
        page.newDraft();
        return page;
    }

    private void blankDraft(SupportTicketDraftPage page) {
        Assert.assertNull(
                page.draft().get("id"), "New ticket must not reuse an existing ticket identity");
        Assert.assertEquals(page.field("title"), "");
        Assert.assertEquals(page.field("email"), "");
        Assert.assertEquals(page.message(), "");
    }

    private void noWrite(SupportTicketDraftPage page) {
        Assert.assertEquals(
                page.writeRequests(), 0L, "Ticket draft must not send or update a ticket");
    }

    private void fill(SupportTicketDraftPage page) {
        String title = "QA-DRAFT-" + java.util.UUID.randomUUID();
        String email = "qa-" + java.util.UUID.randomUUID() + "@example.invalid";
        String message = "Unsent automated draft " + title;
        page.fill(title, "0000000000", email, message);
        var values = page.draft();
        Assert.assertEquals(values.get("title"), title);
        Assert.assertEquals(values.get("phone"), "0000000000");
        Assert.assertEquals(values.get("email"), email);
        Assert.assertEquals(values.get("message"), message);
        Assert.assertEquals(page.field("title"), title);
        Assert.assertEquals(page.field("email"), email);
        Assert.assertEquals(page.message(), message);
        Assert.assertNull(values.get("id"));
        noWrite(page);
    }

    @Test
    @Story("إنشاء مسودة دعم جديدة يفتح حقولًا خالية دون إعادة استخدام تذكرة محفوظة")
    public void newTicketOpensEmptyUnsentDraft() {
        var page = open();
        blankDraft(page);
        noWrite(page);
        page.cancel();
    }

    @Test
    @Story("عنوان تذكرة الدعم وبيانات الاتصال والرسالة ترتبط بالحقول الصحيحة داخل المسودة")
    public void draftFieldsRetainTypedContactTitleAndMessage() {
        var page = open();
        fill(page);
        page.cancel();
        noWrite(page);
    }

    @Test
    @Story("كل نوع تذكرة متاح يغيّر نوع المسودة دون إرسال الرسالة")
    public void eachAvailableTicketTypeUpdatesOnlyUnsentDraft() {
        var page = open();
        var types = page.types();
        Assert.assertFalse(types.isEmpty(), "Ticket type choices must be available");
        for (var type : types) {
            Assert.assertNotNull(type.get("id"));
            page.chooseType(type.get("label").toString());
            Assert.assertEquals(page.draft().get("type"), type.get("id"));
            Assert.assertNull(page.draft().get("id"));
            noWrite(page);
        }
        page.cancel();
    }

    @Test
    @Story("إلغاء المسودة ثم فتح تذكرة جديدة لا يعيد الرسالة أو بيانات الاتصال السابقة")
    public void cancellingDraftClearsFieldsWhenOpeningAnotherTicket() {
        var page = open();
        fill(page);
        page.cancel();
        page.newDraft();
        blankDraft(page);
        noWrite(page);
        page.cancel();
    }
}
