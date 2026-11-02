/* شرح الملف: مساعدة للبحث عن القيود المسجلة وفتحها للتعديل أو الحذف. فائدتها الوصول للقيد المقصود
 * ومراجعة وجوده في القائمة.
 */
package Plugin_ERP.System_Modules.Login.GenralAccountant;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

import java.util.*;

final class VoucherRecordList {
    private final VouchersPage owner;
    private final WebDriver driver;
    private final Plugin_ERP.Bots.ElementActions utilites;
    private final Plugin_ERP.Bots.WaitManagement waitManagement;

    VoucherRecordList(VouchersPage owner, WebDriver driver) {
        this.owner = owner;
        this.driver = driver;
        this.utilites = owner.context().elements();
        this.waitManagement = owner.context().waits();
    }

    boolean hasVoucherMarkerInList(String marker) {
        return driver.findElements(By.xpath("//tr[@role='row' and @data-pk]")).stream()
                .anyMatch(row -> row.getText().contains(marker));
    }

    boolean hasVoucherMarkerPrefixInList(String markerPrefix) {
        return driver.findElements(By.xpath("//tr[@role='row' and @data-pk]")).stream()
                .anyMatch(row -> row.getText().contains(markerPrefix));
    }

    List<String> getVoucherRowsContaining(String marker) {
        return driver.findElements(By.xpath("//tr[@role='row' and @data-pk]")).stream()
                .map(WebElement::getText)
                .filter(text -> text.contains(marker))
                .toList();
    }

    void deleteVoucherRowsContaining(String markerPrefix) {
        List<WebElement> matches =
                driver.findElements(By.xpath("//tr[@role='row' and @data-pk]")).stream()
                        .filter(row -> row.getText().contains(markerPrefix))
                        .toList();
        for (WebElement match : matches) {
            String pk = match.getAttribute("data-pk");
            utilites.grid()
                    .deleteRowByPk(
                            pk,
                            By.xpath(
                                    "//tr[@data-pk='"
                                            + pk
                                            + "']//button[@data-action-type='delete']"),
                            owner.Clickyestodelet);
            waitManagement
                    .fluentWait()
                    .until(d -> d.findElements(By.xpath("//tr[@data-pk='" + pk + "']")).isEmpty());
        }
    }

    void editVoucherListRowByMarker(String marker) {
        By editButton = By.xpath(ownedRow(marker) + "//button[@data-action-type='edit']");
        utilites.ClickElement(editButton);
        waitManagement
                .fluentWait()
                .until(d -> !d.findElements(By.cssSelector("form #textarea")).isEmpty());
        waitManagement
                .fluentWait()
                .until(
                        d ->
                                marker.equals(
                                        d.findElement(By.id("textarea")).getDomProperty("value")));
    }

    void deleteVoucherListRowByMarker(String marker) {
        By row = By.xpath(ownedRow(marker));
        String pk = driver.findElement(row).getAttribute("data-pk");
        utilites.grid()
                .deleteRowByPk(
                        pk,
                        By.xpath("//tr[@data-pk='" + pk + "']//button[@data-action-type='delete']"),
                        owner.Clickyestodelet);
        waitManagement
                .fluentWait()
                .until(d -> d.findElements(By.xpath("//tr[@data-pk='" + pk + "']")).isEmpty());
    }

    private String ownedRow(String marker) {
        if (marker == null || !marker.startsWith("QA-BD-"))
            throw new AssertionError("Refusing an unowned voucher action");
        String row =
                "//tr[@role='row' and @data-pk and .//td[normalize-space(.)="
                        + Plugin_ERP.System_Modules.Login.Coverage.ScreenPage.literal(marker)
                        + "]]";
        waitManagement
                .fluentWait()
                .withMessage("لم يظهر قيد التجربة المحدد بملاحظاته " + marker)
                .until(
                        d -> {
                            var matches =
                                    d.findElements(By.xpath(row)).stream()
                                            .filter(WebElement::isDisplayed)
                                            .toList();
                            if (matches.size() > 1)
                                throw new AssertionError(
                                        "More than one voucher has the exact owned marker");
                            return matches.size() == 1;
                        });
        return row;
    }
}
