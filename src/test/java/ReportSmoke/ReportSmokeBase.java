/* شرح الملف: يفتح تقريرًا واحدًا بأبسط فلتر ويتأكد أنه رجع بيانات. للقراءة فقط: لا ينشئ بيانات ولا ينظف شيئًا. */
package ReportSmoke;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import Plugin_ERP.Util.AppDatePicker;
import io.qameta.allure.Allure;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public abstract class ReportSmokeBase extends BaseTest {
    /** Statements can be empty for one party, so a few different choices are tried. */
    private static final int CHOICES_TO_TRY = 10;

    private static final List<String> PROBLEMS = Collections.synchronizedList(new ArrayList<>());

    /**
     * One report tab. {@code requiredChoice} is the label of the dropdown the report cannot run
     * without; {@code table} is false for reports printed as labels rather than rows; {@code
     * button} names the preview button when its text does not start with the usual word.
     */
    protected record Report(
            String title,
            String requiredChoice,
            boolean table,
            String button,
            String option,
            boolean addsItem) {
        Report(String title, String requiredChoice, boolean table) {
            this(title, requiredChoice, table, null, null, false);
        }

        Report button(String text) {
            return new Report(title, requiredChoice, table, text, option, addsItem);
        }

        /** Searches the required dropdown for {@code text}, for an entry known to carry data. */
        Report option(String text) {
            return new Report(title, requiredChoice, table, button, text, addsItem);
        }

        /** For reports that print only the items added to their list. */
        Report addingFirstItem() {
            return new Report(title, requiredChoice, table, button, option, true);
        }

        @Override
        public String toString() {
            return title;
        }
    }

    protected static Report report(String title) {
        return new Report(title, null, true);
    }

    protected static Report report(String title, String requiredChoice) {
        return new Report(title, requiredChoice, true);
    }

    protected abstract String route();

    protected abstract String catalogueTitle();

    protected abstract List<Report> reports();

    @DataProvider(name = "reports")
    public Object[][] reportRows() {
        Set<String> only = onlyTitles();
        return reports().stream()
                .filter(r -> only.isEmpty() || only.contains(r.title()))
                .map(r -> new Object[] {r})
                .toArray(Object[][]::new);
    }

    /** Titles listed in the file named by {@code -Dreport.only.file}, to rerun only those. */
    private static Set<String> onlyTitles() {
        String file = System.getProperty("report.only.file", "");
        if (file.isBlank()) return Set.of();
        try {
            return new HashSet<>(Files.readAllLines(Path.of(file)));
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
    }

    @Test(dataProvider = "reports")
    public void reportOpensAndReturnsData(Report report) {
        requirePreparedSession();
        Allure.parameter("التقرير", report.title());
        try {
            check(report);
        } catch (SkipException notShown) {
            throw notShown;
        } catch (RuntimeException | AssertionError problem) {
            String reason = String.valueOf(problem.getMessage()).lines().findFirst().orElse("");
            PROBLEMS.add(catalogueTitle() + " / " + report.title() + " — " + reason);
            throw problem;
        }
    }

    @AfterSuite(alwaysRun = true)
    public void printProblemReports() {
        synchronized (PROBLEMS) {
            System.out.println("===== تقارير فيها مشكلة: " + PROBLEMS.size() + " =====");
            PROBLEMS.forEach(System.out::println);
            PROBLEMS.clear();
        }
    }

    private void check(Report report) {
        var screen = new ScreenPage(driver);
        int attempts = report.requiredChoice() == null ? 1 : CHOICES_TO_TRY;
        String emptiness = "";
        for (int choice = 0; choice < attempts; choice++) {
            openTab(screen, report);
            if (report.requiredChoice() != null
                    && !choose(report.requiredChoice(), report.option(), choice)) {
                if (choice == 0) Assert.fail("لا توجد اختيارات في فلتر " + report.requiredChoice());
                break;
            }
            try (var preview = new ReportCataloguePage(driver)) {
                widenPeriod(preview);
                if (report.addsItem()) addFirstItem(screen);
                preview.show(report.button() != null ? report.button() : previewButton());
                var errors = preview.renderingErrors();
                Assert.assertTrue(errors.isEmpty(), "ظهر خطأ داخل التقرير: " + errors);
                var cells = preview.cells();
                if (!report.table()) return;
                if (ReportDataRows.count(cells) > 0) return;
                emptiness = "التقرير فتح ورجع فاضي (عناوين وإجمالي بدون صفوف بيانات)";
            }
        }
        Assert.fail(emptiness);
    }

    private void openTab(ScreenPage screen, Report report) {
        screen.open(route(), catalogueTitle());
        By tab =
                By.xpath(
                        "//li[contains(@class,'nav-item-report')][normalize-space(.)="
                                + ScreenPage.literal(report.title())
                                + "]");
        new WebDriverWait(driver, Duration.ofSeconds(20))
                .withMessage("لم تظهر أي تقارير في شاشة " + catalogueTitle())
                .until(d -> !d.findElements(By.cssSelector("li.nav-item-report")).isEmpty());
        if (!screen.visible(tab))
            throw new SkipException("التقرير غير ظاهر في هذا الفرع: " + report.title());
        screen.click(tab);
        screen.settled();
    }

    private void addFirstItem(ScreenPage screen) {
        screen.click(By.xpath("//button[normalize-space(.)='اضافة صنف']"));
        screen.click(
                By.xpath(
                        "(//div[contains(@class,'modal') and contains(@class,'show')]"
                                + "//tbody/tr//button[.//*[local-name()='svg' and"
                                + " contains(@class,'feather-plus')]])[1]"));
        String footer = "//div[contains(@class,'modal') and contains(@class,'show')]//button";
        By close = By.xpath(footer + "[normalize-space(.)='إغلاق']");
        screen.click(visible(close) ? close : By.xpath(footer + "[normalize-space(.)='حفظ']"));
        new WebDriverWait(driver, Duration.ofSeconds(15))
                .until(d -> !visible(By.cssSelector(".modal.show")));
    }

    /**
     * Uses the current year so far; the application silently ignores dates outside the fiscal year.
     */
    private void widenPeriod(ReportCataloguePage preview) {
        // Forms with a second period (such as due dates) already default to the whole year.
        long pickers =
                driver.findElements(By.cssSelector(".app-date-picker--range")).stream()
                        .filter(WebElement::isDisplayed)
                        .count();
        if (pickers > 1) return;
        boolean period =
                AppDatePicker.hasRange(driver)
                        || (visible(dateBox("من تاريخ")) && visible(dateBox("الي تاريخ")));
        if (!period) return;
        LocalDate today = LocalDate.now();
        preview.period(today.withDayOfYear(1).toString(), today.toString());
    }

    private static By dateBox(String label) {
        return By.xpath(
                "//*[self::label or self::legend][normalize-space(.)="
                        + ScreenPage.literal(label)
                        + "]/following::input[1][@placeholder='YYYY-MM-DD']");
    }

    private boolean visible(By locator) {
        return driver.findElements(locator).stream().anyMatch(WebElement::isDisplayed);
    }

    private String previewButton() {
        return new WebDriverWait(driver, Duration.ofSeconds(15))
                .withMessage("لم يظهر زر استعراض التقرير")
                .until(
                        d ->
                                d.findElements(By.cssSelector(".content-body button")).stream()
                                        .filter(WebElement::isDisplayed)
                                        .map(button -> button.getText().trim())
                                        .filter(text -> text.startsWith("استعراض"))
                                        .findFirst()
                                        .orElse(null));
    }

    /** Picks the option at {@code index}; false when the dropdown has no such option. */
    private boolean choose(String label, String search, int index) {
        By box =
                By.xpath(
                        "//*[self::label or self::legend][normalize-space(.)="
                                + ScreenPage.literal(label)
                                + "]/following::input[contains(@class,'vs__search')][1]");
        var wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        wait.ignoring(StaleElementReferenceException.class);
        WebElement input =
                wait.withMessage("لم يظهر فلتر " + label)
                        .until(
                                d ->
                                        d.findElements(box).stream()
                                                .filter(WebElement::isDisplayed)
                                                .findFirst()
                                                .orElse(null));
        // Scroll to the middle so the fixed page header cannot cover the dropdown.
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].scrollIntoView({block:'center'})", input);
        // A loading overlay can still cover the form just after the tab opens.
        wait.ignoring(ElementClickInterceptedException.class);
        wait.until(
                d -> {
                    input.click();
                    return true;
                });
        if (search != null) input.sendKeys(search);
        String list = input.getDomAttribute("aria-controls");
        By options =
                By.xpath("//ul[@id='" + list + "']//li[contains(@class,'vs__dropdown-option')]");
        try {
            wait.until(d -> d.findElements(options).size() > index);
        } catch (TimeoutException noSuchOption) {
            input.sendKeys(Keys.ESCAPE);
            return false;
        }
        driver.findElements(options).get(index).click();
        return true;
    }
}
