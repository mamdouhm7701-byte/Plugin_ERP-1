package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.Util.AppDatePicker;
import Plugin_ERP.Util.DocumentDates;
import Plugin_ERP.Util.NativeCheckbox;
import Plugin_ERP.Util.UiPolling;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

/** The maintenance editor and its month tables live inside the existing car form. */
public final class ConcreteCarMaintenancePage {
    private static final String HEADING = "//h5[normalize-space(.)='جدولة الصيانة']";
    private static final String EDITOR = HEADING + "/following-sibling::div[1]";
    private static final By NOTES = By.xpath(EDITOR + "//input[@maxlength='500']");
    private static final By GROUPS = By.xpath(HEADING + "/following-sibling::div[h6]");
    private static final By BOX =
            By.cssSelector(".maintenance-completed-check input[type=checkbox]");
    private static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.ROOT);

    public record Appointment(LocalDateTime when, String note, boolean completed) {}

    public record Month(YearMonth month, List<Appointment> rows) {}

    private final WebDriver driver;
    private final ScreenPage screen;
    private final WebDriverWait wait;

    public ConcreteCarMaintenancePage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        wait = UiPolling.configure(new WebDriverWait(driver, Duration.ofSeconds(20)));
        wait.ignoring(StaleElementReferenceException.class);
    }

    public void open(String name) {
        screen.open("cars/", "السيارات");
        editCar(name);
    }

    private void editCar(String name) {
        screen.search(name);
        screen.rowAction(name, "edit");
        wait.withMessage("The selected car was not loaded")
                .until(d -> name.equals(screen.value(By.cssSelector("input[name=arabicName]"))));
        screen.visibleElement(By.xpath(HEADING));
        screen.visibleElement(NOTES);
        screen.visibleElement(screen.button("إضافة موعد"));
    }

    public void saveAndReopen(String name) {
        screen.click(By.cssSelector("button[data-action-type=save][type=submit]"));
        wait.withMessage("Saving the car did not return to the list")
                .until(d -> d.getCurrentUrl().matches(".*/#/cars/?$"));
        screen.dismissSuccess();
        screen.settled();
        editCar(name);
    }

    public void add(LocalDateTime when, String note) {
        enter(when, note);
        screen.click("إضافة موعد");
        screen.visibleElement(row(when));
    }

    public void edit(LocalDateTime original, LocalDateTime replacement, String note) {
        driver.findElement(row(original))
                .findElement(By.cssSelector("button[data-action-type=edit]"))
                .click();
        By saveRow = By.xpath(EDITOR + "//button[normalize-space(.)='حفظ']");
        screen.visibleElement(saveRow);
        enter(replacement, note);
        screen.click(saveRow);
        screen.visibleElement(row(replacement));
        screen.visibleElement(screen.button("إضافة موعد"));
    }

    private void enter(LocalDateTime when, String note) {
        new AppDatePicker(driver).selectDateTime("تاريخ ووقت الصيانة", when);
        screen.type(NOTES, note);
    }

    public String addWithoutDate(String note) {
        screen.type(NOTES, note);
        screen.click("إضافة موعد");
        String message = screen.visibleElement(By.cssSelector(".swal2-popup")).getText();
        screen.dismissSuccess();
        return message;
    }

    private By row(LocalDateTime when) {
        return By.xpath(
                HEADING
                        + "/following-sibling::div[h6]//tbody/tr[td[normalize-space(.)="
                        + ScreenPage.literal(DISPLAY.format(when))
                        + "]]");
    }

    public void toggle(LocalDateTime when) {
        var input = screen.visibleElement(row(when)).findElement(BOX);
        NativeCheckbox.set(driver, input, !input.isSelected());
    }

    public List<Month> months() {
        List<Month> result = new ArrayList<>();
        for (var group : driver.findElements(GROUPS)) {
            var title = group.findElement(By.tagName("h6")).getText();
            var month = YearMonth.from(DocumentDates.parse("1 " + title));
            var headings =
                    group.findElements(By.cssSelector("thead th")).stream()
                            .map(e -> e.getText().strip())
                            .toList();
            if (!headings.contains("تمت الصيانة"))
                throw new AssertionError("Missing completion column for " + title);
            var rows = new ArrayList<Appointment>();
            for (var row : group.findElements(By.cssSelector("tbody tr"))) {
                var cells = row.findElements(By.tagName("td"));
                var when = LocalDateTime.parse(cells.get(1).getText().strip(), DISPLAY);
                if (!row.findElement(By.cssSelector(".maintenance-completed-check")).isDisplayed())
                    throw new AssertionError("Missing completion control for " + when);
                rows.add(
                        new Appointment(
                                when, cells.get(2).getText(), row.findElement(BOX).isSelected()));
            }
            result.add(new Month(month, rows));
        }
        return result;
    }
}
