package Plugin_ERP.System_Modules.Login.Coverage;

import Plugin_ERP.Util.FormInteractions;
import java.time.LocalDate;
import java.util.List;
import org.openqa.selenium.*;

public final class ConcreteReviewPage extends ScreenPage {
    public ConcreteReviewPage(WebDriver driver) {
        super(driver);
    }

    public boolean hasColumn(String name) {
        return visible(By.xpath("//form//thead//th[normalize-space(.)=" + literal(name) + "]"));
    }

    public By cell(String name, String heading) {
        String row = "//tbody/tr[td[normalize-space(.)=" + literal(name) + "]]";
        String column =
                visibleElement(
                                By.xpath(
                                        row
                                                + "/ancestor::table[1]//thead//th[normalize-space(.)="
                                                + literal(heading)
                                                + "]"))
                        .getDomAttribute("aria-colindex");
        if (column == null) throw new AssertionError("Missing column " + heading);
        return By.xpath(row + "/td[@aria-colindex=" + literal(column) + "]");
    }

    public void selectCement(String item, String type) {
        var target = visibleElement(cell(item, "نوع الأسمنت"));
        target.findElement(By.cssSelector(".vs__dropdown-toggle")).click();
        click(By.xpath("//*[@role='option' and normalize-space(.)=" + literal(type) + "]"));
        ready.until(d -> cement(item).equals(type));
    }

    public void awaitReservationCement(String item, String type) {
        var selector =
                visibleElement(cell(item, "نوع الأسمنت"))
                        .findElement(By.cssSelector("input.vs__search"));
        if (selector.isEnabled() && !type.equals(cement(item))) selectCement(item, type);
        ready.withMessage("Reservation must show the cement type configured on its owned item")
                .until(d -> type.equals(cement(item)));
    }

    public String cement(String item) {
        var value = visibleElement(cell(item, "نوع الأسمنت"));
        var selected = value.findElements(By.cssSelector(".vs__selected"));
        return (selected.isEmpty() ? value : selected.getFirst()).getText().trim();
    }

    private List<WebElement> dateFields() {
        return ready.until(
                d -> {
                    var dates =
                            d.findElements(By.cssSelector("form fieldset[name='date']")).stream()
                                    .filter(WebElement::isDisplayed)
                                    .toList();
                    return dates.size() == 2 ? dates : null;
                });
    }

    public List<String> reservationDates() {
        return dateFields().stream()
                .map(
                        field ->
                                field.findElement(By.cssSelector(".app-date-picker__trigger"))
                                        .getText()
                                        .strip())
                .toList();
    }

    public void chooseReservationDay(LocalDate date) {
        var trigger = By.cssSelector(".app-date-picker__trigger");
        var days = By.cssSelector(".app-date-picker__day:not(.is-outside)");
        dateFields().getLast().findElement(trigger).click();
        ready.until(
                        d ->
                                dateFields().getLast().findElements(days).stream()
                                        .filter(WebElement::isDisplayed)
                                        .filter(WebElement::isEnabled)
                                        .filter(
                                                e ->
                                                        Integer.toString(date.getDayOfMonth())
                                                                .equals(e.getText().strip()))
                                        .findFirst()
                                        .orElse(null))
                .click();
        ready.until(d -> date.toString().equals(reservationDates().getLast()));
        dateFields().getLast().findElement(trigger).click();
        visibleElement(days);
        dateFields().getLast().findElement(trigger).click();
        ready.until(d -> !visible(days) && date.toString().equals(reservationDates().getLast()));
    }

    public boolean ingredientsVisible(
            String first, String firstCode, String second, String secondCode, String output) {
        var expected = java.util.Map.of(first, firstCode, second, secondCode);
        settled();
        return driver.findElements(By.cssSelector("form table")).stream()
                .filter(WebElement::isDisplayed)
                .anyMatch(
                        table -> {
                            var rows =
                                    table.findElements(By.xpath("./tbody/tr")).stream()
                                            .filter(WebElement::isDisplayed)
                                            .map(
                                                    row ->
                                                            row
                                                                    .findElements(By.xpath("./td"))
                                                                    .stream()
                                                                    .map(c -> c.getText().strip())
                                                                    .toList())
                                            .toList();
                            return rows.size() == 2
                                    && rows.stream().noneMatch(row -> row.contains(output))
                                    && expected.entrySet().stream()
                                            .allMatch(
                                                    e ->
                                                            rows.stream()
                                                                            .filter(
                                                                                    row ->
                                                                                            row
                                                                                                            .contains(
                                                                                                                    e
                                                                                                                            .getKey())
                                                                                                    && row
                                                                                                            .contains(
                                                                                                                    e
                                                                                                                            .getValue()))
                                                                            .count()
                                                                    == 1);
                        });
    }

    public void verifyOrderType(String code, String expected, String excluded) {
        ready.withMessage("Order type " + expected + " for code " + code)
                .until(
                        d -> {
                            var rows =
                                    Plugin_ERP.Util.DisplayedTableRow.visibleRows(d, "نوع الحركة");
                            return rows != null
                                    && rows.stream()
                                                    .filter(
                                                            row ->
                                                                    code.equals(row.get("الكود"))
                                                                            && expected.equals(
                                                                                    row.get(
                                                                                            "نوع الحركة")))
                                                    .count()
                                            == 1
                                    && rows.stream()
                                            .noneMatch(
                                                    row -> excluded.equals(row.get("نوع الحركة")));
                        });
    }

    public void stopCurrentReservation() {
        var checkbox =
                visibleElement(
                                By.xpath(
                                        "//form//h6[normalize-space(.)='حجز"
                                                + " متوقف']/following-sibling::fieldset[1]"))
                        .findElement(By.cssSelector("input[type='checkbox']"));
        Plugin_ERP.Util.NativeCheckbox.set(driver, checkbox, true);
        ready.until(d -> checkbox.isSelected());
    }

    public void requireStopped(String code, boolean expected) {
        ready.until(
                d ->
                        visibleElement(cell(code, "حجز متوقف"))
                                        .findElement(By.cssSelector("input[type='checkbox']"))
                                        .isSelected()
                                == expected);
    }

    public void customPeriod() {
        if (Plugin_ERP.Util.AppDatePicker.hasRange(driver)) return;
        var option =
                Plugin_ERP.Util.VueComponentAccess.execute(
                        driver,
                        """
                        const vm=erpVue.root().$router.currentRoute.matched.at(-1).instances.default;
                        const row=vm.optionsType?.find(r=>r.id==='fromDateToDate');
                        return row?.arabicName||row?.englishName||erpVue.root().$t('fromDateToDate');
                        """);
        interactions.choose(
                By.cssSelector("input.vs__search"),
                option.toString(),
                FormInteractions.OptionMatch.EXACT_THEN_CONTAINS);
        ready.until(Plugin_ERP.Util.AppDatePicker::hasRange);
        settled();
    }

    public void dashboardDay(LocalDate day) {
        String iso = day.toString();
        var calendar = new Plugin_ERP.Util.AppDatePicker(driver);
        var js = (JavascriptExecutor) driver;
        var start = js.executeScript("return performance.now()");
        try {
            calendar.selectRange(iso, iso);
        } catch (IllegalArgumentException partial) {
            if (!partial.getMessage().contains("لم تظهر بداية الفترة")) throw partial;
            // Some dashboard refreshes clear the caption. Verify the two requested dates instead.
            ready.withMessage("Expected both dashboard request boundaries " + iso)
                    .until(
                            d ->
                                    Boolean.TRUE.equals(
                                            js.executeScript(
                                                    """
                                                    return performance.getEntriesByType('resource').some(e=>{
                                                      if(e.startTime<arguments[0] || !['fetch','xmlhttprequest'].includes(e.initiatorType))return false;
                                                      const url=new URL(e.name);
                                                      if(!/sales|dashboard|statistics/i.test(url.pathname))return false;
                                                      const dates=[...url.searchParams].filter(([key])=>/date|from|to$/i.test(key)).map(([,v])=>v.slice(0,10));
                                                      return dates.length===2 && dates.every(v=>v===arguments[1]);
                                                    });
                                                    """,
                                                    start,
                                                    iso)));
        }
        settled();
    }

    public void orderType(String label) {
        click(By.xpath("//label[normalize-space(.)=" + literal(label) + "]"));
        settled();
    }

    public void requireOnlyCode(String code, String excluded) {
        ready.until(
                d -> {
                    var rows =
                            d.findElements(By.cssSelector("tbody tr")).stream()
                                    .filter(WebElement::isDisplayed)
                                    .toList();
                    return rows.stream()
                                            .filter(
                                                    r ->
                                                            !r.findElements(
                                                                            By.xpath(
                                                                                    "./td[normalize-space(.)="
                                                                                            + literal(
                                                                                                    code)
                                                                                            + "]"))
                                                                    .isEmpty())
                                            .count()
                                    == 1
                            && rows.stream()
                                    .noneMatch(
                                            r ->
                                                    !r.findElements(
                                                                    By.xpath(
                                                                            "./td[normalize-space(.)="
                                                                                    + literal(
                                                                                            excluded)
                                                                                    + "]"))
                                                            .isEmpty());
                });
    }
}
