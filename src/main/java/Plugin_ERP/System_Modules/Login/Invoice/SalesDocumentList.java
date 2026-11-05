/* شرح الملف: مساعدة للبحث في مستندات البيع وقراءة نتائجها وتصديرها. فائدتها مراجعة المستندات
 * المسجلة حسب شروط البحث.
 */
package Plugin_ERP.System_Modules.Login.Invoice;

import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

final class SalesDocumentList {
    private final SalesModulePage page;
    private final WebDriver driver;
    private final WebDriverWait ready;

    SalesDocumentList(SalesModulePage page, WebDriver driver, WebDriverWait ready) {
        this.page = page;
        this.driver = driver;
        this.ready = ready;
    }

    void slListScope(String customer) {
        page.slOpen("invoice-list");
        slAwaitListReady();
        if (driver.findElements(By.cssSelector("input[name='filteredCode']")).stream()
                .noneMatch(WebElement::isDisplayed)) {
            page.slButton("عرض التصفية");
        }
        page.slChoose("العميل", customer);
        slApplyListFilters();
    }

    void slAwaitListReady() {
        ready.until(d -> slListReady());
    }

    private boolean slListReady() {
        return Boolean.TRUE.equals(
                page.js(
                        "const q=[erpVue.root()];let table,owner;while(q.length){const"
                                + " v=q.shift();q.push(...(erpVue.children(v)||[]));if(v.$options.methods?.invoiceProvider)owner=v;if(v.$options.name==='BTable'&&v.$el?.getClientRects().length&&v.$el.closest('.ps-list-page'))table=v;}return"
                                + " Boolean(table&&owner&&!table.computedBusy&&!owner.isTableBusy&&performance.getEntriesByType('resource').some(r=>{try{return"
                                + " /\\/SalesTransactions$/i.test(new"
                                + " URL(r.name).pathname)}catch(e){return false}}))"));
    }

    void slApplyListFilters() {
        slAwaitListReady();
        ready.until(
                d -> {
                    for (WebElement input :
                            d.findElements(By.cssSelector("input[name='filteredCode']")))
                        if (input.isDisplayed() && input.isEnabled()) {
                            input.sendKeys(Keys.ENTER);
                            return true;
                        }
                    return false;
                });
        slAwaitListReady();
    }

    String slListFixtureDate() {
        page.slOpen("invoice-list");
        page.slButton("عرض التصفية");
        var from =
                java.time.LocalDate.parse(
                        Plugin_ERP.Util.AppDatePicker.readBoundary(driver, "fromDate"));
        var to =
                java.time.LocalDate.parse(
                        Plugin_ERP.Util.AppDatePicker.readBoundary(driver, "toDate"));
        if (to.isBefore(from)) throw new AssertionError("Default sales list date range is invalid");
        var today = java.time.LocalDate.now();
        return (today.isBefore(from) ? from : today.isAfter(to) ? to : today).toString();
    }

    List<Map<String, Object>> slListRows() {
        return (List<Map<String, Object>>)
                page.js(
                        "const q=[erpVue.root()];while(q.length){const"
                                + " v=q.shift();q.push(...(erpVue.children(v)||[]));if(v.$options.name==='BTable'&&v.$el?.getClientRects().length&&v.$el.closest('.ps-list-page')&&Array.isArray(v.$data.localItems))return"
                                + " JSON.parse(JSON.stringify(v.$data.localItems));}return []");
    }

    void slWaitListIds(Set<Object> expected) {
        ready.ignoring(StaleElementReferenceException.class)
                .withMessage("لم تتطابق المستندات الظاهرة مع نتائج فلتر المبيعات المطلوبة")
                .until(
                        d -> {
                            if (!slListReady()) return false;
                            var actual = new HashSet<Object>();
                            var rows = slListRows();
                            for (var row : rows) actual.add(row.get("id"));
                            return actual.size() == rows.size()
                                    && actual.equals(expected)
                                    && Plugin_ERP.Util.DisplayedTableRow.hasExactCodes(
                                            driver,
                                            rows.stream()
                                                    .map(
                                                            row ->
                                                                    Objects.toString(
                                                                            row.get("code"), ""))
                                                    .toList());
                        });
    }

    void slListText(String name, String text) {
        slAwaitListReady();
        page.slType(By.cssSelector("input[name='" + name + "']"), text, false);
        slApplyListFilters();
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> slCodeFilterEvidence(String expected) {
        return ready.withMessage("فلتر الكود لم يصل بالقيمة المطلوبة إلى طلب استعراض المبيعات")
                .until(
                        d -> {
                            var evidence =
                                    (Map<String, Object>)
                                            page.js(
                                                    """
                        const q=[erpVue.root()];let owner;
                        while(q.length){const vm=q.shift();q.push(...(erpVue.children(vm)||[]));
                          if(vm.$options.methods?.invoiceProvider)owner=vm;}
                        const input=[...document.querySelectorAll("input[name='filteredCode']")]
                          .find(e=>e.getClientRects().length);
                        const requests=performance.getEntriesByType('resource').filter(r=>{
                          try{return /\\/SalesTransactions$/i.test(new URL(r.name).pathname)}catch(e){return false}});
                        const last=requests.at(-1),query=last?new URL(last.name).searchParams:null;
                        return {entered:input?.value??null,bound:owner?.filter?.Code??null,
                          submitted:query?.get('Code')??null,dealerId:query?.get('dealerId')??null};
                        """);
                            return java.util.List.of("entered", "bound", "submitted").stream()
                                            .allMatch(
                                                    key ->
                                                            expected.equals(
                                                                    Objects.toString(
                                                                            evidence.get(key), "")))
                                    ? evidence
                                    : null;
                        });
    }

    void slListRadio(String group, String value) {
        String anchor = group.equals("status") ? "2" : "sales";
        page.slClick(
                By.xpath(
                        "//div[@role='radiogroup' and .//input[@value='"
                                + anchor
                                + "']]//input[@value='"
                                + value
                                + "']/ancestor::label[1]"));
    }

    List<String> slHeaders() {
        return driver.findElements(By.cssSelector("table thead th")).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .toList();
    }

    void slExport(String format) {
        page.slClick(
                By.cssSelector(
                        "button:has(img[src*='"
                                + (format.equals("pdf") ? "pdf." : "xls.")
                                + "'])"));
    }
}
