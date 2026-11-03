/* شرح الملف: يحفظ سبب فشل البحث كما ظهر للمستخدم. يميز وصول عبارة البحث إلى الجدول مع بقاء سجلات مخالفة عن تعذر إدخال العبارة أو عدم انتهاء التحميل، فلا تختلط مشكلة التطبيق بخطأ الاختبار. */
package TestSupport;

import Plugin_ERP.Util.VueComponentAccess;

import org.openqa.selenium.WebDriver;

import java.util.Map;

public final class MasterSearchFailureEvidence {
    private MasterSearchFailureEvidence() {}

    @SuppressWarnings("unchecked")
    public static Map<String, Object> capture(WebDriver driver, String heading) {
        return (Map<String, Object>)
                VueComponentAccess.execute(
                        driver,
                        """
                         const view=erpVue.root()?.$router?.currentRoute?.matched?.at(-1)?.instances?.default;
                         const visible=e=>e&&e.getClientRects().length&&getComputedStyle(e).visibility!=='hidden';
                         const queue=view?[view]:[],tables=[];
                         while(queue.length){const vm=queue.shift();queue.push(...erpVue.children(vm));
                          if(vm.$options.name==='BTable'&&visible(vm.$el)&&[...vm.$el.querySelectorAll('thead th')].some(h=>h.innerText.split(String.fromCharCode(10))[0].trim()===arguments[0]))tables.push(vm);}
                         const inputs=[...document.querySelectorAll("input[placeholder='بحث ....'],input[placeholder='بحث ...']")].filter(visible);
                         const table=tables.length===1?tables[0]:null;
                         return {tableCount:tables.length,inputCount:inputs.length,input:inputs.length===1?inputs[0].value:null,
                          filter:typeof table?.filter==='string'?table.filter:null,busy:table?Boolean(table.computedBusy):true,
                          rows:table?[...table.$el.querySelectorAll('tbody tr')].filter(visible).map(row=>row.innerText):[]};
                        """,
                        heading);
    }

    public static boolean filterReachedIdleTable(Map<String, Object> state, String query) {
        return one(state.get("tableCount"))
                && one(state.get("inputCount"))
                && query != null
                && !query.isBlank()
                && query.equals(state.get("input"))
                && query.equals(state.get("filter"))
                && Boolean.FALSE.equals(state.get("busy"));
    }

    private static boolean one(Object value) {
        return value instanceof Number count && count.longValue() == 1L;
    }
}
