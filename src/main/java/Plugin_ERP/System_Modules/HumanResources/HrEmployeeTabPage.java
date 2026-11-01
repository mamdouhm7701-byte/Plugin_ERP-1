/* شرح الملف: يفتح تبويب الموظف المطلوب ويقرأ صفوفه ويعدل أو يحذف الصف المحدد داخله فقط، دون الخلط بين حقول التبويبات المتشابهة. */
package Plugin_ERP.System_Modules.HumanResources;

import Plugin_ERP.Util.*;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

public abstract class HrEmployeeTabPage {
    protected final WebDriver driver;
    protected final WebDriverWait wait;
    protected final HrFormFields fields;
    private final String tabKey;

    protected HrEmployeeTabPage(WebDriver driver, String tabKey) {
        this.driver = driver;
        this.tabKey = tabKey;
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        fields = new HrFormFields(driver);
    }

    public void open(Object employeeId) {
        new HrEmployeePage(driver).edit(employeeId);
        select();
    }

    public void select() {
        String title = new HrTablePage(driver).label(tabKey);
        By tab =
                By.xpath(
                        "//*[@role='tab'][normalize-space(.)="
                                + Plugin_ERP.System_Modules.Login.Coverage.ScreenPage.literal(title)
                                + "]");
        wait.until(ExpectedConditions.elementToBeClickable(tab)).click();
        wait.until(d -> "true".equals(d.findElement(tab).getDomAttribute("aria-selected")));
        pane();
    }

    protected WebElement pane() {
        return wait.until(
                d -> {
                    var panes =
                            d.findElements(By.cssSelector(".tab-pane.active")).stream()
                                    .filter(WebElement::isDisplayed)
                                    .toList();
                    if (panes.size() > 1)
                        throw new IllegalStateException("ظهر أكثر من تبويب موظف نشط");
                    return panes.isEmpty() ? null : panes.getFirst();
                });
    }

    protected void click(String key) {
        String text = new HrTablePage(driver).label(key);
        var button =
                wait.until(
                        d ->
                                pane()
                                        .findElements(
                                                By.xpath(
                                                        ".//button[normalize-space(.)="
                                                                + Plugin_ERP.System_Modules.Login
                                                                        .Coverage.ScreenPage
                                                                        .literal(text)
                                                                + "]"))
                                        .stream()
                                        .filter(WebElement::isDisplayed)
                                        .filter(WebElement::isEnabled)
                                        .findFirst()
                                        .orElse(null));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].scrollIntoView({block:'center'})", button);
        button.click();
    }

    protected WebElement row(String name) {
        return wait.ignoring(StaleElementReferenceException.class)
                .until(
                        d ->
                                pane().findElements(By.cssSelector("tbody tr")).stream()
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
        var row = row(name);
        var headers =
                row.findElement(By.xpath("ancestor::table[1]"))
                        .findElements(By.cssSelector("thead th"));
        var cells =
                row.findElements(By.cssSelector("td")).stream()
                        .map(
                                cell -> {
                                    var inputs =
                                            cell.findElements(By.cssSelector("input")).stream()
                                                    .filter(WebElement::isDisplayed)
                                                    .toList();
                                    return inputs.isEmpty()
                                            ? cell.getText()
                                            : inputs.getFirst().getDomProperty("value");
                                })
                        .toList();
        return DisplayedTableRow.values(headers.stream().map(WebElement::getText).toList(), cells);
    }

    public void editRow(String name) {
        row(name).findElement(By.cssSelector("button.btn-flat-secondary")).click();
    }

    public void deleteRow(String name) {
        row(name).findElement(By.cssSelector("button.btn-flat-danger")).click();
    }

    public void saveEmployee() {
        new HrEmployeePage(driver).save();
    }

    public String alert() {
        return wait.until(
                        ExpectedConditions.visibilityOfElementLocated(
                                By.cssSelector(".swal2-html-container")))
                .getText();
    }

    public int rowCount() {
        return (int)
                pane().findElements(By.cssSelector("tbody tr")).stream()
                        .filter(WebElement::isDisplayed)
                        .filter(
                                r ->
                                        !Objects.toString(r.getDomAttribute("class"), "")
                                                .contains("b-table-empty-row"))
                        .filter(r -> r.findElements(By.cssSelector("td")).size() > 1)
                        .count();
    }
}
