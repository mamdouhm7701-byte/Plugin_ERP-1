/* شرح الملف: يدخل بيانات موظف تجريبي وروابط إدارته ووظيفته، ويقرأ الموظف المحفوظ ويعيد فتحه وحذفه من قائمته المحددة. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrEmployeePage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final FormInteractions fields;

    public HrEmployeePage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        fields =
                new FormInteractions(
                        wait,
                        e ->
                                ((JavascriptExecutor) driver)
                                        .executeScript(
                                                "arguments[0].scrollIntoView({block:'center',behavior:'instant'})",
                                                e));
    }

    public void openNew() {
        new HrWorkspace(driver).open("employees/new");
    }

    public void openList() {
        new HrWorkspace(driver).open("employees");
    }

    public void fillRequired(String name, Map<String, String> references, String omitted) {
        var form = new HrFormFields(driver);
        form.type("arabicName", "arabicName".equals(omitted) ? "" : name);
        form.type("englishName", "arabicName".equals(omitted) ? name : name + "-en");
        form.type("basicSalary", "basicSalary".equals(omitted) ? "" : "3000");
        if (!"gender".equals(omitted)) form.choose("gender", "ذكر");
        for (var reference : references.entrySet())
            if (!reference.getKey().equals(omitted))
                form.choose(reference.getKey(), reference.getValue());
        if ("gender".equals(omitted) || references.containsKey(omitted)) form.clearChoice(omitted);
    }

    public void submitIncomplete() {
        clickSave();
    }

    private void clickSave() {
        wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            Object view =
                                    VueComponentAccess.execute(
                                            d,
                                            "return"
                                                    + " erpVue.root().$router.currentRoute.matched.at(-1)?.instances?.default?.$el");
                            if (!(view instanceof WebElement root)) return false;
                            for (var button :
                                    root.findElements(
                                            By.cssSelector(
                                                    "button[type='submit'][data-action-type='save']"))) {
                                if (!button.isDisplayed() || !button.isEnabled()) continue;
                                ((JavascriptExecutor) d)
                                        .executeScript(
                                                "arguments[0].scrollIntoView({block:'center',behavior:'instant'})",
                                                button);
                                button.click();
                                return true;
                            }
                            return false;
                        });
    }

    public boolean validationAt(String key) {
        return new HrFormFields(driver).validationAt(key);
    }

    public void requestDelete(String name, Object id) {
        var actual = find(name);
        if (actual == null || !id.toString().equals(Objects.toString(actual.get("id"))))
            throw new IllegalStateException("لا يمكن طلب حذف موظف لم يطابق بيانات الحالة");
        openList();
        var row =
                wait.ignoring(StaleElementReferenceException.class)
                        .until(
                                d ->
                                        d.findElements(By.cssSelector("tbody tr")).stream()
                                                .filter(WebElement::isDisplayed)
                                                .filter(
                                                        r ->
                                                                r
                                                                        .findElements(
                                                                                By.cssSelector(
                                                                                        "td"))
                                                                        .stream()
                                                                        .anyMatch(
                                                                                c ->
                                                                                        c.getText()
                                                                                                .trim()
                                                                                                .equals(
                                                                                                        name)))
                                                .findFirst()
                                                .orElse(null));
        row.findElement(By.cssSelector("button[data-action-type='delete']")).click();
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button.swal2-cancel")));
    }

    private By field(String label, String css) {
        return By.xpath(
                "//*[self::label or self::legend][normalize-space(.)="
                        + Plugin_ERP.System_Modules.Login.Coverage.ScreenPage.literal(label)
                        + "]/following::"
                        + css
                        + "[1]");
    }

    public void text(String label, String value) {
        var e = wait.until(ExpectedConditions.visibilityOfElementLocated(field(label, "input")));
        e.sendKeys(Keys.chord(Keys.CONTROL, "a"), value, Keys.TAB);
    }

    public String textValue(String label) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(field(label, "input")))
                .getDomProperty("value");
    }

    public void choose(String label, String value) {
        fields.choose(
                field(label, "input[contains(@class,'vs__search')]"),
                value,
                FormInteractions.OptionMatch.EXACT_THEN_CONTAINS);
    }

    public void save() {
        VueComponentAccess.execute(
                driver,
                """
                window.__hrEmployeeWrites=[];
                window.__hrEmployeeErrors=[];
                if(!window.__hrEmployeeErrorCapture){
                  window.addEventListener('error',e=>window.__hrEmployeeErrors.push({name:e.error?.name||'Error',message:String(e.message||'').replace(/https?:[^\\s]+/g,'[URL]')}));
                  window.__hrEmployeeErrorCapture=true;
                }
                const store=erpVue.root().$store;
                if(!store.__hrEmployeeCapture){
                  const dispatch=store.dispatch.bind(store);store.dispatch=function(action,payload,...rest){
                    if(['app/create','app/update'].includes(action)&&payload?.url==='employees'){
                      if(!payload.data?.arabicName?.startsWith('QA-HR-'))throw Error('Refusing non-owned employee write');
                      const attempt={action,status:'PENDING'};window.__hrEmployeeWrites.push(attempt);
                      return dispatch(action,payload,...rest).then(data=>{attempt.status='SAVED';return data;},error=>{attempt.status='FAILED';attempt.httpStatus=error?.status||0;attempt.error=error?.data||null;throw error;});
                    }
                    return dispatch(action,payload,...rest);
                  };store.__hrEmployeeCapture=true;
                }
                """);
        clickSave();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(30))
                    .withMessage("لم يكتمل حفظ موظف التجربة؛ راجع رسائل التحقق واستجابة الخدمة")
                    .until(
                            d ->
                                    Boolean.TRUE.equals(
                                            VueComponentAccess.execute(
                                                    d,
                                                    "return"
                                                            + " erpVue.root()?.$router?.currentRoute?.path.replace(/\\/+$/g,'')==='/employees'")));
        } catch (TimeoutException failure) {
            Object evidence =
                    VueComponentAccess.execute(
                            driver,
                            """
                            const queue=[erpVue.root()];let owned=null;
                            while(queue.length){const v=queue.shift();if(v.selectedItem?.arabicName?.startsWith('QA-HR-'))owned=v.selectedItem;queue.push(...(erpVue.children(v)||[]));}
                            const pending=[erpVue.root()],providers=[];while(pending.length){const v=pending.shift();
                              if(v.$options?.name==='ValidationProvider'&&v.errors?.length)providers.push({name:v.name,errors:v.errors});pending.push(...erpVue.children(v));}
                            return {writes:window.__hrEmployeeWrites||[],form:owned,providers,clientErrors:window.__hrEmployeeErrors||[],validation:[...document.querySelectorAll('.invalid-feedback,.swal2-html-container,.toastification-title')].filter(e=>e.getClientRects().length).map(e=>e.textContent.trim())};
                            """);
            io.qameta.allure.Allure.addAttachment(
                    "HR employee save evidence",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(evidence),
                    ".json");
            io.qameta.allure.Allure.addAttachment(
                    "HR employee form at save failure",
                    "image/png",
                    new java.io.ByteArrayInputStream(
                            ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES)),
                    ".png");
            throw failure;
        }
        new HrMasterPage(driver).dismiss();
    }

    @SuppressWarnings("unchecked")
    private Object read(String endpoint) {
        Object result =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const done=arguments[arguments.length-1];erpVue.root().$store.dispatch('app/get',{url:arguments[0]}).then(data=>done({ok:true,data})).catch(e=>done({ok:false,status:e?.status||0}));
                        """,
                        endpoint);
        if (!(result instanceof Map<?, ?> response) || !Boolean.TRUE.equals(response.get("ok")))
            throw new IllegalStateException("تعذر تأكيد بيانات موظف التجربة");
        return response.get("data");
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> find(String name) {
        Object data =
                read(
                        "employees?employeeName="
                                + java.net.URLEncoder.encode(
                                        name, java.nio.charset.StandardCharsets.UTF_8));
        if (!(data instanceof List<?> rows))
            throw new IllegalStateException("استعراض الموظفين لم يرجع قائمة");
        var matching =
                rows.stream()
                        .map(r -> (Map<String, Object>) r)
                        .filter(r -> name.equals(r.get("arabicName")))
                        .toList();
        if (matching.size() > 1) throw new AssertionError("ظهر أكثر من موظف بنفس اسم التجربة");
        return matching.isEmpty() ? null : matching.getFirst();
    }

    public Map<String, Object> awaitSaved(String name) {
        return wait.until(d -> find(name));
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> readId(Object id) {
        return (Map<String, Object>) read("employees/" + id);
    }

    public void edit(Object id) {
        new HrWorkspace(driver).open("employees/edit/" + id);
        new HrWorkspace(driver).awaitRecord(id);
    }

    public Map<String, String> displayed(Object code) {
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            for (var row : d.findElements(By.cssSelector("tbody tr"))) {
                                if (!row.isDisplayed()) continue;
                                try {
                                    var values = DisplayedTableRow.values(row);
                                    if (code.toString().equals(values.get("الكود"))) return values;
                                } catch (IllegalArgumentException loadingRow) {
                                    Plugin_ERP.Bots.LogUtils.debug(
                                            "Waiting for complete employee list columns");
                                }
                            }
                            return null;
                        });
    }

    public void delete(String name, Object id) {
        var actual = find(name);
        if (actual == null) return;
        if (!Objects.toString(actual.get("id")).equals(Objects.toString(id)))
            throw new IllegalStateException("رفض حذف موظف تغير معرفه");
        new HrWorkspace(driver).open("employees");
        var row =
                wait.ignoring(StaleElementReferenceException.class)
                        .until(
                                d ->
                                        d.findElements(By.cssSelector("tbody tr")).stream()
                                                .filter(WebElement::isDisplayed)
                                                .filter(
                                                        r ->
                                                                r
                                                                        .findElements(
                                                                                By.cssSelector(
                                                                                        "td"))
                                                                        .stream()
                                                                        .anyMatch(
                                                                                c ->
                                                                                        c.getText()
                                                                                                .trim()
                                                                                                .equals(
                                                                                                        name)))
                                                .findFirst()
                                                .orElse(null));
        row.findElement(By.cssSelector("button[data-action-type='delete']")).click();
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button.swal2-confirm")))
                .click();
        wait.until(d -> find(name) == null);
        new HrMasterPage(driver).dismiss();
    }
}
