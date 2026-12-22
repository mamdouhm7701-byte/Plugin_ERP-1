/* شرح الملف: يقرأ صف محضر الجرد المحفوظ وبيانات مسودته عند إعادة فتحها، بما فيها الملاحظات والرصيد الفعلي للصنف. لا يقفل المحضر ولا ينشئ تسوية عجز أو فائض. */
package Plugin_ERP.System_Modules.Login.StoreModel;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.DisplayedTableRow;
import io.qameta.allure.Step;
import java.util.*;
import org.openqa.selenium.*;

public final class StocktakingDraftPage extends ScreenPage {
    public StocktakingDraftPage(WebDriver driver) {
        super(driver);
    }

    @Step("فتح استعراض محاضر الجرد دون إقفالها")
    public void openDrafts() {
        open("inventory", "محضر الجرد");
    }

    @Step("قراءة صف محضر الجرد ذي الكود: {code}")
    public Map<String, String> displayedDraft(String code) {
        return DisplayedTableRow.findByText(driver, "الكود", code);
    }

    @Step("إعادة فتح مسودة محضر الجرد المحددة")
    public void editDraft(Object id) {
        if (id == null) throw new IllegalArgumentException("Draft ID is required");
        open("inventory/edit/" + id, "تعديل محضر");
    }

    public void openCloseDialog(String savedCode) {
        openDrafts();
        rowAction(savedCode, "close");
    }

    public void confirmClosing() {
        var picker = visibleElement(By.cssSelector(".modal.show .app-date-picker"));
        var today = java.time.LocalDate.now();
        picker.findElement(By.cssSelector(".app-date-picker__trigger")).click();
        ready.until(
                        d ->
                                picker
                                        .findElements(
                                                By.cssSelector(
                                                        ".app-date-picker__day:not(.is-outside)"))
                                        .stream()
                                        .filter(org.openqa.selenium.WebElement::isDisplayed)
                                        .filter(org.openqa.selenium.WebElement::isEnabled)
                                        .filter(
                                                e ->
                                                        Integer.toString(today.getDayOfMonth())
                                                                .equals(e.getText().trim()))
                                        .findFirst()
                                        .orElse(null))
                .click();
        ready.until(
                d ->
                        today.toString()
                                .equals(
                                        picker.findElement(
                                                        By.cssSelector(".app-date-picker__value"))
                                                .getText()
                                                .trim()));
        click(By.cssSelector(".modal.show button[data-action-type='save']"));
        confirm(true);
    }

    @Step("قراءة ملاحظات محضر الجرد")
    public String notesValue() {
        return value(By.cssSelector("textarea"));
    }

    @Step("قراءة الرصيد الفعلي للصنف: {name}")
    public String actualQuantity(String name) {
        var row =
                visibleElement(
                        By.xpath(
                                "//tbody/tr[.//*[contains(normalize-space(text()),"
                                        + literal(name)
                                        + ")]]"));
        var headers =
                row.findElement(By.xpath("ancestor::table"))
                        .findElements(By.cssSelector("thead tr:first-child th"));
        var matching =
                java.util.stream.IntStream.range(0, headers.size())
                        .filter(i -> headers.get(i).getText().trim().equals("الرصيد الفعلي"))
                        .boxed()
                        .toList();
        if (matching.size() != 1) throw new AssertionError("يجب ظهور عمود واحد للرصيد الفعلي");
        return row.findElements(By.cssSelector("td"))
                .get(matching.getFirst())
                .findElement(By.cssSelector("input"))
                .getDomProperty("value");
    }
}
