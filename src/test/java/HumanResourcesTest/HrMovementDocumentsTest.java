/* شرح الملف: يراجع مرفقات السلفة والاستحقاق والاستقطاع والإجازة بحالات منفصلة للحفظ والإلغاء ورفض الصيغة والحجم. كل حركة مملوكة للحالة، وتُحذف الحركة وملفات التجربة بعدها. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import java.nio.file.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrMovementDocumentsTest extends HrCaseTest {
    @DataProvider
    public Object[][] movements() {
        return new Object[][] {
            {"ADVANCE", "600"}, {"earning", "100"}, {"deduction", "50"}, {"VACATION", "2"}
        };
    }

    private HrMovementDocumentsPage open(String type, String value) throws Exception {
        var scenario = HrMovementScenario.prepare(data, type, value);
        var page = new HrMovementDocumentsPage(driver, scenario.kind());
        page.open(scenario.employee().id(), scenario.saved().get("id"));
        return page;
    }

    @Test(dataProvider = "movements")
    public void savesMovementAttachment(String type, String value) throws Exception {
        var page = open(type, value);
        Path file = HrDocumentFiles.image();
        try {
            page.attachment().file(file);
            page.attachment().accept();
            page.save();
            data.attachCaseEvidence();
            Assert.assertFalse(page.awaitAddress().isBlank(), "لم يحفظ مرفق الحركة");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test(dataProvider = "movements")
    public void cancelsPendingMovementAttachment(String type, String value) throws Exception {
        var page = open(type, value);
        Path file = HrDocumentFiles.image();
        try {
            page.attachment().file(file);
            page.attachment().cancel();
            page.save();
            Assert.assertTrue(page.savedAddress().isBlank(), "حفظ مرفق الحركة رغم إلغائه");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test(dataProvider = "movements")
    public void rejectsUnsupportedMovementAttachment(String type, String value) throws Exception {
        var page = open(type, value);
        Path file = HrDocumentFiles.unsupported();
        try {
            page.attachment().file(file);
            Assert.assertFalse(page.attachment().alert().isBlank(), "لم يظهر سبب رفض صيغة الملف");
            Assert.assertTrue(page.savedAddress().isBlank(), "حفظ ملفًا غير مدعوم");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test(dataProvider = "movements")
    public void rejectsOversizedMovementAttachment(String type, String value) throws Exception {
        var page = open(type, value);
        Path file = HrDocumentFiles.oversized();
        try {
            page.attachment().file(file);
            Assert.assertEquals(
                    page.attachment().alert(),
                    new HrTablePage(driver).label("fileSizeExceedsFiveMiB"));
            Assert.assertTrue(page.savedAddress().isBlank(), "حفظ مرفقًا أكبر من الحد المسموح");
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
