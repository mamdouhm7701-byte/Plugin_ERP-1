/* شرح الملف: شاشة فاتورة المطعم: بنختار نوع الطلب والطاولة والأصناف والخصم ثم نسجل الدفع ونغلق
 * الفاتورة. فائدتها متابعة طلبات المطعم وتحصيل قيمتها.
 */
package Plugin_ERP.System_Modules.Login.SpecialSales;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import io.qameta.allure.Step;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.*;
import org.openqa.selenium.support.pagefactory.ByChained;

public final class RestaurantInvoicePage extends SpecialSalesPage {
    public RestaurantInvoicePage(WebDriver driver) {
        super(driver);
    }

    public String route() {
        return "restaurant-menu";
    }

    public String endpoint() {
        return "ItemTransactions-RestaurantSales";
    }

    public String channel() {
        return "Resturant";
    }

    @Override
    public void open() {
        super.open();
        closeModal();
        type("خارجية");
    }

    @Step("اختيار نوع الطلب: {label}")
    public void type(String label) {
        click(
                By.xpath(
                        "//section[@id='options']//h6[normalize-space()='"
                                + label
                                + "']/ancestor::div[contains(@class,'order-type-card')][1]"));
    }

    @Step("إضافة الصنف {name} بالباركود {barcode}")
    public void addItem(String name, String barcode, String category) {
        try {
            ready.until(
                    d ->
                            Boolean.TRUE.equals(
                                    js(
                                            """
                                        const queue=[erpVue.root()];
                                        while(queue.length){const vm=queue.shift();if(!vm)continue;queue.push(...(erpVue.children(vm)||[]));
                                          if(Array.isArray(vm.$data?.allItems))return !vm.isLoadingItems&&vm.allItems.some(item=>item.arabicName===arguments[0]||item.englishName===arguments[0]);
                                        }return false;
                                        """,
                                            name)));
        } catch (TimeoutException failure) {
            try {
                Object catalog =
                        js(
                                """
                    const queue=[erpVue.root()];
                    while(queue.length){const vm=queue.shift();queue.push(...(erpVue.children(vm)||[]));
                      if(Array.isArray(vm.$data?.allItems))return {
                        expectedName:arguments[0],count:vm.allItems.length,loading:vm.isLoadingItems,
                        storeId:vm.selectedItem?.storeId,defaultStoreId:vm.currentBranch?.defaultStoreId,
                        ownItems:vm.allItems.filter(item=>(item.arabicName||'').startsWith('QA-SP-')).map(item=>({id:item.id,name:item.arabicName,categoryId:item.categoryId})),
                        methods:Object.fromEntries(Object.entries(vm.$options.methods||{}).filter(([key])=>/item|categor|load/i.test(key)).map(([key,value])=>[key,String(value)]))};
                    }return {error:'Restaurant catalog component is missing'};
                    """,
                                name);
                io.qameta.allure.Allure.addAttachment(
                        "Restaurant catalog readiness",
                        "application/json",
                        org.json.simple.JSONValue.toJSONString(catalog),
                        ".json");
            } catch (RuntimeException diagnosticsFailure) {
                failure.addSuppressed(diagnosticsFailure);
            }
            throw failure;
        }
        By categoryTile = catalogTile(category);
        By itemTile = catalogTile(name);
        click(categoryTile);
        // Late category hydration can select the first category again after the catalog loads.
        // Restore only a lost selection. Never repeat the item click or a save.
        By next =
                ready.until(
                        d -> {
                            if (!d.findElements(itemTile).isEmpty()) return itemTile;
                            var tiles = d.findElements(categoryTile);
                            if (tiles.size() != 1
                                    || tiles.getFirst()
                                            .getDomAttribute("class")
                                            .contains("bg-light-primary")
                                    || d.findElements(
                                                    By.cssSelector(
                                                            ".catalog-tile.bg-light-primary"))
                                            .isEmpty()) return null;
                            return categoryTile;
                        });
        if (next.equals(categoryTile)) click(categoryTile);
        click(itemTile);
        ready.until(
                d ->
                        ((java.util.List<?>) document().get("lines"))
                                .stream()
                                        .anyMatch(
                                                v ->
                                                        ((java.util.Map<?, ?>) v)
                                                                .containsValue(name)));
        awaitTotals();
    }

    private static By catalogTile(String value) {
        return By.xpath(
                "//div[contains(@class,'catalog-tile')][.//*[normalize-space(text())="
                        + ScreenPage.literal(value)
                        + "]]");
    }

    @Step("إدخال ملاحظة الصنف {name} في سطر الطلب")
    public void itemNotes(String name, String value) {
        text(new ByChained(line(name), By.cssSelector("input[name='notes']")), value);
        ready.until(
                d ->
                        ((java.util.List<?>) document().get("lines"))
                                .stream()
                                        .anyMatch(
                                                v ->
                                                        v instanceof java.util.Map<?, ?> row
                                                                && name.equals(
                                                                        row.get("itemArabicName"))
                                                                && value.equals(row.get("notes"))));
    }

    @Step("اختيار نوع خصم حركة المطعم: {name}")
    public void chooseMovementDiscountType(String name) {
        var actions =
                new Plugin_ERP.Util.FormInteractions(
                        ready,
                        element -> js("arguments[0].scrollIntoView({block:'center'})", element));
        actions.choose(
                By.xpath(
                        "//div[@id='sidebar-invoice-add-payment']//span[normalize-space()='نوع الخصم']/parent::div/following-sibling::div[1]//input[@type='search']"),
                name,
                Plugin_ERP.Util.FormInteractions.OptionMatch.EXACT);
    }

    @Step("فتح شاشة سداد الفاتورة")
    public void openPayment() {
        button("دفع");
    }

    @Step("حفظ الفاتورة")
    public void save() {
        click(
                By.xpath(
                        "//div[@id='sidebar-invoice-add-payment']//button[normalize-space()='حفظ']"));
    }

    @Step("فتح قائمة الفواتير")
    public void invoices() {
        closePayment();
        button("الفواتير");
    }

    @Step("سداد الفاتورة وإغلاقها")
    public void payAndClose() {
        int count = saves().size();
        save();
        ready.until(
                d ->
                        saves().size() > count
                                || driver
                                        .findElements(
                                                By.cssSelector(".swal2-container .swal2-confirm"))
                                        .stream()
                                        .anyMatch(WebElement::isDisplayed));
        if (saves().size() == count) confirm(true);
        ready.until(d -> saves().size() > count);
        settled();
    }

    public void awaitInvoice(Object id) {
        ready.until(d -> id.equals(document().get("id")));
        awaitTotals();
    }

    @Step("تعليق الفاتورة الحالية")
    public void hold() {
        button("تعليق");
    }

    /** Only a new, empty table draft with an untouched capture can be reopened safely. */
    public boolean missingKitchenDefaults(Object tableId, Object branchId) {
        var draft =
                ready.withMessage("The owned kitchen table was not selected")
                        .until(
                                d -> {
                                    var current = document();
                                    return tableId.equals(current.get("tableId")) ? current : null;
                                });
        if (draft.get("storeId") != null || draft.get("dealerId") != null) return false;
        if (draft.get("id") != null
                || Boolean.TRUE.equals(draft.get("isOnHold"))
                || !"Internal".equals(draft.get("restaurantInvoiceType"))
                || !channel().equals(draft.get("transactionChannel"))
                || !(draft.get("lines") instanceof List<?> lines)
                || !lines.isEmpty()
                || !(draft.get("payments") instanceof List<?> payments)
                || !payments.isEmpty()) return false;
        return Boolean.TRUE.equals(
                js(
                        """
                const c=window.__specialSalesQA;
                return erpVue.root().$store.getters['app/currentBranch']?.id===arguments[0]
                  && c?.endpoint===arguments[1] && !!c.marker && c.marker===arguments[2]
                  && c.pending===0 && !c.attempts.length && !c.saves.length && !c.errors.length;
                """,
                        branchId,
                        endpoint(),
                        draft.get("notes")));
    }

    @Step("التحقق من تحميل مخزن الطلب الداخلي وطاولته قبل إضافة الصنف")
    public void awaitKitchenTable(Object storeId, Object tableId) {
        ready.withMessage("The new kitchen table draft did not load its owned store")
                .until(
                        d -> {
                            var draft = document();
                            return storeId.equals(draft.get("storeId"))
                                    && tableId.equals(draft.get("tableId"))
                                    && draft.get("id") == null
                                    && draft.get("lines") instanceof List<?> lines
                                    && lines.isEmpty();
                        });
    }

    @Step("التحقق من مخزن الفاتورة والطاولة والصنف قبل تعليق الطلب")
    public void awaitKitchenLine(Object storeId, Object tableId, Object itemId) {
        // A new line can inherit the header store during hold. Reject a conflicting selection
        // here and check the actual submitted line once the save is recorded.
        ready.withMessage("Kitchen draft did not match the owned store, table and item")
                .until(
                        d -> {
                            var draft = document();
                            return storeId.equals(draft.get("storeId"))
                                    && tableId.equals(draft.get("tableId"))
                                    && draft.get("id") == null
                                    && draft.get("lines") instanceof List<?> lines
                                    && lines.size() == 1
                                    && lines.getFirst() instanceof Map<?, ?> line
                                    && itemId.equals(line.get("itemId"))
                                    && (line.get("storeId") == null
                                            || storeId.equals(line.get("storeId")));
                        });
    }

    public void awaitKitchenHoldResult() {
        String result =
                ready.withMessage("No response to the owned kitchen hold")
                        .until(
                                d ->
                                        (String)
                                                js(
                                                        """
                        const c=window.__specialSalesQA;
                        if(!c || c.pending) return null;
                        if(c.errors.length) {
                          try {
                            const status=JSON.parse(c.errors[0])?.status;
                            if(Number.isInteger(status)) return 'HTTP '+status;
                          } catch (_) {}
                          return 'request failed';
                        }
                        return c.saves.length ? 'saved' : null;
                        """));
        if (!"saved".equals(result))
            throw new AssertionError("Restaurant rejected the owned kitchen hold (" + result + ")");
    }

    @Step("اختيار الطاولة: {code}")
    public void selectTable(String code) {
        click(
                By.xpath(
                        "//div[contains(@class,'modal') and contains(@class,'show')]//h6[normalize-space()='"
                                + code
                                + "']"));
    }
}
