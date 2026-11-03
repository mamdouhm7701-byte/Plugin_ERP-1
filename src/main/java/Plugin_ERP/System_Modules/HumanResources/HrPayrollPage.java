/* شرح الملف: يحتسب راتب موظف التجربة لشهر واحد فقط، ويطابق صفه المحفوظ وينظف الراتب غير المرحل المحدد دون احتساب رواتب باقي الموظفين. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrPayrollPage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final FormInteractions fields;

    public HrPayrollPage(WebDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        fields =
                new FormInteractions(
                        wait,
                        e ->
                                ((JavascriptExecutor) driver)
                                        .executeScript(
                                                "arguments[0].scrollIntoView({block:'center'})",
                                                e));
    }

    private void choose(String label, String value) {
        fields.choose(
                By.xpath(
                        "//*[self::label or self::legend][normalize-space(.)='"
                                + label
                                + "']/following::input[contains(@class,'vs__search')][1]"),
                value,
                FormInteractions.OptionMatch.EXACT_THEN_CONTAINS);
    }

    public void calculate(
            Object employeeId, String employeeName, int year, String monthLabel, int month) {
        if (!records(employeeId).isEmpty())
            throw new IllegalStateException("لموظف التجربة راتب سابق؛ لن نكرر الاحتساب");
        new HrWorkspace(driver).open("calculateSalary");
        choose("سنة", Integer.toString(year));
        choose("شهر", monthLabel);
        choose("الموظف", employeeName);
        VueComponentAccess.execute(
                driver,
                """
                const store=erpVue.root().$store;
                store.__hrPayrollGuard={employee:String(arguments[0]),year:Number(arguments[1]),month:Number(arguments[2]),active:true};
                window.__hrPayrollWrite={status:'NO_REQUEST'};
                if(!store.__hrPayrollOriginal){
                  store.__hrPayrollOriginal=store.dispatch.bind(store);
                  store.dispatch=function(action,payload,...rest){
                    if(action==='app/create'&&store.__hrPayrollGuard?.active&&payload?.url==='CalculateSaleries'){
                      const d=payload.data,g=store.__hrPayrollGuard;
                      if(String(d?.employeeId)!==g.employee||Number(d.year)!==g.year||Number(d.month)!==g.month||d.departmentId||d.divisionId)throw Error('Refusing payroll outside one owned employee and period');
                      window.__hrPayrollWrite={status:'PENDING',sent:JSON.parse(JSON.stringify(d))};
                      return store.__hrPayrollOriginal(action,payload,...rest).then(data=>{window.__hrPayrollWrite.status='SAVED';return data},error=>{window.__hrPayrollWrite.status='FAILED';window.__hrPayrollWrite.httpStatus=error?.status||0;throw error;});
                    }
                    return store.__hrPayrollOriginal(action,payload,...rest);
                  };
                }
                """,
                employeeId,
                year,
                month);
        fields.click(
                By.cssSelector(
                        "form > div:last-child button[type='submit'],form"
                                + " button[type='submit']:not(.modal button)"));
        wait.withMessage("احتساب راتب الموظف المحدد لم يرجع نجاحًا من الخدمة")
                .until(
                        d ->
                                Boolean.TRUE.equals(
                                        VueComponentAccess.execute(
                                                d,
                                                "return"
                                                        + " window.__hrPayrollWrite?.status==='SAVED'")));
        new HrMasterPage(driver).dismiss();
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> records(Object employeeId) {
        Object raw =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const done=arguments[arguments.length-1];erpVue.root().$store.dispatch('app/get',{url:'CalculateSaleries'}).then(data=>done({ok:true,data})).catch(e=>done({ok:false,status:e?.status||0}));
                        """);
        if (!(raw instanceof Map<?, ?> response)
                || !Boolean.TRUE.equals(response.get("ok"))
                || !(response.get("data") instanceof List<?> rows))
            throw new IllegalStateException("تعذر تأكيد قائمة الرواتب؛ لن نعتبر التنظيف ناجحًا");
        return rows.stream()
                .map(r -> (Map<String, Object>) r)
                .filter(r -> Objects.toString(r.get("employeeId")).equals(employeeId.toString()))
                .toList();
    }

    public Map<String, Object> awaitSaved(Object employeeId, int year, int month) {
        return wait.until(
                d -> {
                    var matching =
                            records(employeeId).stream()
                                    .filter(
                                            r ->
                                                    Integer.parseInt(r.get("year").toString())
                                                                    == year
                                                            && Integer.parseInt(
                                                                            r.get("month")
                                                                                    .toString())
                                                                    == month)
                                    .toList();
                    if (matching.size() > 1)
                        throw new AssertionError("تكرر راتب الموظف لنفس الشهر");
                    return matching.isEmpty() ? null : matching.getFirst();
                });
    }

    private WebElement row(Object code) {
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d ->
                                d.findElements(By.cssSelector("tbody tr")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .filter(
                                                r -> {
                                                    try {
                                                        return code.toString()
                                                                .equals(
                                                                        DisplayedTableRow.values(r)
                                                                                .get("الكود"));
                                                    } catch (IllegalArgumentException loading) {
                                                        Plugin_ERP.Bots.LogUtils.debug(
                                                                "Waiting for complete payroll list"
                                                                        + " columns");
                                                        return false;
                                                    }
                                                })
                                        .findFirst()
                                        .orElse(null));
    }

    public Map<String, String> displayed(Object code) {
        new HrWorkspace(driver).open("salary");
        return DisplayedTableRow.values(row(code));
    }

    public HrReportPage print(Object employeeId, Map<String, Object> saved) {
        var matching =
                records(employeeId).stream()
                        .filter(r -> Objects.equals(r.get("id"), saved.get("id")))
                        .toList();
        if (matching.size() != 1)
            throw new IllegalStateException("لم يتأكد راتب الموظف المحدد للطباعة");
        var salary = matching.getFirst();
        new HrWorkspace(driver).open("salary");
        var report = new HrReportPage(driver);
        try {
            report.showTransaction(
                    Map.of(
                            "employeeId",
                            employeeId,
                            "fromMonth",
                            salary.get("month"),
                            "fromYear",
                            salary.get("year")),
                    () ->
                            row(salary.get("code"))
                                    .findElement(By.cssSelector("button:has(svg.feather-printer)"))
                                    .click());
            return report;
        } catch (RuntimeException | AssertionError failure) {
            report.close();
            throw failure;
        }
    }

    public void deleteOwned(Object employeeId, Map<String, Object> saved) {
        if (!Objects.toString(saved.get("employeeId")).equals(employeeId.toString())
                || Boolean.TRUE.equals(saved.get("isPosted")))
            throw new IllegalStateException("رفض حذف راتب موظف مختلف أو راتب مرحل");
        new HrWorkspace(driver).open("salary");
        row(saved.get("code"))
                .findElement(By.cssSelector("button[data-action-type='delete']"))
                .click();
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button.swal2-confirm")))
                .click();
        wait.until(
                d ->
                        records(employeeId).stream()
                                .noneMatch(r -> r.get("id").equals(saved.get("id"))));
        new HrMasterPage(driver).dismiss();
    }
}
