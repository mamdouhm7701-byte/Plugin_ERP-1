package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Completes only one identity-checked owned kitchen order; exposes no close-all action. */
public final class KitchenOrderCompletionPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();
    private final WebDriverWait ready;

    public KitchenOrderCompletionPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        ready = new WebDriverWait(driver, Duration.ofSeconds(30));
        ready.ignoring(org.openqa.selenium.StaleElementReferenceException.class);
    }

    private String label(String key) {
        return String.valueOf(
                        VueComponentAccess.execute(
                                driver, "return erpVue.root().$t(arguments[0]);", key))
                .trim();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> order(Object id) {
        guard.verify(driver);
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root().$router.currentRoute;
                        if(r.path!=='/restaurant-orders')throw Error('Unexpected kitchen route');
                        const q=[r.matched.at(-1)?.instances?.default];
                        while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                          if(!Array.isArray(vm.orders))continue;
                          const rows=vm.orders.filter(x=>String(x.id)===String(arguments[0]));
                          if(rows.length>1)throw Error('Duplicate owned kitchen identity');
                          const row=rows[0];if(!row)return null;
                          return {id:row.id,code:row.code,notes:row.notes,
                            mechanism:erpVue.root().$store.getters['app/currentBranch'].deliveryMechanism,
                            lines:row.lines.map(x=>({itemId:x.itemId,isComplete:x.isComplete,isDelivered:x.isDelivered}))};
                        }return null;
                        """,
                        id);
    }

    static WebElement lineCheckbox(WebDriver driver, String card, String itemName) {
        var owned = KitchenOrdersBoardPage.visibleCard(driver, card);
        if (owned == null) return null;
        // Bootstrap hides the native input with opacity. The inactive preparation/delivery
        // group, in contrast, has no layout box at all.
        var inputs =
                owned
                        .findElements(
                                By.xpath(
                                        "."
                                                + KitchenOrdersBoardPage.itemRow(itemName)
                                                + "//input[@type='checkbox']"))
                        .stream()
                        .filter(
                                e ->
                                        Boolean.TRUE.equals(
                                                VueComponentAccess.execute(
                                                        driver,
                                                        "return arguments[0].getClientRects().length>0;",
                                                        e)))
                        .toList();
        if (inputs.size() > 1)
            throw new IllegalStateException("Ambiguous checkbox on the owned kitchen line");
        return inputs.isEmpty() || !inputs.getFirst().isEnabled() ? null : inputs.getFirst();
    }

    static void selectLine(WebElement input) {
        // Horizontal scrolling and board refreshes can move another card under a pointer.
        // Target the native checkbox itself. Never replay the key after an uncertain outcome.
        if (!input.isSelected()) input.sendKeys(Keys.SPACE);
    }

    private void markLine(
            String card,
            String itemName,
            String flag,
            java.util.function.BooleanSupplier verifiedDetails,
            java.util.function.Predicate<String> persistedFlag) {
        requireOwner(verifiedDetails);
        if (persistedFlag.test(flag)) return;
        var input =
                ready.withMessage("Missing enabled kitchen checkbox for " + flag)
                        .until(d -> lineCheckbox(d, card, itemName));
        selectLine(input);
        // Vue updates optimistically and may replace the input on a phase change.
        ready.withMessage("Owned kitchen line did not persist " + flag)
                .until(d -> persistedFlag.test(flag));
    }

    static boolean ownedMetadata(
            Map<String, Object> listed,
            Object id,
            String code,
            String marker,
            Object itemId,
            boolean verifiedDetails) {
        if (!verifiedDetails
                || !String.valueOf(id).equals(String.valueOf(listed.get("id")))
                || !code.equals(String.valueOf(listed.get("code")))) return false;
        if (listed.get("notes") != null && !marker.equals(listed.get("notes"))) return false;
        if (!(listed.get("lines") instanceof List<?> lines) || lines.isEmpty()) return false;
        return lines.stream()
                .allMatch(
                        v ->
                                v instanceof Map<?, ?> line
                                        && (line.get("itemId") == null
                                                || String.valueOf(itemId)
                                                        .equals(
                                                                String.valueOf(
                                                                        line.get("itemId")))));
    }

    private void requireOwner(java.util.function.BooleanSupplier verifiedDetails) {
        guard.verify(driver);
        if (!verifiedDetails.getAsBoolean())
            throw new IllegalStateException("Owned kitchen detail readback no longer matches");
    }

    public void complete(
            Object id,
            String code,
            String marker,
            Object itemId,
            String itemName,
            java.util.function.BooleanSupplier verifiedDetails,
            java.util.function.Predicate<String> persistedFlag) {
        guard.verify(driver);
        screen.open("restaurant-orders", label("restaurantOrders"));
        var source = ready.until(d -> order(id));
        // The kitchen projection may omit notes/item IDs. Exact owned detail proof is mandatory;
        // any identity fields it does expose must still agree with that independently read record.
        if (!ownedMetadata(source, id, code, marker, itemId, verifiedDetails.getAsBoolean()))
            throw new IllegalStateException("Kitchen order ownership identity does not match");
        String card = KitchenOrdersBoardPage.cardXpath(code, itemName);
        ready.until(d -> KitchenOrdersBoardPage.visibleCard(d, card));
        completeLines(card, itemName, source, verifiedDetails, persistedFlag);
        requireOwner(verifiedDetails);
        screen.click(
                By.xpath(
                        card
                                + "//button[normalize-space(.)="
                                + ScreenPage.literal(label("done"))
                                + "]"));
    }

    public void completeLines(
            Object id,
            String code,
            String marker,
            Object itemId,
            String itemName,
            java.util.function.BooleanSupplier verifiedDetails,
            java.util.function.Predicate<String> persistedFlag) {
        guard.verify(driver);
        screen.open("restaurant-orders", label("restaurantOrders"));
        var source = ready.until(d -> order(id));
        if (!ownedMetadata(source, id, code, marker, itemId, verifiedDetails.getAsBoolean()))
            throw new IllegalStateException("Kitchen order ownership identity does not match");
        String card = KitchenOrdersBoardPage.cardXpath(code, itemName);
        ready.until(d -> KitchenOrdersBoardPage.visibleCard(d, card));
        completeLines(card, itemName, source, verifiedDetails, persistedFlag);
    }

    private void completeLines(
            String card,
            String itemName,
            Map<String, Object> source,
            java.util.function.BooleanSupplier verifiedDetails,
            java.util.function.Predicate<String> persistedFlag) {
        String mechanism = String.valueOf(source.get("mechanism"));
        if (!List.of("PrepareAndDelivery", "DirectDelivery").contains(mechanism))
            throw new IllegalStateException("Unknown kitchen delivery mechanism");
        if (mechanism.equals("PrepareAndDelivery"))
            markLine(card, itemName, "isComplete", verifiedDetails, persistedFlag);
        markLine(card, itemName, "isDelivered", verifiedDetails, persistedFlag);
    }
}
