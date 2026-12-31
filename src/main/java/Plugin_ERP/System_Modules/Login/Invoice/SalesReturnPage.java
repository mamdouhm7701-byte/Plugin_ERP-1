/* شرح الملف: شاشة مرتجع المبيعات: بنسجل الأصناف والكميات المرتجعة من العميل. فائدتها توثيق رد
 * البضاعة ومراجعة قيمتها وتأثيرها على المستحقات. وتحدد أصناف الفاتورة الأصلية المطلوب إرجاعها.
 */
package Plugin_ERP.System_Modules.Login.Invoice;

import Plugin_ERP.Util.NativeCheckbox;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public final class SalesReturnPage extends SalesModulePage {
    private static final String BOX = "//*[contains(@class,'return-line-check')]//input";
    // The table repeats its header in the footer, so the header box is read from thead only.
    private static final By ALL_LINES = By.xpath("//form//thead" + BOX);
    private static final By ANY_LINE = By.xpath("//form//tbody/tr" + BOX);

    public SalesReturnPage(WebDriver driver) {
        super(driver);
    }

    private static By lineBox(String name) {
        return By.xpath(
                "//form//tbody/tr[.//td[contains(normalize-space(),'" + name + "')]]" + BOX);
    }

    private WebElement box(By by) {
        return ready.until(d -> d.findElements(by).stream().findFirst().orElse(null));
    }

    public boolean slOffersLineSelection() {
        WebDriver driver = context().driver();
        return !driver.findElements(ALL_LINES).isEmpty()
                || !driver.findElements(ANY_LINE).isEmpty();
    }

    public boolean slLineSelected(String name) {
        return box(lineBox(name)).isSelected();
    }

    public boolean slAllLinesSelected() {
        return box(ALL_LINES).isSelected();
    }

    public boolean slSomeLinesSelected() {
        return Boolean.TRUE.equals(js("return arguments[0].indeterminate", box(ALL_LINES)));
    }

    @Step("تحديد الصنف {name} للإرجاع: {selected}")
    public void slSelectLine(String name, boolean selected) {
        NativeCheckbox.set(context().driver(), box(lineBox(name)), selected);
    }

    @Step("تحديد الكل")
    public void slSelectAllLines() {
        NativeCheckbox.set(context().driver(), box(ALL_LINES), true);
    }

    @Step("إلغاء الكل")
    public void slClearAllLines() {
        // A partly selected header box selects every line first, then clears them.
        if (slSomeLinesSelected()) slSelectAllLines();
        NativeCheckbox.set(context().driver(), box(ALL_LINES), false);
    }
}
