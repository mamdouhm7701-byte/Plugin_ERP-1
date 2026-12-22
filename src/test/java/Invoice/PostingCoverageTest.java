/* شرح الملف: يراجع ترحيل فاتورة التجربة وحدها ثم إلغاء ترحيلها، مع بقاء فاتورة المقارنة غير مرحلة. يجهز ربط حسابات الفرع ويعيده كما كان، وينظف القيد الملغى قبل الحسابات. */
package Invoice;

import io.qameta.allure.Story;
import java.util.UUID;
import org.testng.Assert;
import org.testng.annotations.*;

public final class PostingCoverageTest extends SalesScenarioTest {
    private OwnedReportPosting activePosting;

    @Test
    @Story("ترحيل فاتورة مملوكة ثم إلغاء ترحيلها مع بقاء فاتورة المقارنة دون تغيير")
    public void postsAndUnpostsOnlyCapturedOwnedInvoice() throws Exception {
        if (System.getenv("ERP_UI_SCAN") != null
                && "full".equals(System.getenv("ERP_POSTING_SCOPE"))
                && "ManufacturingOrder".equals(System.getenv("ERP_POSTING_KINDS"))) {
            try (var bindings = OwnedReportPosting.documentBindings(driver, data)) {
                new PostingScreenScan(driver, data).run();
            }
            return;
        }
        prepare("Credit");
        fill("picker");
        var target = save(false);
        var account = data.account("customer");
        marker = "QA-SL-" + UUID.randomUUID().toString().substring(0, 12);
        prepare("Credit");
        fill("picker");
        var control = save(false);
        var targetBefore = data.read(target);
        var controlBefore = data.read(control);
        Assert.assertEquals(
                targetBefore.get("isPosted"), false, "فاتورة التجربة غير مرحلة قبل البداية");
        Assert.assertEquals(
                controlBefore.get("isPosted"), false, "فاتورة المقارنة غير مرحلة قبل البداية");
        Assert.assertNotEquals(
                targetBefore.get("code"), controlBefore.get("code"), "تحديد كودين مختلفين");
        activePosting = new OwnedReportPosting(driver, data, target, account);
        try (var posting = activePosting) {
            posting.post();
            Assert.assertEquals(
                    data.read(target).get("isPosted"), true, "تم ترحيل الفاتورة المحددة");
            Assert.assertEquals(
                    data.read(control).get("isPosted"), false, "لم يتم ترحيل فاتورة المقارنة");
        } finally {
            if (activePosting.restored()) activePosting = null;
        }
        Assert.assertEquals(
                data.read(target).get("isPosted"), false, "تم إلغاء ترحيل فاتورة التجربة");
        Assert.assertEquals(
                data.read(control).get("isPosted"), false, "فاتورة المقارنة ما زالت غير مرحلة");
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void retrySalesCleanup() {
        if (activePosting != null && !activePosting.restored())
            throw new AssertionError(
                    "ترحيل التجربة لم يسترجع بالكامل؛ البيانات وسجل الاسترجاع محفوظان");
        super.retrySalesCleanup();
    }
}
