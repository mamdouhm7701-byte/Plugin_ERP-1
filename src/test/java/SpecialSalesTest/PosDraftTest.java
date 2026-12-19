/* Unsaved POS basket scenarios for sales review v2. */
package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.SpecialSales.*;
import org.testng.Assert;

public final class PosDraftTest extends SpecialSalesScenario {
    @Override
    protected SpecialSalesPage createPage() {
        return new PointOfSalePage(driver);
    }

    private void assertBasket(String net, String quantity) {
        Assert.assertEquals(lines().size(), 1);
        var row = (java.util.Map<?, ?>) lines().getFirst();
        Assert.assertEquals(row.get("itemId"), item.id());
        number(row.get("quantity"), quantity);
        number(row.get("price"), "100");
        number(page.document().get("net"), net);
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("إغلاق نافذة «الفواتير» مع الاحتفاظ بالسطر غير المحفوظ")
    @io.qameta.allure.Description(
            "SL-GAP-06 | تختفي النافذة في المرتين وتعود إمكانية التعامل مع المستند نفسه. يبقى سطر"
                    + " واحد للصنف بكمية وحدتين وبالسعر والإجمالي السابقين دون تكرار أو فقد.")
    public void closingInvoiceBrowserKeepsUnsavedBasket() {

        var pos = (PointOfSalePage) page;
        add();
        page.quantity(item.name(), "2");
        var screen = new Plugin_ERP.System_Modules.Login.Coverage.ScreenPage(driver);
        screen.settled();
        String net = page.document().get("net").toString();
        assertBasket(net, "2");
        for (boolean escape : new boolean[] {true, false}) {
            pos.invoices();
            var code = org.openqa.selenium.By.cssSelector("input[name=code]");
            var input = screen.visibleElement(code);
            String action = escape ? "Escape" : "close button";
            io.qameta.allure.Allure.step("Invoice browser close: " + action);
            if (escape) {
                input.click();
                input.sendKeys(org.openqa.selenium.Keys.ESCAPE);
            } else screen.click(org.openqa.selenium.By.cssSelector("button[aria-label=Close]"));
            new org.openqa.selenium.support.ui.WebDriverWait(
                            driver, java.time.Duration.ofSeconds(25))
                    .withMessage("Invoice browser still visible after " + action)
                    .until(d -> !screen.visible(code));
            assertBasket(net, "2");
        }
    }

    @org.testng.annotations.Test
    @io.qameta.allure.Story("إظهار اختيار العميل مع بقاء سلة البيع عند التبديل إلى الآجل")
    @io.qameta.allure.Description(
            "SL-GAP-33 | يظهر حقل العميل في وضع الآجل، ثم يعود العرض النقدي دون فقد الصنف أو مضاعفة"
                    + " كميته أو تغيير الصافي لنفس الأسعار.")
    public void creditCustomerSelectorPreservesBasket() {

        var pos = (PointOfSalePage) page;
        pos.cash();
        add();
        var screen = new Plugin_ERP.System_Modules.Login.Coverage.ScreenPage(driver);
        screen.settled();
        String net = page.document().get("net").toString();
        assertBasket(net, "1");
        pos.credit();
        var customerInput =
                screen.visibleElement(
                        org.openqa.selenium.By.xpath(
                                "//fieldset[.//legend[normalize-space(.)='العميل']]//input"));
        customerInput.click();
        customerInput.sendKeys(org.openqa.selenium.Keys.ESCAPE);
        pos.cash();
        Assert.assertEquals(page.document().get("paymentType"), "Cash");
        assertBasket(net, "1");
    }
}
