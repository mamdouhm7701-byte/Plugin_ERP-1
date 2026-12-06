/* شرح الملف: مساعدة للبحث في مستندات الشراء وترتيبها وتصفحها وتصديرها. فائدتها مراجعة المشتريات
 * المسجلة والوصول للمستند المطلوب.
 */
package Plugin_ERP.System_Modules.Login.purches;

import Plugin_ERP.Util.DisplayedTableRow;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

final class PurchaseDocumentList {
    private final PurchaseListPage page;
    private final WebDriver driver;
    private final WebDriverWait ready;

    PurchaseDocumentList(PurchaseListPage page, WebDriver driver, WebDriverWait ready) {
        this.page = page;
        this.driver = driver;
        this.ready = ready;
    }

    void puListScope(String customer) {
        page.puOpen("purch-invoice-list");
        puAwaitListReady();
        page.puButton("عرض التصفية");
        page.puChoose("المورد", customer);
        puApplyListFilters();
    }

    void puAwaitListReady() {
        ready.until(d -> puListReady());
    }

    private boolean puListReady() {
        return Boolean.TRUE.equals(
                page.js(
                        "const q=[erpVue.root()];let table,owner;while(q.length){const"
                                + " v=q.shift();q.push(...(erpVue.children(v)||[]));if(v.$options.methods?.invoiceProvider)owner=v;if(v.$options.name==='BTable'&&v.$el?.getClientRects().length&&v.$el.closest('.ps-list-page'))table=v;}return"
                                + " Boolean(table&&owner&&!table.computedBusy&&!owner.isTableBusy&&performance.getEntriesByType('resource').some(r=>{try{return"
                                + " /\\/PurchaseLists$/i.test(new URL(r.name).pathname)}catch(e){return"
                                + " false}}))"));
    }

    void puApplyListFilters() {
        puAwaitListReady();
        ready.until(
                d -> {
                    for (WebElement input :
                            d.findElements(By.cssSelector("input[name='codeFilter']")))
                        if (input.isDisplayed() && input.isEnabled()) {
                            input.sendKeys(Keys.ENTER);
                            return true;
                        }
                    return false;
                });
        puAwaitListReady();
    }

    String puListFixtureDate() {
        page.puOpen("purch-invoice-list");
        puAwaitListReady();
        page.puButton("عرض التصفية");
        ready.until(
                d ->
                        Plugin_ERP.Util.AppDatePicker.hasRange(d)
                                || !d.findElements(By.cssSelector("input[name='fromDate']"))
                                                .isEmpty()
                                        && !d.findElements(By.cssSelector("input[name='toDate']"))
                                                .isEmpty());
        var from =
                java.time.LocalDate.parse(
                        Plugin_ERP.Util.AppDatePicker.readBoundary(driver, "fromDate"));
        var to =
                java.time.LocalDate.parse(
                        Plugin_ERP.Util.AppDatePicker.readBoundary(driver, "toDate"));
        if (to.isBefore(from))
            throw new AssertionError("Default purchase list date range is invalid");
        var today = java.time.LocalDate.now();
        return (today.isBefore(from) ? from : today.isAfter(to) ? to : today).toString();
    }

    List<Map<String, Object>> puListRows() {
        return (List<Map<String, Object>>)
                page.js(
                        "const q=[erpVue.root()];while(q.length){const"
                                + " v=q.shift();q.push(...(erpVue.children(v)||[]));if(v.$options.name==='BTable'&&v.$el?.getClientRects().length&&v.$el.closest('.ps-list-page')&&Array.isArray(v.$data.localItems))return"
                                + " JSON.parse(JSON.stringify(v.$data.localItems));}return []");
    }

    void puWaitListIds(Set<Object> expected) {
        ready.ignoring(StaleElementReferenceException.class)
                .withMessage("لم تتطابق المستندات الظاهرة مع نتائج فلتر المشتريات المطلوبة")
                .until(
                        d -> {
                            if (!puListReady()) return false;
                            var actual = new HashSet<Object>();
                            var rows = puListRows();
                            for (var row : rows) actual.add(row.get("id"));
                            if (actual.size() != rows.size() || !actual.equals(expected))
                                return false;
                            var codes =
                                    rows.stream()
                                            .map(row -> Objects.toString(row.get("code"), ""))
                                            .toList();
                            if (new HashSet<>(codes).size() == codes.size())
                                return DisplayedTableRow.hasExactCodes(driver, codes);
                            // Different document types can have the same code.
                            var displayed = DisplayedTableRow.visibleRows(driver, "الكود");
                            if (displayed == null) return false;
                            return displayed.stream()
                                    .map(row -> row.get("الكود"))
                                    .sorted()
                                    .toList()
                                    .equals(codes.stream().sorted().toList());
                        });
    }

    List<Map<String, String>> puAwaitRenderedRows(Set<Object> expected) {
        return ready.ignoring(StaleElementReferenceException.class)
                .withMessage("لم يكتمل جدول المشتريات للمستندات المطلوبة")
                .until(
                        d -> {
                            if (!puListReady()) return null;
                            var model = puListRows();
                            if (model.size() != expected.size()
                                    || !new HashSet<>(
                                                    model.stream()
                                                            .map(row -> row.get("id"))
                                                            .toList())
                                            .equals(expected)) return null;
                            var displayed =
                                    DisplayedTableRow.visibleRows(
                                            d, "الكود", ".ps-list-page table");
                            if (displayed == null) return null;
                            var codes =
                                    model.stream()
                                            .map(row -> Objects.toString(row.get("code"), ""))
                                            .sorted()
                                            .toList();
                            var shown =
                                    displayed.stream()
                                            .map(row -> Objects.toString(row.get("الكود"), ""))
                                            .sorted()
                                            .toList();
                            return codes.equals(shown) && codes.stream().noneMatch(String::isBlank)
                                    ? displayed
                                    : null;
                        });
    }

    void puListText(String name, String text) {
        puAwaitListReady();
        if (name.equals("fromDate") || name.equals("toDate")) {
            page.puDateFilter(name, text);
            return;
        }
        page.puType(
                By.cssSelector(
                        "input[name='"
                                + (name.equals("filteredCode") ? "codeFilter" : name)
                                + "']"),
                text,
                false);
        puApplyListFilters();
    }

    void puListRadio(String group, String value) {
        String anchor =
                switch (group) {
                    case "status" -> "2";
                    case "type" -> "purch";
                    default ->
                            throw new IllegalArgumentException("Unknown purchase filter: " + group);
                };
        String radio =
                "//div[@role='radiogroup' and .//input[@value='"
                        + anchor
                        + "']]//input[@value='"
                        + value
                        + "']";
        puAwaitListReady();
        page.puClick(By.xpath(radio + "/ancestor::label[1]"));
        ready.until(d -> d.findElement(By.xpath(radio)).isSelected());
    }

    List<String> puHeaders() {
        return driver.findElements(By.cssSelector("table thead th")).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .toList();
    }

    void puPageSize(int size) {
        ready.until(
                d -> {
                    for (WebElement select : d.findElements(By.tagName("select")))
                        if (select.isDisplayed()
                                && new Select(select)
                                        .getOptions().stream()
                                                .anyMatch(
                                                        o ->
                                                                o.getDomProperty("value")
                                                                        .equals(
                                                                                Integer.toString(
                                                                                        size)))) {
                            new Select(select).selectByValue(Integer.toString(size));
                            return true;
                        }
                    return false;
                });
        puAwaitListReady();
    }

    void puNextPage() {
        page.puClick(
                By.cssSelector(
                        "button.page-link[aria-label='Go to next page'],a.page-link[aria-label='Go"
                                + " to next page']"));
    }

    void puFirstPage() {
        page.puClick(
                By.cssSelector(
                        "button.page-link[aria-label='Go to first page'],a.page-link[aria-label='Go"
                                + " to first page']"));
    }

    void puPreviousPage() {
        page.puClick(By.cssSelector(".ps-list-page .page-link[aria-label='Go to previous page']"));
    }

    void puSort(String label) {
        page.puClick(sortableHeader(label));
        puAwaitListReady();
    }

    void puSort(String label, boolean ascending) {
        String direction = ascending ? "ascending" : "descending";
        By header = sortableHeader(label);
        puAwaitListReady();
        for (int attempt = 0; attempt < 3; attempt++) {
            if (direction.equals(driver.findElement(header).getDomAttribute("aria-sort"))) return;
            puSort(label);
        }
        ready.until(d -> direction.equals(d.findElement(header).getDomAttribute("aria-sort")));
    }

    private By sortableHeader(String label) {
        return By.xpath(
                "//*[contains(concat(' ',normalize-space(@class),' '),' ps-list-page"
                        + " ')]//table//th[.//*[normalize-space()='"
                        + label
                        + "'] or normalize-space()='"
                        + label
                        + "']");
    }

    void puExport(String format) {
        page.puClick(
                By.cssSelector(
                        "button:has(img[src*='"
                                + (format.equals("pdf") ? "pdf." : "xls.")
                                + "'])"));
    }
}
