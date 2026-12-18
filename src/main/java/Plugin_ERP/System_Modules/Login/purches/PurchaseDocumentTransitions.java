/* شرح الملف: مساعدة لفتح مستند الشراء وتعديله وحذفه أو تحويله ومتابعة المرتجع المرتبط به. فائدتها
 * متابعة انتقال عملية الشراء بين مستنداتها.
 */
package Plugin_ERP.System_Modules.Login.purches;

import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

final class PurchaseDocumentTransitions {
    private final PurchaseModulePage owner;
    private final WebDriver driver;
    private final Plugin_ERP.Bots.ElementActions utilites;
    private final WebDriverWait ready;

    PurchaseDocumentTransitions(PurchaseModulePage owner, WebDriver driver, WebDriverWait ready) {
        this.owner = owner;
        this.driver = driver;
        this.utilites = owner.context().elements();
        this.ready = ready;
    }

    void puLinkedReturn(Object invoiceId, String itemName) {
        owner.puOpen(
                "return-purch/new?sourceTransactionId="
                        + invoiceId
                        + "&sourceTransactionType=Purch");
        owner.puFormReady();
        ready.until(d -> owner.puLineCount(itemName) > 0);
    }

    void puConvertOwned(String supplier, String code, boolean toInvoice, String itemName) {
        puConvertOwned(supplier, code, null, toInvoice, itemName);
    }

    void puConvertOwned(
            String supplier,
            String code,
            Object expectedSourceId,
            boolean toInvoice,
            String itemName) {
        owner.puListScope(supplier);
        owner.puListText("filteredCode", code);
        var source =
                ready.until(
                        d -> {
                            var rows =
                                    owner.puListRows().stream()
                                            .filter(r -> code.equals(String.valueOf(r.get("code"))))
                                            .filter(
                                                    r ->
                                                            expectedSourceId == null
                                                                    || expectedSourceId.equals(
                                                                            r.get("id")))
                                            .toList();
                            if (rows.isEmpty()) return null;
                            if (rows.size() != 1)
                                throw new AssertionError(
                                        "Purchase conversion requires a unique source identity");
                            return rows.get(0);
                        });
        Object sourceId = source.get("id");
        String listUrl = driver.getCurrentUrl();
        String icon = toInvoice ? "repeat" : "refresh-cw";
        owner.puClick(
                By.cssSelector(
                        "tbody tr[data-pk='"
                                + sourceId
                                + "'] button [class*='"
                                + icon
                                + "'],tbody tr[id$='__row_"
                                + sourceId
                                + "'] button [class*='"
                                + icon
                                + "']"));
        ready.until(
                d ->
                        !d.getCurrentUrl().equals(listUrl)
                                && !d.getCurrentUrl().contains("purch-invoice-list")
                                && d.getCurrentUrl()
                                        .contains(toInvoice ? "purch-invoice" : "return-purch"));
        owner.puFormReady();
        ready.until(
                d ->
                        sourceId.equals(owner.puDocument().get("sourceTransactionId"))
                                && owner.puLineCount(itemName) > 0);
        ready.until(
                d ->
                        d.findElements(By.cssSelector("#loading-bg,div.b-overlay")).stream()
                                .noneMatch(WebElement::isDisplayed));
        utilites.waits().waitForOverlayToDisappear();
    }

    void puDeleteOwned(String supplier, String code) {
        owner.puListScope(supplier);
        owner.puListText("filteredCode", code);
        var source =
                ready.until(
                        d -> {
                            var rows = owner.puListRows();
                            return rows.size() == 1
                                            && code.equals(
                                                    String.valueOf(rows.getFirst().get("code")))
                                    ? rows.getFirst()
                                    : null;
                        });
        Object sourceId =
                Objects.requireNonNull(source.get("id"), "Owned purchase identity missing");
        By delete =
                By.cssSelector(
                        "tbody tr[data-pk='"
                                + sourceId
                                + "'] button[data-action-type='delete'],tbody tr[id$='__row_"
                                + sourceId
                                + "'] button[data-action-type='delete']");
        try {
            ready.withMessage(
                    "Native Delete control was not clickable for the verified owned purchase row");
            owner.puClick(delete);
        } catch (TimeoutException failure) {
            recordDeleteControls(supplier, sourceId, delete, failure);
            boolean disabled = false;
            try {
                disabled =
                        driver.findElements(delete).stream()
                                .anyMatch(control -> control.isDisplayed() && !control.isEnabled());
            } catch (RuntimeException unavailable) {
                failure.addSuppressed(unavailable);
            }
            throw new TimeoutException(
                    disabled
                            ? "The application keeps the verified owned purchase Delete control"
                                    + " disabled; no confirmation click was attempted"
                            : "Could not click the Delete control for the verified owned purchase row;"
                                    + " no confirmation click was attempted",
                    failure);
        }
        ready.withMessage("Native purchase Delete confirmation was not clickable");
        owner.puClick(By.cssSelector("button.swal2-confirm"));
        owner.puDismiss();
        owner.puWaitListIds(Set.of());
    }

    private void recordDeleteControls(
            String supplier, Object sourceId, By delete, TimeoutException failure) {
        try {
            var rows = new ArrayList<Map<String, Object>>();
            for (var row : driver.findElements(By.cssSelector("table tbody tr"))) {
                if (!row.getText().contains(supplier)) continue;
                var controls = new ArrayList<Map<String, Object>>();
                for (var control : row.findElements(By.cssSelector("button,a,[role=button]")))
                    controls.add(
                            Map.of(
                                    "tag", control.getTagName(),
                                    "visible", control.isDisplayed(),
                                    "enabled", control.isEnabled(),
                                    "action",
                                            Objects.toString(
                                                    control.getDomAttribute("data-action-type"),
                                                    ""),
                                    "disabled",
                                            Objects.toString(
                                                    control.getDomAttribute("disabled"), "")));
                rows.add(Map.of("html", row.getDomProperty("outerHTML"), "controls", controls));
            }
            io.qameta.allure.Allure.addAttachment(
                    "Owned purchase Delete control",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(
                            Map.of(
                                    "sourceId", sourceId,
                                    "matchingDeleteControls", driver.findElements(delete).size(),
                                    "rows", rows)),
                    ".json");
        } catch (RuntimeException unavailable) {
            failure.addSuppressed(unavailable);
        }
    }

    void puEdit(String route, Object id, String marker, String itemName) {
        owner.puOpen(route + "/edit/" + id);
        ready.until(
                d ->
                        d.findElements(By.cssSelector("form textarea[label-text='Notes']")).stream()
                                        .anyMatch(e -> marker.equals(e.getDomProperty("value")))
                                && owner.puLineCount(itemName) > 0);
    }
}
