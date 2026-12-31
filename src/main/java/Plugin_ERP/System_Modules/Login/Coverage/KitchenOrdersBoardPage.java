/* شرح الملف: يقرأ لوحة طلبات المطبخ ويصفّي التصنيف والإخفاء والفواتير المكتملة لطلب مملوك واحد، دون إغلاق جماعي. */
package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.BranchProfiles.BranchProfileGuard;
import Plugin_ERP.Util.NativeCheckbox;
import Plugin_ERP.Util.VueComponentAccess;
import java.time.Duration;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Source: restaurant-orders board filters categoryId, hideCompleatedOrders and completed invoices.
 */
public final class KitchenOrdersBoardPage {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final BranchProfileGuard guard = BranchProfileGuard.capture();
    private final WebDriverWait ready;

    public KitchenOrdersBoardPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        ready = new WebDriverWait(driver, Duration.ofSeconds(30));
        ready.ignoring(StaleElementReferenceException.class);
    }

    public void open() {
        guard.verify(driver);
        screen.open("restaurant-orders", label("restaurantOrders"));
        ready.until(d -> ordersReady());
        screen.settled();
    }

    public boolean cardVisible(String code, String itemName) {
        guard.verify(driver);
        return visibleCard(driver, card(code, itemName)) != null;
    }

    static WebElement visibleCard(WebDriver driver, String xpath) {
        // The classic RTL board puts every order in one horizontal overflow container.
        WebElement match = null;
        for (var candidate : driver.findElements(By.xpath(xpath))) {
            VueComponentAccess.execute(
                    driver,
                    "arguments[0].scrollIntoView({block:'nearest',inline:'center',behavior:'instant'})",
                    candidate);
            if (!candidate.isDisplayed()) continue;
            if (match != null) throw new IllegalStateException("Ambiguous owned kitchen card");
            match = candidate;
        }
        return match;
    }

    public void requireCard(String code, String itemName) {
        ready.withMessage("Owned kitchen card is missing: " + code)
                .until(d -> cardVisible(code, itemName));
    }

    public void requireNoCard(String code, String itemName) {
        ready.withMessage("Kitchen card stayed visible: " + code)
                .until(d -> !cardVisible(code, itemName));
    }

    public boolean cardShowsTable(String code, String itemName, String tableCode) {
        return cardVisible(code, itemName)
                && driver
                        .findElements(By.xpath(card(code, itemName) + tableBadge(tableCode)))
                        .stream()
                        .anyMatch(WebElement::isDisplayed);
    }

    public void requireTable(String code, String itemName, String tableCode) {
        ready.withMessage("Owned kitchen card is missing table " + tableCode)
                .until(d -> cardShowsTable(code, itemName, tableCode));
    }

    public boolean cardShowsLabel(String code, String itemName, String key) {
        guard.verify(driver);
        var match = visibleCard(driver, card(code, itemName));
        return match != null
                && match.findElements(By.xpath(typeLabel(label(key)))).stream()
                        .anyMatch(WebElement::isDisplayed);
    }

    static String typeLabel(String text) {
        return ".//span[parent::p[contains(concat(' ',normalize-space(@class),' '),' card-header-title ')]"
                + " or contains(concat(' ',normalize-space(@class),' '),' orders-modern__inv-type ')]"
                + "[normalize-space(.)="
                + ScreenPage.literal(text)
                + "]";
    }

    public void requireLabel(String code, String itemName, String key) {
        requireCard(code, itemName);
        if (!cardShowsLabel(code, itemName, key))
            throw new AssertionError(
                    "بطاقة طلب المطبخ رقم "
                            + code
                            + " ظاهرة ولكن عنوانها لا يعرض نوع الطلب «"
                            + label(key)
                            + "»");
    }

    public boolean cardShowsNotes(String code, String itemName, String notes) {
        return cardVisible(code, itemName)
                && driver
                        .findElements(By.xpath(card(code, itemName) + notesXpath(itemName, notes)))
                        .stream()
                        .anyMatch(WebElement::isDisplayed);
    }

    public void requireNotes(String code, String itemName, String notes) {
        ready.withMessage("Kitchen card " + code + " does not show the note under the ordered item")
                .until(d -> cardShowsNotes(code, itemName, notes));
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> listed(Object id) {
        guard.verify(driver);
        Object value =
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root().$router.currentRoute;
                        if(r.path!=='/restaurant-orders')throw Error('Unexpected kitchen route');
                        const q=[r.matched.at(-1)?.instances?.default];
                        while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                          if(!Array.isArray(vm.orders))continue;
                          const row=vm.orders.find(x=>String(x.id)===String(arguments[0]));
                          if(!row)return null;
                          return {id:row.id,code:row.code,notes:row.notes,tableCode:row.tableCode,
                            restaurantInvoiceType:row.restaurantInvoiceType,
                            lines:(row.lines||[]).map(x=>({itemId:x.itemId,itemArabicName:x.itemArabicName,notes:x.notes,
                              isComplete:x.isComplete,isDelivered:x.isDelivered}))};
                        }return null;
                        """,
                        id);
        return value instanceof Map<?, ?> ? (Map<String, Object>) value : null;
    }

    public void selectCategory(String name) {
        guard.verify(driver);
        var modern =
                driver
                        .findElements(
                                By.xpath(
                                        "//button[contains(@class,'orders-modern__chip')][normalize-space(.)="
                                                + ScreenPage.literal(name)
                                                + "]"))
                        .stream()
                        .filter(e -> e.isDisplayed())
                        .toList();
        if (modern.size() == 1) modern.getFirst().click();
        else
            screen.click(
                    By.xpath(
                            "//article[contains(@class,'feature2')][.//span[normalize-space(.)="
                                    + ScreenPage.literal(name)
                                    + "]]"));
        ready.until(d -> ordersReady());
        screen.settled();
    }

    public void hideCompleted(boolean hide) {
        guard.verify(driver);
        if (hiddenCompleted() == hide) return;
        var input =
                ready.until(
                        d ->
                                d
                                        .findElements(By.cssSelector("input[name='check-button']"))
                                        .stream()
                                        .filter(e -> e.isDisplayed() || e.isEnabled())
                                        .findFirst()
                                        .orElse(null));
        NativeCheckbox.set(driver, input, hide);
        ready.until(d -> hiddenCompleted() == hide && ordersReady());
        screen.settled();
    }

    public void openCompletedInvoices() {
        guard.verify(driver);
        Object opened =
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root().$router.currentRoute;
                        if(r.path!=='/restaurant-orders')throw Error('Unexpected kitchen route');
                        const q=[r.matched.at(-1)?.instances?.default];
                        while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                          if(typeof vm.openInvModal==='function'){vm.openInvModal();return true;}
                        }return false;
                        """);
        if (!Boolean.TRUE.equals(opened))
            throw new IllegalStateException("Completed kitchen invoices control is unavailable");
        ready.until(
                d ->
                        d.findElements(By.cssSelector(".modal.show")).stream()
                                .anyMatch(e -> e.isDisplayed()));
        screen.settled();
    }

    public boolean completedShows(String code) {
        guard.verify(driver);
        return driver.findElements(By.xpath(completedRow(code))).stream()
                .anyMatch(WebElement::isDisplayed);
    }

    static String completedRow(String code) {
        // Only the first column is the invoice code. Table numbers and amounts can coincide.
        return "//*[contains(concat(' ',normalize-space(@class),' '),' modal ') and "
                + "contains(concat(' ',normalize-space(@class),' '),' show ')]"
                + "//tbody/tr[td[1][normalize-space(.)="
                + ScreenPage.literal(code)
                + "]]";
    }

    public void setCompletedRange(String from, String to) {
        guard.verify(driver);
        VueComponentAccess.execute(
                driver,
                """
                const r=erpVue.root().$router.currentRoute;
                const q=[r.matched.at(-1)?.instances?.default];
                while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                  if(!vm.filter||!vm.$refs||!vm.$refs['inv-modal'])continue;
                  vm.$set(vm.filter,'FromDate',arguments[0]);
                  vm.$set(vm.filter,'ToDate',arguments[1]);
                  if(vm.$refs['inv-table']&&vm.$refs['inv-table'].refreshTable)vm.$refs['inv-table'].refreshTable();
                  return true;
                }return false;
                """,
                from,
                to);
        screen.settled();
    }

    public void searchCompleted(String term) {
        guard.verify(driver);
        var search = By.cssSelector(".modal.show input[placeholder='" + label("search") + "']");
        var fields = driver.findElements(search);
        if (!fields.isEmpty()
                && fields.stream().noneMatch(WebElement::isDisplayed)
                && fields.stream()
                        .allMatch(
                                field ->
                                        !field.findElements(
                                                        By.xpath(
                                                                "./ancestor::*[contains(concat(' ',normalize-space(@class),' '),' d-none ')]"))
                                                .isEmpty()))
            throw new AssertionError(
                    "حقل البحث موجود لكن شريط البحث مخفي في نافذة الفواتير المكتملة (d-none)");
        Plugin_ERP.Util.SearchInput.submit(driver, search, term == null ? "" : term);
        screen.settled();
    }

    public void setCompletedTable(Object tableId) {
        guard.verify(driver);
        VueComponentAccess.execute(
                driver,
                """
                const r=erpVue.root().$router.currentRoute;
                const q=[r.matched.at(-1)?.instances?.default];
                while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                  if(!vm.filter||!vm.$refs||!vm.$refs['inv-modal'])continue;
                  vm.$set(vm.filter,'TableId',arguments[0]===''?null:arguments[0]);
                  if(vm.$refs['inv-table']&&vm.$refs['inv-table'].refreshTable)vm.$refs['inv-table'].refreshTable();
                  return true;
                }return false;
                """,
                tableId == null ? "" : tableId);
        screen.settled();
    }

    public void reopenOwned(
            Object id, String code, java.util.function.BooleanSupplier verifiedDetails) {
        guard.verify(driver);
        if (!verifiedDetails.getAsBoolean())
            throw new IllegalStateException("Owned kitchen detail readback no longer matches");
        if (!completedShows(code))
            throw new IllegalStateException(
                    "Owned completed kitchen invoice is not listed: " + code);
        String retrive = label("retrive");
        var buttons =
                driver
                        .findElements(
                                By.xpath(
                                        completedRow(code)
                                                + "//button[normalize-space(.)="
                                                + ScreenPage.literal(retrive)
                                                + "]"))
                        .stream()
                        .filter(e -> e.isDisplayed())
                        .toList();
        if (buttons.size() != 1)
            throw new IllegalStateException("Owned kitchen reopen control is ambiguous: " + code);
        buttons.getFirst().click();
        ready.withMessage("Owned kitchen order did not reopen: " + code)
                .until(d -> listed(id) != null);
        screen.settled();
    }

    public void closeCompletedInvoices() {
        screen.closeModal();
    }

    static String cardXpath(String code, String itemName) {
        return card(code, itemName);
    }

    static String tableXpath(String tableCode) {
        return tableBadge(tableCode);
    }

    static String notesXpath(String itemName, String notes) {
        return itemRow(itemName)
                + "/td[1]/p[contains(concat(' ',normalize-space(@class),' '),' text-danger ')"
                + " or contains(concat(' ',normalize-space(@class),' '),' orders-modern__item-notes ')]"
                + "[starts-with(normalize-space(.),'-') and normalize-space(substring-after(.,'-'))="
                + ScreenPage.literal(notes)
                + "]";
    }

    private boolean ordersReady() {
        return Boolean.TRUE.equals(
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root().$router.currentRoute;
                        if(r.path!=='/restaurant-orders')return false;
                        const q=[r.matched.at(-1)?.instances?.default];
                        while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                          if(Array.isArray(vm.orders))return true;
                        }return false;
                        """));
    }

    private boolean hiddenCompleted() {
        return Boolean.TRUE.equals(
                VueComponentAccess.execute(
                        driver,
                        """
                        const r=erpVue.root().$router.currentRoute;
                        const q=[r.matched.at(-1)?.instances?.default];
                        while(q.length){const vm=q.shift();if(!vm)continue;q.push(...(erpVue.children(vm)||[]));
                          if(typeof vm.hideCompleatedOrders==='boolean')return vm.hideCompleatedOrders;
                        }return false;
                        """));
    }

    private String label(String key) {
        return String.valueOf(
                        VueComponentAccess.execute(
                                driver, "return erpVue.root().$t(arguments[0]);", key))
                .trim();
    }

    private static String card(String code, String itemName) {
        return "//*[self::article or self::div][contains(concat(' ',normalize-space(@class),' '),'"
                + " card ') or contains(concat(' ',normalize-space(@class),' '),'"
                + " orders-modern__card ')][.//*[contains(@class,'badge-warning') or"
                + " contains(@class,'orders-modern__badge--warning')][normalize-space(.)="
                + ScreenPage.literal("# " + code)
                + "]]"
                + "[."
                + itemRow(itemName)
                + "]";
    }

    static String itemRow(String itemName) {
        return "//tr[.//td[1]//p[1][normalize-space(.)=" + ScreenPage.literal(itemName) + "]]";
    }

    private static String tableBadge(String tableCode) {
        return "//*[contains(@class,'badge-dark') or contains(@class,'orders-modern__badge--dark')][normalize-space(.)="
                + ScreenPage.literal("# " + tableCode)
                + "]";
    }
}
