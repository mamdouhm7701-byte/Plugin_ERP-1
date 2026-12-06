/* شرح الملف: البحث بكود سند المخزن ومراجعة الصفوف بعد اكتمال النتيجة. يميّز النتيجة الخالية من القائمة التي ما زالت تحمّل، حتى لا تظهر بيانات البحث السابق كأنها نتيجة جديدة. */
package Plugin_ERP.System_Modules.Login.StoreModel;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.FormInteractions;
import Plugin_ERP.Util.VueComponentAccess;
import io.qameta.allure.Step;
import java.util.*;
import org.openqa.selenium.*;

public final class WarehouseCodeSearchPage extends ScreenPage {
    private final String endpoint;

    public WarehouseCodeSearchPage(WebDriver driver, String endpoint) {
        super(driver);
        if (!Set.of(
                        "InventoryTransactions",
                        "ItemTransactions-StorageTransfer",
                        "ItemTransactions-StorageTransfer/storage-transfer-acceptance")
                .contains(endpoint))
            throw new IllegalArgumentException("Unsupported warehouse search endpoint");
        this.endpoint = endpoint;
    }

    @Step("البحث في سندات المخزن بالكود: {code}")
    public void search(String code) {
        Objects.requireNonNull(code, "Search code cannot be null");
        VueComponentAccess.execute(
                driver,
                """
                window.__warehouseCodeSearch={endpoint:arguments[0],started:0,pending:0,failed:false};
                const store=erpVue.root().$store;
                if(store.__warehouseCodeSearchInstalled)return;
                store.__warehouseCodeSearchInstalled=true;
                const base=store.dispatch.bind(store);
                store.dispatch=function(action,payload,...args){
                    const scope=window.__warehouseCodeSearch;
                    const match=action==='app/get'&&typeof payload?.url==='string'
                        &&new URL(payload.url,location.origin).pathname.endsWith('/'+scope.endpoint);
                    const cap=match?scope:null;
                    if(cap){cap.started++;cap.pending++;}
                    return base(action,payload,...args).then(result=>{if(cap)cap.pending--;return result;})
                        .catch(error=>{if(cap){cap.pending--;cap.failed=true;}throw error;});
                };
                """,
                endpoint);
        interactions.type(
                By.cssSelector("input#code,input[name='fCode']"),
                code,
                true,
                FormInteractions.InputMode.CLEAR_REPLACE);
        ready.withMessage("لم تكتمل نتيجة البحث في سندات المخزن بالكود " + code)
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                "return"
                                                        + " window.__warehouseCodeSearch.started>0&&window.__warehouseCodeSearch.pending===0")));
        if (Boolean.TRUE.equals(
                VueComponentAccess.execute(driver, "return window.__warehouseCodeSearch.failed")))
            throw new AssertionError("تعذر تحميل نتيجة البحث في سندات المخزن بالكود " + code);
        VueComponentAccess.executeAsync(
                driver,
                "const done=arguments[arguments.length-1];erpVue.root().$nextTick(()=>done(true))");
    }

    @Step("مطابقة أكواد السندات الظاهرة مع الأكواد المطلوبة: {codes}")
    public List<Map<String, String>> waitForCodes(Set<String> codes) {
        return ready.withMessage("أكواد السندات الظاهرة لا تطابق نتيجة البحث المطلوبة " + codes)
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, "الكود");
                            return rows != null && DisplayedTableRow.codesMatch(rows, codes)
                                    ? rows
                                    : null;
                        });
    }

    @Step("التأكد من عودة السندات المطلوبة بعد مسح كود البحث")
    public void waitForOwnedCodes(Set<String> codes) {
        ready.withMessage("لم تعد أكواد سندات التجربة بعد مسح البحث " + codes)
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, "الكود");
                            if (rows == null) return false;
                            var ownedRows =
                                    rows.stream()
                                            .filter(row -> codes.contains(row.get("الكود")))
                                            .toList();
                            return DisplayedTableRow.codesMatch(ownedRows, codes);
                        });
    }
}
