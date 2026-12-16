package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.NativeCheckbox;
import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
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

    private void checkbox(String row) {
        var input =
                ready.until(
                        d ->
                                d.findElements(By.xpath(row + "//input[@type='checkbox']")).stream()
                                        .filter(
                                                e ->
                                                        Boolean.TRUE.equals(
                                                                VueComponentAccess.execute(
                                                                        d,
                                                                        """
                                                                        return arguments[0].parentElement.getClientRects().length>0 &&
                                                                          getComputedStyle(arguments[0].parentElement.parentElement).display!=='none';
                                                                        """,
                                                                        e)))
                                        .findFirst()
                                        .orElse(null));
        NativeCheckbox.set(driver, input, true);
    }

    private void awaitFlag(java.util.function.Predicate<String> persistedFlag, String flag) {
        // Checkbox models update optimistically; wait for independent owned service readback.
        ready.until(d -> persistedFlag.test(flag));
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
        String card =
                "//*[self::article or self::div][contains(concat(' ',normalize-space(@class),' '),'"
                        + " card ') or contains(concat(' ',normalize-space(@class),' '),'"
                        + " orders-modern__card ')][.//*[contains(@class,'badge-warning') or"
                        + " contains(@class,'orders-modern__badge--warning')][normalize-space(.)="
                        + ScreenPage.literal("# " + code)
                        + "]]"
                        + "[.//tr[.//td[contains(normalize-space(.),"
                        + ScreenPage.literal(itemName)
                        + ")]]]";
        ready.until(
                d -> {
                    var visible =
                            d.findElements(By.xpath(card)).stream()
                                    .filter(e -> e.isDisplayed())
                                    .toList();
                    if (visible.size() > 1)
                        throw new IllegalStateException("Ambiguous owned kitchen card");
                    return visible.size() == 1;
                });
        String row =
                card
                        + "//tr[.//td[contains(normalize-space(.),"
                        + ScreenPage.literal(itemName)
                        + ")]]";
        completeLines(card, row, source, verifiedDetails, persistedFlag);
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
        String card = ownedCard(code, itemName);
        ready.until(
                d -> {
                    var visible =
                            d.findElements(By.xpath(card)).stream()
                                    .filter(e -> e.isDisplayed())
                                    .toList();
                    if (visible.size() > 1)
                        throw new IllegalStateException("Ambiguous owned kitchen card");
                    return visible.size() == 1;
                });
        String row =
                card
                        + "//tr[.//td[contains(normalize-space(.),"
                        + ScreenPage.literal(itemName)
                        + ")]]";
        completeLines(card, row, source, verifiedDetails, persistedFlag);
    }

    private void completeLines(
            String card,
            String row,
            Map<String, Object> source,
            java.util.function.BooleanSupplier verifiedDetails,
            java.util.function.Predicate<String> persistedFlag) {
        String mechanism = String.valueOf(source.get("mechanism"));
        if (!List.of("PrepareAndDelivery", "DirectDelivery").contains(mechanism))
            throw new IllegalStateException("Unknown kitchen delivery mechanism");
        requireOwner(verifiedDetails);
        checkbox(row);
        if (mechanism.equals("PrepareAndDelivery")) {
            awaitFlag(persistedFlag, "isComplete");
            requireOwner(verifiedDetails);
            checkbox(row);
        }
        awaitFlag(persistedFlag, "isDelivered");
    }

    private static String ownedCard(String code, String itemName) {
        return "//*[self::article or self::div][contains(concat(' ',normalize-space(@class),' '),'"
                + " card ') or contains(concat(' ',normalize-space(@class),' '),'"
                + " orders-modern__card ')][.//*[contains(@class,'badge-warning') or"
                + " contains(@class,'orders-modern__badge--warning')][normalize-space(.)="
                + ScreenPage.literal("# " + code)
                + "]]"
                + "[.//tr[.//td[contains(normalize-space(.),"
                + ScreenPage.literal(itemName)
                + ")]]]";
    }
}
