/* شرح الملف: يتأكد أن تأخر فتح نموذج الصنف لا يؤدي لضغط «جديد» عدة مرات ومسح البيانات، وأن النموذج المفتوح لا يُفتح من جديد. */
package Plugin_ERP.System_Modules.Login.Products;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class ProductNewFormTest {
    @Test
    public void delayedFormDoesNotReceiveRepeatedNewClicks() {
        var clicks = new AtomicInteger();
        var reads = new AtomicInteger();
        var page =
                new ProductsModulePage(driver()) {
                    @Override
                    public boolean prFormVisible() {
                        return reads.incrementAndGet() >= 4;
                    }

                    @Override
                    protected void prClick(By locator) {
                        clicks.incrementAndGet();
                    }
                };
        page.prNew();
        Assert.assertEquals(clicks.get(), 1);
    }

    @Test
    public void alreadyOpenFormKeepsItsEnteredData() {
        var page =
                new ProductsModulePage(driver()) {
                    @Override
                    public boolean prFormVisible() {
                        return true;
                    }

                    @Override
                    protected void prClick(By locator) {
                        Assert.fail("Do not reset an open form");
                    }
                };
        page.prNew();
    }

    private WebDriver driver() {
        return (WebDriver)
                Proxy.newProxyInstance(
                        getClass().getClassLoader(),
                        new Class<?>[] {WebDriver.class},
                        (proxy, method, args) -> {
                            if (method.getName().equals("getCurrentUrl"))
                                return "https://erp.example/#/items";
                            if (method.getName().equals("toString")) return "product-new-form";
                            throw new AssertionError(
                                    "Unexpected browser action: " + method.getName());
                        });
    }
}
