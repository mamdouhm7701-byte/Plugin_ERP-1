package Plugin_ERP.System_Modules.Login.purches;

import Plugin_ERP.Util.FormInteractions;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.*;

/** Scoped interactions for purchase controls recorded by the existing UI scanner. */
public final class PurchaseReviewControls {
    private final WebDriver driver;
    private final PurchaseModulePage page;
    private final WebDriverWait wait;
    private static final String MODAL = ".modal.show ";

    public PurchaseReviewControls(WebDriver driver, PurchaseModulePage page) {
        this.driver = driver;
        this.page = page;
        wait = new WebDriverWait(driver, Duration.ofSeconds(12));
        wait.ignoring(StaleElementReferenceException.class);
    }

    private WebElement one(By locator) {
        return wait.until(
                d -> {
                    var visible =
                            d.findElements(locator).stream()
                                    .filter(WebElement::isDisplayed)
                                    .toList();
                    if (visible.size() > 1)
                        throw new IllegalStateException("Ambiguous control: " + locator);
                    return visible.isEmpty() ? null : visible.getFirst();
                });
    }

    public WebElement field(String selector) {
        return one(By.cssSelector(selector));
    }

    public void click(String selector) {
        field(selector);
        page.puClick(By.cssSelector(selector));
    }

    public void modalButton(String text) {
        var action =
                By.xpath(
                        "//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space(.)='"
                                + text
                                + "']");
        one(action);
        page.puClick(action);
    }

    public void close(String label) {
        modalButton(label);
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".modal.show")));
    }

    public void dialog(String label) {
        page.puButton(label);
        field(".modal.show");
    }

    public void choose(String selector, String value) {
        field(selector);
        page.formInteractions()
                .choose(By.cssSelector(selector), value, FormInteractions.OptionMatch.CODE_SEGMENT);
    }

    public void other(String name) {
        page.selectPaymentMode("PaymentMethods");
        page.puChoose("طريقة الدفع", name);
    }

    public void label(String text) {
        var locator = By.xpath("//label[normalize-space(.)='" + text + "']");
        one(locator);
        page.puClick(locator);
    }

    public List<String> options(String selector) {
        var input = field(selector);
        input.click();
        try {
            return wait.until(
                    d -> {
                        var rows =
                                d.findElements(By.cssSelector("[role=option]")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .map(WebElement::getText)
                                        .filter(v -> !v.isBlank())
                                        .toList();
                        return rows.isEmpty() ? null : rows;
                    });
        } finally {
            input.sendKeys(Keys.ESCAPE);
        }
    }

    public void pickerSelect(String name) {
        page.puType(By.cssSelector(MODAL + "input[label-text='arabicName']"), name);
        pickerSelectVisible(name);
    }

    public void pickerSelectVisible(String name) {
        var observed = new String[] {"no picker row observed"};
        try {
            new WebDriverWait(driver, Duration.ofSeconds(12))
                    .ignoring(StaleElementReferenceException.class)
                    .withMessage("Picker add button click did not complete for " + name)
                    .until(d -> clickVisiblePickerPlus(d, name, observed));
        } catch (TimeoutException timeout) {
            throw new TimeoutException(timeout.getMessage() + " | " + observed[0], timeout);
        }
    }

    private boolean clickVisiblePickerPlus(WebDriver d, String name, String[] observed) {
        var rows =
                d.findElements(By.cssSelector(".modal.show tbody tr")).stream()
                        .filter(WebElement::isDisplayed)
                        .filter(row -> row.getText().contains(name))
                        .toList();
        if (rows.size() != 1) {
            observed[0] = "displayed picker rows for " + name + ": " + rows.size();
            return false;
        }
        var buttons =
                rows
                        .getFirst()
                        .findElements(
                                By.xpath(
                                        ".//button[.//*[local-name()='svg' and contains(@class,'feather-plus')]]"))
                        .stream()
                        .filter(WebElement::isDisplayed)
                        .toList();
        if (buttons.size() != 1) {
            observed[0] = "displayed plus buttons for " + name + ": " + buttons.size();
            return false;
        }
        var button = buttons.getFirst();
        observed[0] =
                "plus enabled="
                        + button.isEnabled()
                        + " disabled="
                        + button.getDomAttribute("disabled")
                        + " class="
                        + button.getDomAttribute("class");
        if (!button.isEnabled()) return false;
        try {
            button.click();
            return true;
        } catch (ElementClickInterceptedException retry) {
            Plugin_ERP.Bots.LogUtils.debug(
                    "Picker add click intercepted: " + retry.getClass().getSimpleName());
            observed[0] += " intercepted";
            return false;
        }
    }

    public void pickerOnly(String name) {
        wait.until(
                d -> {
                    var rows = page.puPickerRows();
                    return rows.size() == 1 && rows.getFirst().contains(name);
                });
    }

    public void awaitLines(String... names) {
        wait.until(d -> Arrays.stream(names).allMatch(n -> page.puLineCount(n) == 1));
    }

    public void cost(String expense, String method, String amount) {
        choose(MODAL + "div[name=expense] input[type=search]", expense);
        page.puType(By.cssSelector(MODAL + "input[name=value]"), amount);
        choose(MODAL + "div[name=paymentMethod] input[type=search]", method);
    }

    public String modalText() {
        return field(".modal.show").getText();
    }

    public void awaitCost(String expense) {
        wait.until(d -> page.puPickerRows().stream().anyMatch(r -> r.contains(expense)));
    }

    public Map<String, String> dashboardRow(String column, String name) {
        var table =
                By.xpath("//table[.//thead//th[contains(normalize-space(.),'" + column + "')]]");
        return wait.until(
                d -> {
                    for (var el : d.findElements(table)) {
                        if (!el.isDisplayed()) continue;
                        var headers =
                                el.findElements(By.cssSelector("thead th")).stream()
                                        .map(x -> x.getText().split("\\n")[0].trim())
                                        .toList();
                        for (var tr : el.findElements(By.cssSelector("tbody tr"))) {
                            var cells = tr.findElements(By.tagName("td"));
                            if (cells.size() != headers.size()
                                    || cells.stream().noneMatch(c -> c.getText().contains(name)))
                                continue;
                            Map<String, String> result = new LinkedHashMap<>();
                            for (int i = 0; i < cells.size(); i++)
                                result.put(headers.get(i), cells.get(i).getText().trim());
                            return result;
                        }
                    }
                    return null;
                });
    }

    public Map<String, Object> state(String selector) {
        return Map.of(
                "enabled",
                field(selector).isEnabled(),
                "readonly",
                field(selector).getDomAttribute("readonly") != null);
    }

    public void pickerBarcode(String barcode, String name) {
        page.puType(By.cssSelector(MODAL + "#barcode"), barcode);
        pickerOnly(name);
    }

    public void pickerName(String name) {
        page.puType(By.cssSelector(MODAL + "input[label-text='arabicName']"), name);
        pickerOnly(name);
    }

    public void pickerCategory(String category) {
        choose(MODAL + "div[name=category] input[type=search]", category);
    }

    public void pickerQuantity(String name, String quantity) {
        page.puType(
                By.xpath(
                        "//div[contains(@class,'modal') and contains(@class,'show')]//tr[.//td[contains(normalize-space(),'"
                                + name
                                + "')]]//input[@placeholder='الكمية']"),
                quantity);
    }

    public void pickerUnit(String name, String unit) {
        page.puType(By.cssSelector(MODAL + "input[label-text='arabicName']"), name);
        wait.until(d -> page.puPickerRows().stream().anyMatch(row -> row.contains(name)));
        page.formInteractions()
                .choose(
                        By.xpath(
                                "//div[contains(@class,'modal') and contains(@class,'show')]//tr[.//td[contains(normalize-space(),'"
                                        + name
                                        + "')]]//fieldset[@placeholder='unit']//input"),
                        unit,
                        FormInteractions.OptionMatch.CODE_SEGMENT);
        wait.until(d -> pickerRow(name).getText().contains(unit));
    }

    public boolean pickerPrice(String name, String price) {
        var inputs =
                pickerRow(name).findElements(By.cssSelector("input[type=number]")).stream()
                        .filter(WebElement::isDisplayed)
                        .filter(e -> !"الكمية".equals(e.getDomAttribute("placeholder")))
                        .toList();
        if (inputs.size() != 1) return false;
        page.puType(
                By.xpath(
                        "//div[contains(@class,'modal') and contains(@class,'show')]//tr[.//td[contains(normalize-space(),'"
                                + name
                                + "')]]//input[@type='number' and not(@placeholder='الكمية')]"),
                price);
        return true;
    }

    public void pickerUnselect(String name) {
        page.puType(By.cssSelector(MODAL + "input[label-text='arabicName']"), name);
        var row = pickerRow(name);
        var reverse =
                row.findElements(
                        By.xpath(
                                ".//button[.//*[local-name()='svg' and (contains(@class,'feather-minus') or contains(@class,'feather-x') or contains(@class,'feather-check'))]]"));
        if (reverse.size() == 1) {
            page.puClick(
                    By.xpath(
                            "//div[contains(@class,'modal') and contains(@class,'show')]//tr[.//td[contains(normalize-space(),'"
                                    + name
                                    + "')]]//button[.//*[local-name()='svg' and (contains(@class,'feather-minus') or contains(@class,'feather-x') or contains(@class,'feather-check'))]]"));
            return;
        }
        pickerSelect(name);
    }

    public List<String> pickerPageSizes() {
        return new Select(field(MODAL + "#perPageSelect"))
                .getOptions().stream().map(e -> e.getDomProperty("value")).toList();
    }

    public void pickerPageSize(String size) {
        new Select(field(MODAL + "#perPageSelect")).selectByValue(size);
    }

    public void pickerPage(int pageNo) {
        var next = By.cssSelector(MODAL + "button[aria-label='Go to page " + pageNo + "']");
        wait.until(d -> one(next).isEnabled());
        page.puClick(next);
    }

    public void treasury() {
        label("خزينة");
    }

    public WebElement attachmentFile() {
        return field(MODAL + "input[type=file]");
    }

    public WebElement dashboardTableSelect(String header) {
        return wait.until(
                d -> {
                    var tables =
                            d
                                    .findElements(
                                            By.xpath(
                                                    "//table[.//thead//th[contains(normalize-space(.),'"
                                                            + header
                                                            + "')]]"))
                                    .stream()
                                    .filter(WebElement::isDisplayed)
                                    .toList();
                    if (tables.size() != 1) return null;
                    WebElement node = tables.getFirst();
                    for (int i = 0; i < 8 && node != null; i++) {
                        var selects =
                                node.findElements(By.tagName("select")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .toList();
                        if (selects.size() == 1) return selects.getFirst();
                        if (selects.size() > 1) return null;
                        node = node.findElement(By.xpath(".."));
                    }
                    return null;
                });
    }

    private WebElement pickerRow(String name) {
        return one(
                By.xpath(
                        "//div[contains(@class,'modal') and contains(@class,'show')]//tr[.//td[contains(normalize-space(),'"
                                + name
                                + "')]]"));
    }
}
