/* Sales manual review v2. Shared assertions for unsaved sales forms. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.System_Modules.Login.Invoice.SalesModulePage;
import TestSupport.DecimalAmountAssertions;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;

final class SalesDraftChecks {
    private final WebDriver driver;
    private final SalesModulePage page;
    private final ScreenPage screen;
    private final WebDriverWait wait;
    private final SalesTestData.Record first, second;
    private static final By BARCODE = By.cssSelector(".modal.show #barcode");
    private static final By FILE = By.cssSelector(".modal.show input[type=file]");

    SalesDraftChecks(
            WebDriver driver,
            SalesModulePage page,
            SalesTestData.Record first,
            SalesTestData.Record second) {
        this.driver = driver;
        this.page = page;
        this.first = first;
        this.second = second;
        screen = new ScreenPage(driver);
        wait = new WebDriverWait(driver, Duration.ofSeconds(25));
    }

    private By label(String name) {
        return By.xpath("//label[normalize-space(.)='" + name + "']");
    }

    private By field(String name) {
        return By.xpath("//fieldset[.//legend[normalize-space(.)='" + name + "']]//input");
    }

    private void absent(By by) {
        wait.until(d -> d.findElements(by).stream().noneMatch(WebElement::isDisplayed));
    }

    private String net() {
        return screen.value(By.cssSelector("input[name=Net]"));
    }

    private Map<String, String> line() {
        Assert.assertEquals(page.slLineCount(first.name()), 1);
        Assert.assertEquals(((List<?>) page.slDocument().get("lines")).size(), 1);
        var row = page.slLineValues(first.name());
        DecimalAmountAssertions.amount(row.get("الكمية"), "2");
        Assert.assertFalse(row.get("السعر").isBlank());
        return Map.of("price", row.get("السعر"), "net", net());
    }

    private Map<String, String> prepareLine() {
        page.slAddPicker(first.name());
        page.slQuantity(first.name(), "2");
        page.slSettled();
        return line();
    }

    void cancelPicker() {
        var before = prepareLine();
        for (boolean escape : List.of(true, false)) {
            page.slButton("إضافة أصناف");
            var input = screen.visibleElement(BARCODE);
            String action = escape ? "Escape" : "close button";
            io.qameta.allure.Allure.step("Picker close: " + action);
            if (escape) {
                wait.withMessage("Picker input still covered before Escape")
                        .until(
                                d ->
                                        Boolean.TRUE.equals(
                                                ((JavascriptExecutor) d)
                                                        .executeScript(
                                                                "const e=arguments[0],b=e.getBoundingClientRect();return document.elementFromPoint(b.x+b.width/2,b.y+b.height/2)===e",
                                                                input)));
                input.click();
                input.sendKeys(Keys.ESCAPE);
            } else page.slClosePicker();
            wait.withMessage("Picker still visible after " + action)
                    .until(d -> !screen.visible(BARCODE));
            Assert.assertEquals(line(), before);
        }
    }

    void payment() {
        var before = prepareLine();
        screen.visibleElement(By.cssSelector("input[name=safe]"));
        screen.click(label("آخرى"));
        Assert.assertTrue(screen.visibleElement(field("طريقة الدفع")).isEnabled());
        Assert.assertFalse(screen.visibleElement(field("اسم البنك")).isEnabled());
        screen.click(label("خزينة"));
        screen.visibleElement(By.cssSelector("input[name=safe]"));
        absent(field("طريقة الدفع"));
        absent(field("اسم البنك"));
        Assert.assertEquals(line(), before);
    }

    void attachment() {
        var note = page.slNotesValue();
        Assert.assertFalse(note.isBlank());
        var before = net();
        for (int turn = 0; turn < 2; turn++) {
            page.slButton("إرفاق مستند");
            Assert.assertEquals(screen.visibleElement(FILE).getDomProperty("value"), "");
            var cancel = screen.visibleElement(screen.button("إلغاء"));
            io.qameta.allure.Allure.step(
                    "Attachment cancel " + turn + " enabled=" + cancel.isEnabled());
            Assert.assertTrue(cancel.isEnabled(), "Attachment cancel disabled without a file");
            screen.click(screen.button("إلغاء"));
            absent(FILE);
            Assert.assertEquals(page.slNotesValue(), note);
            Assert.assertEquals(net(), before);
        }
    }

    private void search(By field, String text) {
        page.slType(field, text);
        screen.visibleElement(field).sendKeys(Keys.ENTER);
        page.slSettled();
    }

    private void onlyFirst() {
        wait.until(
                d -> {
                    var rows = page.slPickerRows();
                    return rows.size() == 1
                            && rows.getFirst().contains(first.name())
                            && rows.getFirst()
                                    .contains(first.values().get("mainUnitBarcode").toString());
                });
    }

    void bilingual() {
        page.slButton("إضافة أصناف");
        search(field("الاسم العربي"), first.name());
        onlyFirst();
        search(field("الاسم الإنجليزي"), second.name());
        wait.until(d -> page.slPickerRows().isEmpty());
        search(field("الاسم الإنجليزي"), first.name());
        onlyFirst();
        page.slClosePicker();
        Assert.assertEquals(page.slLineCount(first.name()), 0);
        Assert.assertEquals(page.slLineCount(second.name()), 0);
    }

    private By row(String name) {
        return By.xpath(rowPath(name));
    }

    private String rowPath(String name) {
        return "//div[contains(@class,'modal') and"
                + " contains(@class,'show')]//tbody/tr[.//td[contains(normalize-space(.),'"
                + name
                + "')]]";
    }

    private void both() {
        wait.until(d -> screen.visible(row(first.name())) && screen.visible(row(second.name())));
    }

    void selected() {
        page.slButton("إضافة أصناف");
        both();
        screen.click(
                By.xpath(
                        rowPath(first.name())
                                + "//button[.//*[local-name()='svg' and"
                                + " contains(@class,'feather-plus')]]"));
        var quantity = By.xpath(rowPath(first.name()) + "//input[@placeholder='الكمية']");
        screen.type(quantity, "2");
        DecimalAmountAssertions.amount(screen.value(quantity), "2");
        var toggle = label("عرض الأصناف المختارة");
        for (int turn = 0; turn < 2; turn++) {
            if (turn == 1) {
                screen.click(toggle);
                both();
            }
            screen.click(toggle);
            onlyFirst();
            DecimalAmountAssertions.amount(screen.value(quantity), "2");
        }
        page.slClosePicker();
    }

    void switchSearch() {
        screen.click(label("الاسم"));
        screen.visibleElement(By.id("autosuggest__input")).sendKeys(first.name());
        screen.visibleElement(
                By.xpath(
                        "//div[@id='autosuggest-autosuggest__results']//li[contains(normalize-space(.),'"
                                + first.name()
                                + "')] | //span[contains(@class,'my-suggestion-item') and"
                                + " contains(normalize-space(.),'"
                                + first.name()
                                + "')]"));
        screen.click(label("الباركود"));
        absent(By.id("autosuggest__input"));
        io.qameta.allure.Allure.step(
                "Second item cached before barcode: " + page.slOwnedItemCached(second.name()));
        Assert.assertEquals(page.slLineCount(first.name()), 0);
        page.slAddBarcode(second.values().get("mainUnitBarcode").toString(), second.name());
        screen.click(label("الاسم"));
        screen.visibleElement(By.id("autosuggest__input"));
        Assert.assertEquals(page.slLineCount(first.name()), 0);
        Assert.assertEquals(page.slLineCount(second.name()), 1);
        DecimalAmountAssertions.amount(page.slLineValues(second.name()).get("الكمية"), "1");
    }
}
