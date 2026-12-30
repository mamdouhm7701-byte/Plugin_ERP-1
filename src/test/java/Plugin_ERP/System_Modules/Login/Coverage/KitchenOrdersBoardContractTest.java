/* شرح الملف: يثبت أن بطاقة المطبخ المملوكة تُعرَّف بالكود واسم الصنف معًا. */
package Plugin_ERP.System_Modules.Login.Coverage;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.jsoup.Jsoup;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class KitchenOrdersBoardContractTest {
    @Test
    public void ownedCardRequiresBothInvoiceCodeAndItemName() {
        String xpath = KitchenOrdersBoardPage.cardXpath("15", "QA-SP-owned");
        Assert.assertTrue(xpath.contains("# 15"));
        Assert.assertTrue(xpath.contains("QA-SP-owned"));
        Assert.assertFalse(xpath.contains("CloseAllCompletedKitchenTransaction"));
    }

    @Test
    public void ownedTableBadgeRequiresTheExactOwnedTableCode() {
        String xpath = KitchenOrdersBoardPage.tableXpath("7");
        Assert.assertTrue(xpath.contains("# 7"));
        Assert.assertFalse(xpath.contains("CloseAllCompletedKitchenTransaction"));
    }

    @Test
    public void itemNoteMatchesClassicAndModernLinesExactly() {
        var board =
                Jsoup.parse(
                        """
            <div class="card"><span class="badge badge-warning"> # 9 </span>
              <table><tr><td><p>طبق</p>
                <p class="mb-25 mt-25 text-danger h5"><span>- </span>بدون بصل </p>
              </td></tr></table></div>
            <article class="orders-modern__card"><span class="orders-modern__badge--warning"># 10</span>
              <table><tr><td><p class="orders-modern__item-name">طبق</p>
                <p class="orders-modern__item-notes mb-0">- بدون بصل</p>
              </td></tr></table></article>
            """);
        for (var code : List.of("9", "10")) {
            var target = KitchenOrdersBoardPage.cardXpath(code, "طبق");
            Assert.assertEquals(
                    board.selectXpath(target + KitchenOrdersBoardPage.notesXpath("طبق", "بدون بصل"))
                            .size(),
                    1);
            Assert.assertTrue(
                    board.selectXpath(target + KitchenOrdersBoardPage.notesXpath("طبق", "بدون"))
                            .isEmpty());
        }
    }

    @Test
    public void retainedOrdersOutsideTheRtlViewportAreRevealedBeforeTestingVisibility() {
        var scrolled = new AtomicBoolean();
        var card =
                (WebElement)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebElement.class},
                                (proxy, method, args) -> {
                                    Assert.assertEquals(method.getName(), "isDisplayed");
                                    return scrolled.get();
                                });
        var driver =
                (WebDriver)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class<?>[] {WebDriver.class, JavascriptExecutor.class},
                                (proxy, method, args) -> {
                                    if (method.getName().equals("findElements"))
                                        return List.of(card);
                                    Assert.assertEquals(method.getName(), "executeScript");
                                    Assert.assertTrue(
                                            args[0].toString().contains("scrollIntoView"));
                                    Assert.assertSame(((Object[]) args[1])[0], card);
                                    scrolled.set(true);
                                    return null;
                                });
        Assert.assertTrue(new KitchenOrdersBoardPage(driver).cardVisible("9", "QA-SP-owned"));
    }

    @Test
    public void invoiceNotesAndOtherItemsCannotSatisfyTheLineNoteCheck() {
        var board =
                Jsoup.parse(
                        """
            <div class="card"><span class="badge badge-warning"> # 9 </span>
              <div class="bg-light">بدون بصل</div>
              <table><tr><td><p>QA-SP-owned</p></td></tr>
                <tr><td><p>QA-SP-other</p><p class="text-danger">- بدون بصل</p></td></tr>
              </table></div>
            <div class="card"><span class="badge badge-warning"> # 19 </span>
              <table><tr><td><p>QA-SP-owned-2</p><p class="text-danger">- بدون بصل</p></td></tr>
              </table></div>
            """);
        var target = KitchenOrdersBoardPage.cardXpath("9", "QA-SP-owned");
        Assert.assertEquals(board.selectXpath(target).size(), 1);
        Assert.assertTrue(
                board.selectXpath(KitchenOrdersBoardPage.cardXpath("19", "QA-SP-owned")).isEmpty());
        Assert.assertTrue(
                board.selectXpath(
                                target
                                        + KitchenOrdersBoardPage.notesXpath(
                                                "QA-SP-owned", "بدون بصل"))
                        .isEmpty());
    }

    @Test
    public void completedSearchAndReopeningUseTheInvoiceColumnOnly() {
        var modal =
                Jsoup.parse(
                        """
                <div class="modal show"><table><tbody>
                  <tr><td>19</td><td>9</td><td>90</td></tr>
                  <tr><td>9</td><td>11</td><td>115</td></tr>
                </tbody></table></div>
                """);
        var matches = modal.selectXpath(KitchenOrdersBoardPage.completedRow("9"));
        Assert.assertEquals(matches.size(), 1);
        Assert.assertEquals(matches.first().text(), "9 11 115");
        Assert.assertTrue(modal.selectXpath(KitchenOrdersBoardPage.completedRow("1")).isEmpty());
    }
}
