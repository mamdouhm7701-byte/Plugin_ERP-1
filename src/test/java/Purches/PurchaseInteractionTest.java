package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseReviewControls;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import java.util.*;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.*;

/** Exercises owned purchase forms. Observations never establish a pending business policy. */
public final class PurchaseInteractionTest extends PurchaseFormActions {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private PurchaseReviewControls controls;

    @BeforeMethod(alwaysRun = true)
    public void bindControls() {
        controls = new PurchaseReviewControls(driver, page);
    }

    @Test
    @Story("ERP-1697 — حصر نتائج نافذة الأصناف بالباركود والاسم")
    public void pickerSearchSeparatesItems() {
        var other = ownItem(2);
        prepare("Credit");
        page.puPickerSearch(
                "barcode", item.values().get("mainUnitBarcode").toString(), item.name());
        controls.pickerOnly(item.name());
        page.puClosePicker();
        page.puPickerSearch("arabicName", other.name(), other.name());
        controls.pickerOnly(other.name());
        page.puClosePicker();
        Assert.assertEquals(page.puLineCount(item.name()), 0);
    }

    @Test
    @Story("ERP-1698 وERP-1699 — بقاء الاختيار بعد تغيير البحث")
    public void pickerSelectedAcrossSearch() {
        var second = ownItem(2);
        prepare("Credit");
        controls.dialog("إضافة أصناف");
        controls.pickerSelect(item.name());
        controls.pickerSelect(second.name());
        page.puType(By.cssSelector(".modal.show input[label-text='arabicName']"), "");
        controls.label("عرض الأصناف المختارة");
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(12))
                .until(
                        d -> {
                            var rows = page.puPickerRows();
                            return rows.size() == 2
                                    && rows.stream().anyMatch(x -> x.contains(item.name()))
                                    && rows.stream().anyMatch(x -> x.contains(second.name()));
                        });
        controls.close("حفظ");
        controls.awaitLines(item.name(), second.name());
        Assert.assertEquals(((List<?>) page.puDocument().get("lines")).size(), 2);
        Assert.assertTrue(page.puSaves().isEmpty());
    }

    @Test
    @Story("ERP-1700 — إغلاق النافذة دون نقل الاختيار إلى الفاتورة")
    public void discardPickerPreservesExistingLine() {
        var second = ownItem(2);
        prepare("Credit");
        fill("picker");
        var before = page.puLineValues(item.name());
        controls.dialog("إضافة أصناف");
        controls.pickerSelect(second.name());
        controls.close("إغلاق");
        Assert.assertEquals(page.puLineValues(item.name()), before);
        Assert.assertEquals(page.puLineCount(second.name()), 0);
        page.puWaitNet("300");
        assertStock("0");
    }

    @Test
    @Story("V10 — رصد إعادة اختيار الصنف بعد مطابقة الكمية")
    public void pickerQuantityAndRepeatedSelection() {
        prepare("Credit");
        controls.dialog("إضافة أصناف");
        controls.pickerSelect(item.name());
        controls.pickerQuantity(item.name(), "3");
        controls.close("حفظ");
        controls.awaitLines(item.name());
        var line = firstLine(page.puDocument());
        sameNumber(line.get("quantity"), "3");
        Assert.assertEquals(line.get("itemId"), item.id());
        Assert.assertEquals(line.get("unitId"), data.unit(1).id());
        sameNumber(
                line.get("total"), number(line.get("price")).multiply(number("3")).toPlainString());
        page.puAddPicker(item.name());
        var lines = (List<?>) page.puDocument().get("lines");
        Allure.addAttachment("V10 draft after second selection", lines.toString());
        Assert.assertTrue(
                lines.stream().allMatch(v -> item.id().equals(((Map<?, ?>) v).get("itemId"))));
        Assert.assertTrue(page.puSaves().isEmpty());
        assertStock("0");
    }

    @DataProvider
    public Object[][] documents() {
        return new Object[][] {
            {PurchaseDocumentKind.INVOICE},
            {PurchaseDocumentKind.ORDER},
            {PurchaseDocumentKind.RETURN}
        };
    }

    @Test(dataProvider = "documents")
    @Story("V03 — رصد حقل البنك عند تبديل وسيلة السداد")
    public void changePaymentBeforeSave(PurchaseDocumentKind type) {
        convertedKind = type;
        var first =
                data.fixture(
                        "first-payment",
                        "PaymentMethods",
                        PurchaseTestData.fields("bankId", data.bank().id()));
        prepare("Cash");
        fill("picker");
        controls.other(first.name());
        var bank = "div[name=bankName] input[type=search]";
        Allure.addAttachment("V03 bank before switching", controls.state(bank).toString());
        controls.label("خزينة");
        Assert.assertFalse(
                driver.findElement(By.cssSelector("div[name=paymentWay] input[type=search]"))
                        .isDisplayed());
        Assert.assertTrue(((List<?>) page.puDocument().get("payments")).isEmpty());
        controls.other(first.name());
        page.puAddOtherPayment(payment.name(), "300");
        var record = save(false);
        var payments = (List<?>) data.read(record).get("payments");
        Assert.assertEquals(payments.size(), 1);
        Assert.assertEquals(
                ((Map<?, ?>) payments.getFirst()).get("otherPaymentMethodId"), payment.id());
        assertStock("3");
    }

    @Test
    @Story("V04 — رصد سداد مسودة بوسيلتين دون إنشاء حركة")
    public void splitPaymentDraft() {
        var second =
                data.fixture(
                        "second-payment",
                        "PaymentMethods",
                        PurchaseTestData.fields("bankId", data.bank().id()));
        prepare("Cash");
        fill("picker");
        page.puAddOtherPayment(payment.name(), "100");
        page.puAddOtherPayment(second.name(), "200");
        var parts = (List<?>) page.puDocument().get("payments");
        Allure.addAttachment("V04 split draft", parts.toString());
        Assert.assertTrue(
                parts.stream()
                        .allMatch(
                                v ->
                                        Set.of(payment.id(), second.id())
                                                .contains(
                                                        ((Map<?, ?>) v)
                                                                .get("otherPaymentMethodId"))));
        Assert.assertTrue(page.puSaves().isEmpty());
        assertStock("0");
    }

    @DataProvider
    public Object[][] attachments() {
        return new Object[][] {{PurchaseDocumentKind.INVOICE}, {PurchaseDocumentKind.RETURN}};
    }

    @Test(dataProvider = "attachments")
    @Story("ERP-1707 وV09 — إلغاء ملف تجريبي ورصد قيود اختيار الملفات")
    public void cancelAttachment(PurchaseDocumentKind type) throws java.io.IOException {
        convertedKind = type;
        prepare("Credit");
        fill("picker");
        var file = java.nio.file.Files.createTempFile(marker, ".txt");
        try {
            java.nio.file.Files.writeString(file, marker);
            controls.dialog("إرفاق مستند");
            String locator = ".modal.show input[type=file]";
            var input = controls.field(locator);
            Allure.addAttachment(
                    "V09 picker restrictions",
                    "accept="
                            + input.getDomAttribute("accept")
                            + ", multiple="
                            + input.getDomAttribute("multiple"));
            input.sendKeys(file.toAbsolutePath().toString());
            Assert.assertTrue(
                    input.getDomProperty("value").endsWith(file.getFileName().toString()));
            controls.close("إلغاء");
            controls.dialog("إرفاق مستند");
            Assert.assertEquals(controls.field(locator).getDomProperty("value"), "");
            Assert.assertFalse(controls.modalText().contains(file.getFileName().toString()));
            controls.close("إلغاء");
            page.puWaitNet("300");
            Assert.assertTrue(page.puSaves().isEmpty());
        } finally {
            java.nio.file.Files.deleteIfExists(file);
        }
    }

    @Test(dataProvider = "attachments")
    @Story("V01 وV02 — أهلية تعليق مستند مكتمل دون إنشاء مسودة دائمة")
    public void suspensionEligibility(PurchaseDocumentKind type) {
        convertedKind = type;
        prepare("Credit");
        var locator = By.xpath("//button[normalize-space(.)='تعليق']");
        var before = driver.findElement(locator).isEnabled();
        fill("picker");
        var after = driver.findElement(locator).isEnabled();
        Allure.addAttachment(
                "Suspension eligibility",
                new JSONObject()
                        .put("empty", before)
                        .put("filled", after)
                        .put(
                                "retrieveButtons",
                                driver.findElements(
                                                By.xpath("//button[normalize-space(.)='إسترجاع']"))
                                        .size())
                        .toString());
        Assert.assertTrue(page.puSaves().isEmpty());
        assertStock("0");
    }
}
