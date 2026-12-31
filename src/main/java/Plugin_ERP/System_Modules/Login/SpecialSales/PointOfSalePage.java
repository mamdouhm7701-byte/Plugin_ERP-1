/* شرح الملف: شاشة نقطة البيع: بنضيف الأصناف ونحدد الكميات والدفع النقدي أو الآجل ونعلق الفاتورة أو
 * نسترجعها. فائدتها إتمام البيع السريع ومتابعة فواتير الكاشير.
 */
package Plugin_ERP.System_Modules.Login.SpecialSales;

import io.qameta.allure.Step;
import org.openqa.selenium.*;

public final class PointOfSalePage extends SpecialSalesPage {
    public PointOfSalePage(WebDriver driver) {
        super(driver);
    }

    public String route() {
        return "point-of-sale";
    }

    public String endpoint() {
        return "ItemTransactions-PointOfSales";
    }

    public String channel() {
        return "pos";
    }

    @Step("إدخال اسم عميل الفاتورة وجواله وعنوانه")
    public void customerContact(String name, String phone, String address) {
        showInvoiceDetails();
        var screen = new Plugin_ERP.System_Modules.Login.Coverage.ScreenPage(driver);
        screen.field("customerName", name);
        screen.field("customerAddress", address);
        var mobile = By.xpath("//label[normalize-space(.)='جوال العميل']/following::input[1]");
        screen.type(mobile, phone);
        ready.withMessage(
                        () ->
                                "بيانات العميل الظاهرة لم تحتفظ بالقيم: الاسم="
                                        + screen.value(By.cssSelector("input[name='customerName']"))
                                        + "؛ الجوال="
                                        + screen.value(mobile)
                                        + "؛ العنوان="
                                        + screen.value(
                                                By.cssSelector("input[name='customerAddress']"))
                                        + "؛ المطلوب="
                                        + name
                                        + "/"
                                        + phone
                                        + "/"
                                        + address)
                .until(
                        d ->
                                name.equals(
                                                screen.value(
                                                        By.cssSelector(
                                                                "input[name='customerName']")))
                                        && address.equals(
                                                screen.value(
                                                        By.cssSelector(
                                                                "input[name='customerAddress']")))
                                        && phone.equals(screen.value(mobile)));
    }

    @Step("عرض تفاصيل الفاتورة")
    public void showInvoiceDetails() {
        for (var input :
                driver.findElements(
                        By.cssSelector(
                                // Hesba names the same switch by its container, not the input.
                                "input[name='check-button'], .pos-v2__details-toggle input")))
            if (!input.isSelected()) {
                // ERP's label has no size of its own, so its icon is clicked; Hesba draws none.
                String label = "label[for='" + input.getDomAttribute("id") + "']";
                By icon = By.cssSelector(label + " .switch-icon-right");
                click(driver.findElements(icon).isEmpty() ? By.cssSelector(label) : icon);
                break;
            }
    }

    @Step("إضافة الصنف {name} بالباركود {barcode}")
    public void addItem(String name, String barcode, String category) {
        var input = driver.findElement(By.cssSelector("input[placeholder='الباركود']"));
        input.click();
        input.sendKeys(barcode);
        ready.until(
                d ->
                        Boolean.TRUE.equals(
                                js(
                                        vmScript()
                                                + "return vm.filterItem?.barcode===arguments[0];",
                                        barcode)));
        input.sendKeys(Keys.ENTER);
        try {
            ready.until(
                    d ->
                            document().get("lines") instanceof java.util.List<?> lines
                                    && lines.stream()
                                            .anyMatch(
                                                    row ->
                                                            row instanceof java.util.Map<?, ?> line
                                                                    && line.containsValue(name)));
        } catch (TimeoutException failure) {
            throw new TimeoutException(
                    "نقاط البيع: ضغطنا Enter بعد البحث بالباركود "
                            + barcode
                            + "، لكن الصنف "
                            + name
                            + " لم يظهر في بنود الفاتورة.",
                    failure);
        }
        awaitTotals();
    }

    @Step("فتح شاشة سداد الفاتورة")
    public void openPayment() {
        if (driver.findElements(By.xpath("//button[normalize-space()='دفع']")).stream()
                .anyMatch(e -> e.isDisplayed() && e.isEnabled())) button("دفع");
    }

    @Step("حفظ الفاتورة")
    public void save() {
        if (driver.findElements(By.xpath("//button[normalize-space()='حفظ']")).stream()
                .noneMatch(WebElement::isDisplayed)) openPayment();
        button("حفظ");
    }

    @Step("اختيار السداد النقدي")
    public void cash() {
        click(By.xpath("//label[normalize-space()='نقدي']"));
    }

    @Step("اختيار السداد الآجل")
    public void credit() {
        click(By.xpath("//label[normalize-space()='اجل' or normalize-space()='آجل']"));
    }

    @Step("تعليق الفاتورة الحالية")
    public void hold() {
        button("تعليق");
    }

    @Step("استرجاع الفاتورة المعلقة")
    public void restore() {
        button("إسترجاع");
    }

    @Step("فتح قائمة الفواتير")
    public void invoices() {
        closePayment();
        button("الفواتير");
    }
}
