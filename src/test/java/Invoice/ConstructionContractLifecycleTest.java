/* شرح الملف: يتحقق أن العقد غير المرتبط يحذف وحده، وأن تعديل عقد مفوتر جزئيًا أو كليًا لا يغير الفاتورة السابقة ولا أثرها، ويحدث المتبقي الصحيح. */
package Invoice;

import io.qameta.allure.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class ConstructionContractLifecycleTest extends ConstructionContractScenario {
    @Test
    @Story("حذف عقد غير مفوتر مع بقاء عقد المقارنة والمخزون ورصيد العميل")
    public void deletesOnlyOwnedUnlinkedContract() {
        var target = createOwnedContract("2");
        var control = createOwnedContract("1");
        var controlBefore = data.read(control);
        var balanceBefore = customerBalance(data.read(customer));
        var stockBefore = data.balance(item, 1);
        marker = target.name();
        endpoint = CONTRACT;
        page.slOpen("contracts/edit/" + target.id());
        page.slFormReady();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> target.id().equals(page.slDocument().get("id")));
        Assert.assertTrue(page.slHasDocumentDeleteAction(), "العقد غير المرتبط يجب أن يتيح الحذف");
        var button =
                new WebDriverWait(driver, Duration.ofSeconds(15))
                        .until(
                                d ->
                                        d
                                                .findElements(
                                                        By.xpath(
                                                                "//button[not(ancestor::tbody) and (@data-action-type='delete' or normalize-space()='حذف' or @title='حذف')] | //a[@role='menuitem' and normalize-space()='حذف']"))
                                                .stream()
                                                .filter(WebElement::isDisplayed)
                                                .filter(WebElement::isEnabled)
                                                .findFirst()
                                                .orElse(null));
        button.click();
        new WebDriverWait(driver, Duration.ofSeconds(15))
                .until(
                        ExpectedConditions.elementToBeClickable(
                                By.cssSelector("button.swal2-confirm")))
                .click();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("العقد غير المرتبط ما زال محفوظًا بعد الحذف")
                .until(d -> data.read(target) == null);
        Assert.assertNotNull(data.read(control), "الحذف يجب ألا يمس عقد المقارنة");
        Assert.assertEquals(data.read(control).get("code"), controlBefore.get("code"));
        sameNumber(data.balance(item, 1), stockBefore.toString());
        Assert.assertEquals(customerBalance(data.read(customer)).compareTo(balanceBefore), 0);
    }

    @DataProvider
    public Object[][] billedQuantities() {
        return new Object[][] {{"1"}, {"2"}};
    }

    @Test(dataProvider = "billedQuantities")
    @Story("تعديل كمية عقد مرتبط بفاتورة دون تغيير الفاتورة أو المخزون أو رصيد العميل")
    public void editsLinkedContractWithoutRewritingItsInvoice(String billedQuantity) {
        var contract = createOwnedContract("2");
        var invoice = bill(contract, "2", billedQuantity, "linked-edit");
        var invoiceBefore = data.read(invoice);
        var balanceBefore = customerBalance(data.read(customer));
        var stockBefore = data.balance(item, 1);
        marker = contract.name();
        endpoint = CONTRACT;
        page.slOpen("contracts/edit/" + contract.id());
        page.slFormReady();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(d -> contract.id().equals(page.slDocument().get("id")));
        page.slCapture(marker, data.store(1).id(), item.id(), CONTRACT);
        page.slQuantity(item.name(), "3");
        page.slNotes(marker);
        var updated = saveOwned(expected("3"));
        Assert.assertEquals(updated.id(), contract.id());
        assertLine(data.read(updated), item, "3");
        var invoiceAfter = data.read(invoice);
        for (String field :
                List.of(
                        "code",
                        "dealerId",
                        "storeId",
                        "sourceTransactionId",
                        "sourceTransactionType",
                        "netBeforeTaxes",
                        "totalTaxes",
                        "net"))
            Assert.assertEquals(
                    invoiceAfter.get(field),
                    invoiceBefore.get(field),
                    "تعديل العقد يجب ألا يغير الفاتورة السابقة: " + field);
        assertLine(invoiceAfter, item, billedQuantity);
        sameNumber(data.balance(item, 1), stockBefore.toString());
        Assert.assertEquals(
                customerBalance(data.read(customer)).compareTo(balanceBefore),
                0,
                "تعديل العقد وحده لا ينشئ حركة مالية جديدة");
        assertRemaining(
                contract,
                new BigDecimal("3").subtract(new BigDecimal(billedQuantity)).toPlainString());
    }
}
