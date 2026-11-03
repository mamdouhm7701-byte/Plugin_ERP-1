/* شرح الملف: يقرأ حركات موظف التجربة المحدد، ويطابق صف الحركة في الاستعراض، ويحذف الحركة بعد التحقق من الموظف ورقمها والبيئة. لا يحذف حركات موظفين آخرين. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrMovementRecords {
    public enum Kind {
        ADVANCE("EmployeeBenefitsDeductions", "employeeAdvancePayment", "true"),
        ADJUSTMENT("EmployeeBenefitsDeductions", "benefitsAndDeductions", "false"),
        VACATION("RequestVacation", "vacationRequest", null);
        public final String endpoint, route, advance;

        Kind(String endpoint, String route, String advance) {
            this.endpoint = endpoint;
            this.route = route;
            this.advance = advance;
        }
    }

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final Kind kind;

    public HrMovementRecords(WebDriver driver, Kind kind) {
        this.driver = driver;
        this.kind = kind;
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    private void checkOrigin() {
        if (!HrWorkspace.sameOrigin(
                driver.getCurrentUrl(), PropertyReader.getProperty("hr.application.url")))
            throw new IllegalStateException("تغيرت بيئة HR؛ لن نقرأ أو نحذف حركات على بيئة مختلفة");
    }

    private Object read(String url) {
        checkOrigin();
        Object raw =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const done=arguments[arguments.length-1];erpVue.root().$store.dispatch('app/get',{url:arguments[0]})
                        .then(data=>done({ok:true,data})).catch(e=>done({ok:false,status:e?.status||e?.response?.status||0}));
                        """,
                        url);
        if (!(raw instanceof Map<?, ?> response) || !Boolean.TRUE.equals(response.get("ok")))
            throw new IllegalStateException("تعذر تأكيد حركة الموظف؛ لن نعتبرها غير موجودة");
        return response.get("data");
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> records(Object employeeId) {
        Object raw =
                read(
                        kind.endpoint
                                + "?employeeId="
                                + employeeId
                                + (kind.advance == null ? "" : "&isAdvancePayment=" + kind.advance)
                                + "&pageNumber=1&pageSize=500");
        if (raw instanceof Map<?, ?> page) {
            if (page.get("totalRecords") instanceof Number total && total.longValue() > 500)
                throw new IllegalStateException(
                        "قائمة الحركات أكبر من الصفحة؛ يلزم استكمال القراءة قبل تأكيد التنظيف");
            raw = page.get("pageData");
        }
        if (!(raw instanceof List<?> rows))
            throw new IllegalStateException("شكل قائمة حركات HR غير معروف");
        return rows.stream()
                .map(row -> (Map<String, Object>) row)
                .filter(
                        row ->
                                employeeId
                                        .toString()
                                        .equals(Objects.toString(row.get("employeeId"))))
                .toList();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> detail(Object employeeId, Object movementId) {
        Object raw = read(kind.endpoint + "/" + movementId);
        if (!(raw instanceof Map<?, ?> row)
                || !employeeId.toString().equals(Objects.toString(row.get("employeeId")))
                || !movementId.toString().equals(Objects.toString(row.get("id"))))
            throw new IllegalStateException(
                    "الحركة المقروءة لا تخص موظف التجربة ورقم الحركة المحددين");
        return (Map<String, Object>) row;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> existing(Object employeeId, Object movementId) {
        checkOrigin();
        Object raw =
                VueComponentAccess.executeAsync(
                        driver,
                        """
                        const done=arguments[arguments.length-1];erpVue.root().$store.dispatch('app/get',{url:arguments[0],id:arguments[1]})
                          .then(data=>done({ok:true,data})).catch(e=>done({ok:false,status:e?.status||e?.response?.status||0}));
                        """,
                        kind.endpoint,
                        movementId);
        if (!(raw instanceof Map<?, ?> response))
            throw new IllegalStateException("لم ترجع قراءة الحركة نتيجة معروفة");
        if (Objects.toString(response.get("status"), "").equals("404")) return null;
        if (!Boolean.TRUE.equals(response.get("ok")))
            throw new IllegalStateException("تعذر التأكد من وجود الحركة أو حذفها");
        if (response.get("data") == null) return null;
        if (!(response.get("data") instanceof Map<?, ?> row)
                || !employeeId.toString().equals(Objects.toString(row.get("employeeId")))
                || !movementId.toString().equals(Objects.toString(row.get("id"))))
            throw new IllegalStateException("رفض التعامل مع حركة لم تطابق موظف التجربة ورقمها");
        return (Map<String, Object>) row;
    }

    public void cleanup(Object employeeId, Object movementId) {
        checkOrigin();
        var employee = new HrEmployeePage(driver).readId(employeeId);
        if (!Objects.toString(employee.get("arabicName"), "").startsWith("QA-HR-"))
            throw new IllegalStateException("رفض تنظيف حركة لموظف غير مملوك للتجربة");
        if (existing(employeeId, movementId) == null) return;
        VueComponentAccess.executeAsync(
                driver,
                """
                const done=arguments[arguments.length-1];erpVue.root().$store.dispatch('app/delete',{url:arguments[0],id:arguments[1]})
                 .then(()=>done({ok:true})).catch(e=>done({ok:false,status:e?.status||e?.response?.status||0}));
                """,
                kind.endpoint + (kind == Kind.VACATION ? "" : "/" + employeeId),
                movementId);
        // لا نكرر طلب المسح حتى إذا انقطعت استجابته؛ نتحقق من نفس المعرف بالقراءة.
        wait.withMessage("لم نتأكد من حذف حركة موظف التجربة")
                .until(d -> existing(employeeId, movementId) == null);
    }

    public Map<String, Object> awaitSaved(Object employeeId) {
        return wait.until(
                d -> {
                    var rows = records(employeeId);
                    if (rows.size() > 1)
                        throw new AssertionError(
                                "توجد عدة حركات لموظف التجربة؛ لن نختار حركة عشوائية");
                    return rows.isEmpty() ? null : detail(employeeId, rows.getFirst().get("id"));
                });
    }

    private WebElement row(Object code) {
        String codeColumn =
                new HrTablePage(driver).label(kind == Kind.ADVANCE ? "transactionNumber" : "code");
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d -> {
                            for (var row : d.findElements(By.cssSelector("tbody tr"))) {
                                if (!row.isDisplayed()) continue;
                                try {
                                    if (code.toString()
                                            .equals(DisplayedTableRow.values(row).get(codeColumn)))
                                        return row;
                                } catch (IllegalArgumentException loading) {
                                    Plugin_ERP.Bots.LogUtils.debug(
                                            "Waiting for complete HR movement list columns");
                                    /* صف التحميل لا يحتوي أعمدة الحركة بعد. */
                                }
                            }
                            return null;
                        });
    }

    public Map<String, String> displayed(Object code) {
        new HrWorkspace(driver).open(kind.route);
        return DisplayedTableRow.values(row(code));
    }

    public boolean actionEnabled(Object code, String action) {
        if (!Set.of("edit", "delete").contains(action))
            throw new IllegalArgumentException("عملية حركة غير معروفة");
        new HrWorkspace(driver).open(kind.route);
        return row(code)
                .findElement(By.cssSelector("button[data-action-type='" + action + "']"))
                .isEnabled();
    }

    public String deletionRefusal(Object employeeId, Map<String, Object> saved) {
        detail(employeeId, saved.get("id"));
        new HrWorkspace(driver).open(kind.route);
        row(saved.get("code"))
                .findElement(By.cssSelector("button[data-action-type='delete']"))
                .click();
        return wait.until(
                        ExpectedConditions.visibilityOfElementLocated(
                                By.cssSelector(".swal2-html-container")))
                .getText();
    }

    public HrReportPage print(Object employeeId, Map<String, Object> saved) {
        checkOrigin();
        detail(employeeId, saved.get("id"));
        new HrWorkspace(driver).open(kind.route);
        var expected = new LinkedHashMap<String, Object>();
        expected.put(kind == Kind.VACATION ? "vacationRequestId" : "id", saved.get("id"));
        if (kind == Kind.ADJUSTMENT)
            expected.put("Type", "earning".equals(saved.get("itemType")) ? 1 : 2);
        var report = new HrReportPage(driver);
        try {
            report.showTransaction(
                    expected,
                    () ->
                            row(saved.get("code"))
                                    .findElement(
                                            By.cssSelector(
                                                    "button[data-action-type='print'],button:has(svg.feather-printer)"))
                                    .click());
            return report;
        } catch (RuntimeException | AssertionError failure) {
            report.close();
            throw failure;
        }
    }

    public void delete(Object employeeId, Map<String, Object> saved) {
        checkOrigin();
        detail(employeeId, saved.get("id"));
        new HrWorkspace(driver).open(kind.route);
        row(saved.get("code"))
                .findElement(By.cssSelector("button[data-action-type='delete']"))
                .click();
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button.swal2-confirm")))
                .click();
        wait.until(
                d ->
                        records(employeeId).stream()
                                .noneMatch(
                                        r ->
                                                saved.get("id")
                                                        .toString()
                                                        .equals(r.get("id").toString())));
        new HrMasterPage(driver).dismiss();
    }

    public void requestDelete(Object employeeId, Map<String, Object> saved) {
        detail(employeeId, saved.get("id"));
        new HrWorkspace(driver).open(kind.route);
        row(saved.get("code"))
                .findElement(By.cssSelector("button[data-action-type='delete']"))
                .click();
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button.swal2-cancel")));
    }
}
