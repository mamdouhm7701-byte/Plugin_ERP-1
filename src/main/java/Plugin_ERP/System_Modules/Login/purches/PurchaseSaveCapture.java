/* شرح الملف: مساعدة لمتابعة محاولات حفظ مستند الشراء ونتائجها وأخطاء الحفظ. فائدتها معرفة نجاح
 * التسجيل واكتشاف التكرار أو التعثر.
 */
package Plugin_ERP.System_Modules.Login.purches;

import java.util.List;
import java.util.Map;
import org.openqa.selenium.By;

final class PurchaseSaveCapture {
    private final PurchaseModulePage owner;

    PurchaseSaveCapture(PurchaseModulePage owner) {
        this.owner = owner;
    }

    private Object js(String script, Object... args) {
        return owner.js(script, args);
    }

    void puCapture(String marker, Object storeId, Object itemId, String endpoint) {
        owner.js(
                """
    const store=erpVue.root().$store;
    window.__purchaseQA={marker:arguments[0],storeId:arguments[1],itemId:arguments[2],endpoint:arguments[3],saves:[],attempts:[],pending:0,errors:[],lookups:[],uiErrors:[]};
    if(!window.__purchaseQAErrorsInstalled){window.__purchaseQAErrorsInstalled=true;
      addEventListener('error',e=>window.__purchaseQA?.uiErrors.push(e.message));
      addEventListener('unhandledrejection',e=>window.__purchaseQA?.uiErrors.push(String(e.reason?.stack||e.reason)));}
    if(store.__purchaseQACaptureInstalled)return;store.__purchaseQACaptureInstalled=true;const dispatch=store.dispatch.bind(store);
    store.dispatch=function(action,payload,...rest){const cap=window.__purchaseQA;
      const lookup=cap&&action==='app/get'&&/^items[?]/i.test(payload?.url||'')&&String(payload.url).includes('storeId='+cap.storeId);
      const owned=cap&&['app/create','app/update'].includes(action)&&payload?.url===cap.endpoint&&
        ((typeof payload?.data?.notes==='string'&&payload.data.notes.startsWith(cap.marker))||
        (payload.data?.storeId===cap.storeId&&payload.data.lines?.length>0&&payload.data.lines.every(l=>l.itemId===cap.itemId)));
      const sent=owned?JSON.parse(JSON.stringify(payload.data)):null;if(owned){cap.pending++;cap.attempts.push({endpoint:payload.url,values:sent});}
      return dispatch(action,payload,...rest).then(result=>{if(lookup){const data=result?.data||result;cap.lookups.push({url:payload.url,total:data?.totalRecords,items:data?.pageData?.map(i=>({id:i.id,arabicName:i.arabicName}))});}
        if(owned){cap.pending--;const entity=result?.data||result;
        cap.saves.push({endpoint:payload.url,id:sent.id||entity?.id||(typeof entity==='string'||typeof entity==='number'?entity:null),values:sent});}return result;})
        .catch(error=>{if(lookup)cap.lookups.push({url:payload.url,error:String(error),status:error?.response?.status});if(owned){cap.pending--;cap.errors.push(JSON.stringify(error?.response?.data||error?.data||{message:String(error),status:error?.status}));}throw error;});};
    """,
                marker,
                storeId,
                itemId,
                endpoint);
    }

    List<Map<String, Object>> puSaves() {
        return (List<Map<String, Object>>) owner.js("return window.__purchaseQA?.saves||[]");
    }

    List<Map<String, Object>> puAttempts() {
        return (List<Map<String, Object>>) owner.js("return window.__purchaseQA?.attempts||[]");
    }

    void puSettled() {
        owner.ready.until(
                d -> !Boolean.TRUE.equals(owner.js("return (window.__purchaseQA?.pending||0)>0")));
    }

    String puSaveErrors() {
        return String.valueOf(owner.js("return window.__purchaseQA?.errors||[]"));
    }

    void observeDiscountSave() {
        js(
                """
            const cap = window.__purchaseQA;
            const save = Array.from(document.querySelectorAll('button[data-action-type="save"]'))
                .find(b => b.textContent.trim()==='حفظ' && b.getClientRects().length);
            if (!save || !cap) return;
            const events = cap.discountEvents = {clicks:0, submits:0, invalid:[], messages:[]};
            const form = save.closest("form");
            const requests = new PerformanceObserver(list => {
                for (const row of list.getEntries()) {
                    if (['fetch','xmlhttprequest'].includes(row.initiatorType)) events.network.push(row.responseStatus ?? 0);
                }
            });
            events.network=[];
            requests.observe({entryTypes:['resource']});
            save.addEventListener("click", () => events.clicks++, {capture:true,once:true});
            form?.addEventListener("submit", () => events.submits++, {capture:true,once:true});
            form?.addEventListener("invalid", e => events.invalid.push(e.target.name), true);
            const observer = new MutationObserver(() => {
                for (const el of document.querySelectorAll('.toast-body,.v-toast__text,.swal2-title,.swal2-html-container,.invalid-feedback,.text-danger,[role="alert"]')) {
                    const text=el.innerText?.trim();
                    if (text && el.getClientRects().length && events.messages.length < 8 &&
                        !events.messages.includes(text)) events.messages.push(text.slice(0,250));
                }
            });
            observer.observe(document.body, {childList:true, subtree:true, characterData:true});
            cap.stopObserving = () => {observer.disconnect();requests.disconnect();};
            setTimeout(cap.stopObserving,40000);
            """);
    }

    String puDiagnostics() {
        return String.valueOf(
                owner.js(
                        "return JSON.stringify({discountEvents:window.__purchaseQA?.discountEvents,lookups:window.__purchaseQA?.lookups||[],errors:window.__purchaseQA?.uiErrors||[],saveErrors:window.__purchaseQA?.errors||[],pending:window.__purchaseQA?.pending,attempts:window.__purchaseQA?.attempts,saves:window.__purchaseQA?.saves})"));
    }

    void puWaitSaveOutcome() {
        puWaitSaveOutcome(() -> {});
    }

    void puWaitSaveOutcome(Runnable rememberAttempts) {
        owner.ready.until(
                d -> {
                    rememberAttempts.run();
                    return !owner.puSaves().isEmpty()
                            || Boolean.TRUE.equals(
                                    owner.js("return (window.__purchaseQA?.errors||[]).length>0"))
                            || !d.findElements(
                                            By.cssSelector(
                                                    "form [aria-invalid='true'],form input:invalid,form select:invalid,form textarea:invalid"))
                                    .isEmpty()
                            || d
                                    .findElements(
                                            By.cssSelector(
                                                    ".text-danger,.invalid-feedback,.swal2-html-container,.swal2-title,.b-toast-danger .toast-body,.v-toast__item--error .v-toast__text"))
                                    .stream()
                                    .anyMatch(e -> e.isDisplayed() && !e.getText().isBlank());
                });
    }

    String puCaptureMarker() {
        return (String) owner.js("return window.__purchaseQA?.marker||null");
    }
}
