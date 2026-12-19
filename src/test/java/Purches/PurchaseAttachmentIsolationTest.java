package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseReviewControls;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Persists an owned attachment on one document and checks the sibling document stays empty. */
public final class PurchaseAttachmentIsolationTest extends PurchaseFormActions {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private PurchaseReviewControls controls;

    @BeforeMethod(alwaysRun = true)
    public void bindControls() {
        controls = new PurchaseReviewControls(driver, page);
    }

    @DataProvider
    public Object[][] attachments() {
        return new Object[][] {{PurchaseDocumentKind.INVOICE}, {PurchaseDocumentKind.RETURN}};
    }

    @Test(dataProvider = "attachments")
    @Story("ERP-1706 — عزل المرفق بين مستندين من النوع نفسه")
    public void attachmentStaysOnOwningDocument(PurchaseDocumentKind type)
            throws java.io.IOException {
        convertedKind = type;
        var file = java.nio.file.Files.createTempFile(marker, ".txt");
        try {
            java.nio.file.Files.writeString(file, marker);
            String fileName = file.getFileName().toString();
            prepare("Credit");
            fill("picker");
            controls.dialog("إرفاق مستند");
            controls.attachmentFile().sendKeys(file.toAbsolutePath().toString());
            controls.close("حفظ");
            var first = save(false);
            Allure.addAttachment("Saved attachment document", data.read(first).toString());
            page.puEdit(documentKind().route, first.id(), marker, item.name());
            controls.dialog("إرفاق مستند");
            Assert.assertTrue(controls.modalText().contains(fileName), controls.modalText());
            controls.close("إلغاء");
            prepare("Credit");
            fill("picker");
            var second = save(false);
            Assert.assertNotEquals(second.id(), first.id());
            Assert.assertFalse(data.read(second).toString().contains(fileName));
            page.puEdit(documentKind().route, second.id(), marker, item.name());
            controls.dialog("إرفاق مستند");
            Assert.assertFalse(controls.modalText().contains(fileName), controls.modalText());
            controls.close("إلغاء");
        } finally {
            java.nio.file.Files.deleteIfExists(file);
        }
    }
}
