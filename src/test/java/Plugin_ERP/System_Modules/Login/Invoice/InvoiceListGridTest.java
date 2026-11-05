/* شرح الملف: يراجع اختيار عمود تاريخ الحركة الصحيح حتى مع وجود عناوين فارغة، ويراجع ترتيب الأرقام والتواريخ بقيمتها الفعلية. لا يفتح البرنامج. */
package Plugin_ERP.System_Modules.Login.Invoice;

import java.lang.reflect.Proxy;
import java.util.List;
import org.openqa.selenium.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public class InvoiceListGridTest {
    private WebElement header(String text, boolean visible) {
        return (WebElement)
                Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {WebElement.class},
                        (p, method, args) ->
                                switch (method.getName()) {
                                    case "getText" -> text;
                                    case "isDisplayed" -> visible;
                                    case "getDomAttribute" -> "ascending";
                                    default -> throw new AssertionError(method.getName());
                                });
    }

    private InvoiceListGrid grid(List<WebElement> headers) {
        WebDriver driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class},
                                (p, method, args) -> {
                                    Assert.assertEquals(method.getName(), "findElements");
                                    Assert.assertEquals(
                                            args[0].toString(), "By.cssSelector: table thead th");
                                    return headers;
                                });
        return new InvoiceListGrid(null, driver);
    }

    @Test
    public void selectsTransactionDateInsteadOfAnEmptyActionHeader() {
        WebElement date = header("تاريخ الحركة\n(CLICK TO SORT DESCENDING)", true);
        var grid = grid(List.of(header("", true), header("الكود", true), date));
        Assert.assertSame(grid.findColumnHeader("التاريخ"), date);
        Assert.assertSame(grid.findColumnHeader("تاريخ الحركة"), date);
        Assert.assertEquals(grid.getColumnIndex("التاريخ"), 1);
        grid.sortInvoiceColumn("التاريخ", true);
    }

    @Test
    public void missingAndAmbiguousHeadersNeverSelectAnUnrelatedColumn() {
        Assert.expectThrows(
                IllegalStateException.class,
                () ->
                        grid(List.of(header("", true), header("الكود", true)))
                                .findColumnHeader("التاريخ"));
        Assert.expectThrows(
                IllegalStateException.class,
                () ->
                        grid(List.of(header("تاريخ الحركة", true), header("التاريخ", true)))
                                .findColumnHeader("التاريخ"));
        WebElement visible = header("تاريخ الحركة", true);
        Assert.assertSame(
                grid(List.of(header("تاريخ الحركة", false), visible)).findColumnHeader("التاريخ"),
                visible);
    }

    @Test
    public void ordersNumericCodesNumericallyAndLocalizedDatesChronologically() {
        InvoiceListGrid grid = grid(List.of());
        Assert.assertTrue(grid.compareOrderedValues("الكود", "9", "10") < 0);
        Assert.assertEquals(grid.compareOrderedValues("code", "009", "9"), 0);
        Assert.assertTrue(grid.compareOrderedValues("التاريخ", "31/01/2026", "01/02/2026") < 0);
        Assert.assertTrue(grid.compareOrderedValues("date", "2026-11-05", "2026-11-04") > 0);
    }
}
