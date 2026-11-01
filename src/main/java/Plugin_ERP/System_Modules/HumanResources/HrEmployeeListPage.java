/* شرح الملف: يفتح تصفية الموظفين ويطبق الكود والاسم والإدارة والقسم والوظيفة والجوال والحالة والجنسية والتواريخ من أدوات الشاشة، ويخفي التصفية لمسحها. */
package Plugin_ERP.System_Modules.HumanResources;

import java.time.Duration;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrEmployeeListPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final HrFormFields fields;

    public HrEmployeeListPage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        fields = new HrFormFields(driver);
    }

    public void open() {
        new HrWorkspace(driver).open("employees");
        Plugin_ERP.Util.VueComponentAccess.execute(
                driver,
                """
            const store=erpVue.root().$store;
            window.__hrEmployeeFilterReads=[];
            if(!store.__hrEmployeeFilterOriginal){
              store.__hrEmployeeFilterOriginal=store.dispatch.bind(store);
              store.dispatch=function(action,payload,...rest){
                if(action==='app/get'&&typeof payload?.url==='string'&&payload.url.startsWith('employees?')){
                  const read={filters:Object.fromEntries(new URLSearchParams(payload.url.split('?')[1])),status:'PENDING'};
                  const reads=window.__hrEmployeeFilterReads;reads.push(read);
                  return store.__hrEmployeeFilterOriginal(action,payload,...rest).then(rows=>{
                    read.status='DONE';read.ids=Array.isArray(rows)?rows.map(r=>r.id):[];return rows;
                  },error=>{read.status='FAILED';throw error;});
                }
                return store.__hrEmployeeFilterOriginal(action,payload,...rest);
              };
            }
            """);
        showFilters();
    }

    private void button(String key) {
        String text = new HrTablePage(driver).label(key);
        wait.until(
                        ExpectedConditions.elementToBeClickable(
                                By.xpath(
                                        "//button[normalize-space(.)="
                                                + Plugin_ERP.System_Modules.Login.Coverage
                                                        .ScreenPage.literal(text)
                                                + "]")))
                .click();
    }

    public void showFilters() {
        String text = new HrTablePage(driver).label("showFilter");
        wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            if (d.findElements(By.cssSelector(".filter-section")).stream()
                                    .anyMatch(WebElement::isDisplayed)) return true;
                            if (d.findElements(By.cssSelector(".b-overlay,.loading-bg")).stream()
                                    .anyMatch(WebElement::isDisplayed)) return false;
                            for (var button :
                                    d.findElements(
                                            By.xpath(
                                                    "//button[normalize-space(.)="
                                                            + Plugin_ERP.System_Modules.Login
                                                                    .Coverage.ScreenPage.literal(
                                                                    text)
                                                            + "]")))
                                if (button.isDisplayed() && button.isEnabled()) {
                                    button.click();
                                    break;
                                }
                            return false;
                        });
    }

    public void hideFilters() {
        button("hideFilter");
        awaitFilterReads();
    }

    public void text(String key, String value) {
        fields.type(key, value);
        awaitFilterReads();
    }

    public String value(String key) {
        return fields.value(key);
    }

    public void choose(String key, String value) {
        fields.choose(key, value);
        awaitFilterReads();
    }

    private void awaitFilterReads() {
        wait.withMessage("لم تكتمل قراءة نتائج فلتر الموظفين")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        Plugin_ERP.Util.VueComponentAccess.execute(
                                                d,
                                                "return window.__hrEmployeeFilterReads.every(r=>r.status!=='PENDING');")));
    }

    public void attachFilterEvidence() {
        Object reads =
                Plugin_ERP.Util.VueComponentAccess.execute(
                        driver, "return window.__hrEmployeeFilterReads||[];");
        io.qameta.allure.Allure.addAttachment(
                "اختيارات فلاتر الموظفين والسجلات الراجعة",
                "application/json",
                org.json.simple.JSONValue.toJSONString(reads),
                ".json");
    }

    public boolean returnedMatchingEmployee(String key, Object employeeId) {
        return Boolean.TRUE.equals(
                Plugin_ERP.Util.VueComponentAccess.execute(
                        driver,
                        """
            const reads=window.__hrEmployeeFilterReads||[],last=reads.at(-1);
            const view=erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default;
            if(!last||last.status!=='DONE'||reads.some(r=>r.status==='PENDING')||!last.ids?.some(id=>String(id)===String(arguments[1])))return false;
            if(arguments[0]===null)return view.showFilter===false&&Object.keys(last.filters).every(k=>k==='isSuspended')
              &&Object.entries(view.filter).every(([k,v])=>k==='isSuspended'||v===null||v===undefined||v==='');
            const value=view.filter?.[arguments[0]];
            return last.ids.length===1&&value!==null&&value!==undefined&&value!==''
              &&String(last.filters[arguments[0]])===String(value);
            """,
                        key,
                        employeeId));
    }

    public void status(String key) {
        button(key);
        awaitFilterReads();
    }

    public void date(String key, String isoDate) {
        java.time.LocalDate.parse(isoDate);
        String id = key + "-datepicker";
        wait.until(ExpectedConditions.elementToBeClickable(By.id(id))).click();
        By day =
                By.cssSelector(
                        ".b-calendar [data-date='"
                                + isoDate
                                + "']:not([aria-disabled='true']):not([aria-hidden='true']) .btn");
        wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            for (var cell : d.findElements(day))
                                if (cell.isDisplayed() && cell.isEnabled()) {
                                    cell.click();
                                    return true;
                                }
                            return false;
                        });
        wait.until(
                d ->
                        isoDate.equals(
                                d.findElement(By.cssSelector("input[name='" + key + "']"))
                                        .getDomProperty("value")));
        awaitFilterReads();
    }
}
