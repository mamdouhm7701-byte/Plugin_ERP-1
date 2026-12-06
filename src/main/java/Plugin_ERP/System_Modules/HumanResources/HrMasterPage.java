/* شرح الملف: يضيف تعريفًا للموظفين من الواجهة ويقرأه ويعدله ويحذفه بالاسم والمعرف المحددين، مع مراجعة بيانات الاستعراض. */
package Plugin_ERP.System_Modules.HumanResources;

import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public final class HrMasterPage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public HrMasterPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(30));
    }

    private WebElement visible(String css) {
        return wait.until(
                d ->
                        d.findElements(By.cssSelector(css)).stream()
                                .filter(WebElement::isDisplayed)
                                .filter(WebElement::isEnabled)
                                .findFirst()
                                .orElse(null));
    }

    public void open(HrMasterScreen screen) {
        for (var button : driver.findElements(By.cssSelector(".b-sidebar button")))
            if (button.isDisplayed() && button.getText().trim().equals("إغلاق")) {
                button.click();
                break;
            }
        wait.until(
                d ->
                        d.findElements(By.cssSelector(".b-sidebar-backdrop")).stream()
                                .noneMatch(WebElement::isDisplayed));
        new HrWorkspace(driver).open(screen.route);
        wait.until(d -> !d.findElements(By.cssSelector("table")).isEmpty());
        settled();
    }

    private void settled() {
        wait.until(
                d ->
                        d.findElements(By.cssSelector(".b-overlay,.loading-bg")).stream()
                                .noneMatch(WebElement::isDisplayed));
    }

    public void create() {
        settled();
        visible("button[data-action-type='new']").click();
        visible("input[id='arabicName']");
    }

    public void input(String name, String value) {
        var field =
                visible(
                        ".b-sidebar input[id='"
                                + name
                                + "'],.b-sidebar textarea[id='"
                                + name
                                + "']");
        field.sendKeys(Keys.chord(Keys.CONTROL, "a"), value, Keys.TAB);
    }

    public String value(String name) {
        return displayedField(name).getDomProperty("value");
    }

    private WebElement displayedField(String name) {
        return wait.until(
                d ->
                        d
                                .findElements(
                                        By.cssSelector(
                                                ".b-sidebar input[id='"
                                                        + name
                                                        + "'],.b-sidebar textarea[id='"
                                                        + name
                                                        + "']"))
                                .stream()
                                .filter(WebElement::isDisplayed)
                                .findFirst()
                                .orElse(null));
    }

    public boolean readOnly(String name) {
        var input = displayedField(name);
        return !input.isEnabled() || "true".equals(input.getDomProperty("readOnly"));
    }

    public void notes(String text) {
        visible(".b-sidebar textarea#textarea")
                .sendKeys(Keys.chord(Keys.CONTROL, "a"), text, Keys.TAB);
    }

    public String notes() {
        return visible(".b-sidebar textarea#textarea").getDomProperty("value");
    }

    public void save() {
        visible(".b-sidebar button[type='submit']").click();
        wait.until(
                d ->
                        d.findElements(By.cssSelector(".b-sidebar input[id='arabicName']")).stream()
                                .noneMatch(WebElement::isDisplayed));
        dismiss();
    }

    public void dismiss() {
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementClickInterceptedException.class)
                .until(
                        d -> {
                            for (var button : d.findElements(By.cssSelector(".swal2-confirm")))
                                if (button.isDisplayed()) {
                                    button.click();
                                    return false;
                                }
                            return true;
                        });
    }

    private WebElement row(String name) {
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d ->
                                d.findElements(By.cssSelector("tbody tr")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .filter(
                                                r ->
                                                        r
                                                                .findElements(By.cssSelector("td"))
                                                                .stream()
                                                                .anyMatch(
                                                                        c ->
                                                                                c.getText()
                                                                                        .trim()
                                                                                        .equals(
                                                                                                name)))
                                        .findFirst()
                                        .orElse(null));
    }

    public Map<String, String> displayed(String name) {
        return Plugin_ERP.Util.DisplayedTableRow.values(row(name));
    }

    public void edit(String name) {
        settled();
        row(name).findElement(By.cssSelector("button[data-action-type='edit']")).click();
        wait.until(d -> name.equals(value("arabicName")));
    }

    public void delete(String name) {
        settled();
        row(name).findElement(By.cssSelector("button[data-action-type='delete']")).click();
        visible("button.swal2-confirm").click();
        dismiss();
    }

    public void requestDelete(String name) {
        settled();
        row(name).findElement(By.cssSelector("button[data-action-type='delete']")).click();
        visible("button.swal2-cancel");
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> records(HrMasterScreen screen) {
        Object result =
                Plugin_ERP.Util.VueComponentAccess.executeAsync(
                        driver,
                        """
                        const done=arguments[arguments.length-1];
                        erpVue.root().$store.dispatch('app/get',{url:arguments[0]}).then(rows=>done({ok:true,rows})).catch(e=>done({ok:false,status:e?.status||0}));
                        """,
                        screen.endpoint);
        if (!(result instanceof Map<?, ?> data)
                || !Boolean.TRUE.equals(data.get("ok"))
                || !(data.get("rows") instanceof List<?>))
            throw new IllegalStateException("تعذر تأكيد بيانات تعريف HR: " + screen.title);
        return (List<Map<String, Object>>) data.get("rows");
    }

    public Map<String, Object> record(HrMasterScreen screen, String name) {
        return records(screen).stream()
                .filter(r -> name.equals(r.get("arabicName")))
                .findFirst()
                .orElse(null);
    }

    public Map<String, Object> awaitRecord(HrMasterScreen screen, String name) {
        return wait.until(d -> record(screen, name));
    }

    public void awaitDeleted(HrMasterScreen screen, String name) {
        wait.until(d -> record(screen, name) == null);
    }

    public void attemptSave() {
        visible(".b-sidebar button[type='submit']").click();
    }

    public boolean nameRejected() {
        return wait.until(
                d ->
                        d
                                .findElements(
                                        By.cssSelector(
                                                ".b-sidebar"
                                                        + " input[id='arabicName'].is-invalid,.b-sidebar"
                                                        + " input[id='arabicName'][aria-invalid='true']"))
                                .stream()
                                .anyMatch(WebElement::isDisplayed));
    }

    public void cleanupInvalidRecord(HrMasterScreen screen, String englishMarker) {
        if (!englishMarker.matches("QA-HR-[a-f0-9-]+-invalid"))
            throw new IllegalArgumentException("اسم تنظيف غير صالح");
        HrWorkspace.requireOrigin(driver);
        var owned =
                records(screen).stream()
                        .filter(r -> englishMarker.equals(r.get("englishName")))
                        .toList();
        for (var record : owned) {
            Object id = record.get("id");
            Object result =
                    Plugin_ERP.Util.VueComponentAccess.executeAsync(
                            driver,
                            """
                            const done=arguments[arguments.length-1];erpVue.root().$store.dispatch('app/delete',{url:arguments[0],id:arguments[1]}).then(()=>done({ok:true})).catch(e=>done({ok:false,status:e?.status||0}));
                            """,
                            screen.endpoint,
                            id);
            // Read back even if the response failed: a committed delete must not be repeated.
            wait.until(d -> records(screen).stream().noneMatch(r -> r.get("id").equals(id)));
        }
    }
}
