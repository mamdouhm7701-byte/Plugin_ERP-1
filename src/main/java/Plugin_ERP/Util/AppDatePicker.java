/* شرح الملف: يختار التاريخ أو الفترة من التقويم الجديد، ويتأكد أن القيمة الظاهرة هي المطلوبة، مع ترك التقويم القديم للشاشات التي ما زالت تستخدمه. */
package Plugin_ERP.Util;

import java.time.*;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class AppDatePicker {
    private static final By RANGE = By.cssSelector(".app-date-picker--range");
    private final WebDriver driver;
    private final WebDriverWait wait;

    public AppDatePicker(WebDriver driver) {
        this.driver = driver;
        wait = UiPolling.configure(new WebDriverWait(driver, Duration.ofSeconds(15)));
        wait.ignoring(StaleElementReferenceException.class);
        wait.ignoring(ElementClickInterceptedException.class);
    }

    public static boolean hasRange(WebDriver driver) {
        return driver.findElements(RANGE).stream().anyMatch(WebElement::isDisplayed);
    }

    private WebElement range() {
        var visible = driver.findElements(RANGE).stream().filter(WebElement::isDisplayed).toList();
        if (visible.size() != 1) throw new IllegalStateException("لم يظهر اختيار فترة واحد بوضوح");
        return visible.getFirst();
    }

    public static boolean isBoundary(String label) {
        return Set.of(
                        "fromDate",
                        "toDate",
                        "من تاريخ",
                        "إلى تاريخ",
                        "الى تاريخ",
                        "الي تاريخ",
                        "from date",
                        "to date")
                .contains(label);
    }

    private static boolean from(String label) {
        if (!isBoundary(label))
            throw new IllegalArgumentException("Unknown date boundary: " + label);
        return Set.of("fromDate", "من تاريخ", "from date").contains(label);
    }

    static List<LocalDate> parseRange(String value) {
        String[] parts = value.strip().split("\\s+-\\s+", -1);
        if (parts.length != 2)
            throw new IllegalArgumentException("الفترة الظاهرة لا تحتوي تاريخ بداية ونهاية واضحين");
        return List.of(displayedDay(parts[0]), displayedDay(parts[1]));
    }

    private static LocalDate displayedDay(String value) {
        var timestamp =
                java.util.regex.Pattern.compile(
                                "^(.+?)[ T](\\p{Nd}{2}):(\\p{Nd}{2})(?::(\\p{Nd}{2}))?$")
                        .matcher(value.strip().replaceAll("\\p{Cf}", ""));
        if (!timestamp.matches()) return DocumentDates.parse(value);
        // Range captions can include time. Validate it before reading the calendar day.
        LocalTime.of(
                Integer.parseInt(timestamp.group(2)),
                Integer.parseInt(timestamp.group(3)),
                timestamp.group(4) == null ? 0 : Integer.parseInt(timestamp.group(4)));
        return DocumentDates.parse(timestamp.group(1));
    }

    static List<Optional<LocalDate>> partialRange(String value) {
        String[] parts = value.strip().split("\\s+-\\s+", -1);
        if (parts.length != 2)
            throw new IllegalArgumentException("لم تظهر بداية الفترة ونهايتها بوضوح");
        return Arrays.stream(parts)
                .map(
                        part ->
                                part.strip().equals("...") || part.strip().equals("…")
                                        ? Optional.<LocalDate>empty()
                                        : Optional.of(displayedDay(part)))
                .toList();
    }

    private List<Optional<LocalDate>> rangeState() {
        return partialRange(
                range().findElement(By.cssSelector(".app-date-picker__value")).getText());
    }

    public String boundary(String label) {
        return rangeState().get(from(label) ? 0 : 1).map(LocalDate::toString).orElse("");
    }

    public static String readBoundary(WebDriver driver, String name) {
        if (hasRange(driver)) return new AppDatePicker(driver).boundary(name);
        return driver.findElement(By.cssSelector("input[name='" + name + "']"))
                .getDomProperty("value")
                .substring(0, 10);
    }

    public void selectBoundary(String label, String isoDate) {
        var current = rangeState();
        LocalDate chosen = LocalDate.parse(isoDate);
        boolean first = from(label);
        if (current.get(first ? 0 : 1).filter(chosen::equals).isPresent()) return;
        LocalDate other =
                current.get(first ? 1 : 0)
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "الفترة ناقصة؛ حدّد الطرف الآخر من بيانات الحالة"
                                                        + " أولًا، أو اختر فترة كاملة"));
        LocalDate start = first ? chosen : other;
        LocalDate end = first ? other : chosen;
        selectRange(start.toString(), end.toString());
    }

    public void selectRange(String startDate, String endDate) {
        LocalDate start = LocalDate.parse(startDate), end = LocalDate.parse(endDate);
        if (end.isBefore(start))
            throw new IllegalArgumentException(
                    "اختيار الفترة الجديد لا يسمح بأن تكون النهاية قبل البداية");
        selectRangeInClickOrder(startDate, endDate);
    }

    public void selectRangeInClickOrder(String firstDate, String secondDate) {
        LocalDate first = LocalDate.parse(firstDate), second = LocalDate.parse(secondDate);
        LocalDate start = first.isBefore(second) ? first : second;
        LocalDate end = first.isAfter(second) ? first : second;
        WebElement picker = range();
        open(picker);
        choose(picker, first);
        choose(picker, second);
        wait.withMessage("الفترة الظاهرة لم تحتفظ بتاريخ البداية والنهاية المطلوبين")
                .until(d -> rangeState().equals(List.of(Optional.of(start), Optional.of(end))));
    }

    /** A report may expose independent reservation and delivery periods. */
    public void selectNamedRange(String name, LocalDate start, LocalDate end) {
        if (end.isBefore(start)) throw new IllegalArgumentException("Reversed range");
        var matches = fields(name);
        if (matches.size() != 1) throw new IllegalStateException("Expected one period: " + name);
        var picker = matches.getFirst().findElement(RANGE);
        open(picker);
        choose(picker, start);
        choose(picker, end);
        wait.withMessage("Incorrect displayed range: " + name)
                .until(
                        d ->
                                parseRange(
                                                picker.findElement(
                                                                By.cssSelector(
                                                                        ".app-date-picker__value"))
                                                        .getText())
                                        .equals(List.of(start, end)));
    }

    private List<WebElement> fields(String name) {
        return driver.findElements(By.cssSelector("fieldset.app-date-picker-group")).stream()
                .filter(WebElement::isDisplayed)
                .filter(
                        group ->
                                name.equals(group.getDomAttribute("name"))
                                        || name.equals(group.getDomAttribute("label-text"))
                                        || group.findElements(By.cssSelector("legend")).stream()
                                                .anyMatch(
                                                        label ->
                                                                label.getText()
                                                                        .strip()
                                                                        .equals(name)))
                .toList();
    }

    public String fieldValue(String name) {
        var matches = fields(name);
        if (matches.isEmpty()) return null;
        if (matches.size() != 1)
            throw new IllegalStateException("اسم حقل التاريخ غير واضح: " + name);
        String displayed =
                matches.getFirst()
                        .findElement(By.cssSelector(".app-date-picker__value"))
                        .getText()
                        .strip();
        if (Set.of("", "اختر التاريخ", "اختر تاريخ", "Select date", "Select Date")
                .contains(displayed)) return "";
        return DocumentDates.parse(displayed).toString();
    }

    public static String readField(WebDriver driver, String name, By legacyLocator) {
        String selected = new AppDatePicker(driver).fieldValue(name);
        if (selected != null) return selected;
        return driver.findElement(legacyLocator).getDomProperty("value");
    }

    public Boolean fieldValidity(String name) {
        String selected = fieldValue(name);
        if (selected == null) return null;
        return !selected.isBlank()
                && fields(name).getFirst().findElements(By.cssSelector(".text-danger")).stream()
                        .noneMatch(error -> error.isDisplayed() && !error.getText().isBlank());
    }

    public boolean selectField(String name, String date) {
        var matches = fields(name);
        if (matches.isEmpty()) return false;
        if (matches.size() != 1)
            throw new IllegalStateException("يوجد أكثر من حقل تاريخ بنفس الاسم: " + name);
        var picker =
                matches.getFirst()
                        .findElement(
                                By.cssSelector(".app-date-picker:not(.app-date-picker--range)"));
        LocalDate target = DocumentDates.parse(date);
        open(picker);
        choose(picker, target);
        wait.withMessage("حقل التاريخ لم يحتفظ بالقيمة المطلوبة: " + name)
                .until(d -> target.toString().equals(fieldValue(name)));
        return true;
    }

    /** A single date with a clock stays open after the day is chosen. */
    public void selectDateTime(String name, LocalDateTime value) {
        if (value.getSecond() != 0 || value.getNano() != 0)
            throw new IllegalArgumentException("The picker supports whole minutes only");
        var matches = fields(name);
        if (matches.size() != 1)
            throw new IllegalStateException("Expected one date and time field: " + name);
        var picker = matches.getFirst().findElement(By.cssSelector(".app-date-picker"));
        open(picker);
        choose(picker, value.toLocalDate());
        var clock = picker.findElements(By.cssSelector(".app-date-picker__clock select"));
        if (clock.size() != 2 || !clock.stream().allMatch(WebElement::isDisplayed))
            throw new IllegalStateException("Expected visible hour and minute controls: " + name);
        var time = value.toLocalTime().toString();
        new Select(clock.getFirst()).selectByValue(time.substring(0, 2));
        new Select(clock.getLast()).selectByValue(time.substring(3));
        String expected = value.toLocalDate() + " " + time;
        wait.withMessage("The picker did not display " + expected)
                .until(
                        d ->
                                picker.findElement(By.cssSelector(".app-date-picker__value"))
                                        .getText()
                                        .strip()
                                        .equals(expected));
        picker.findElement(By.cssSelector(".app-date-picker__trigger")).click();
        wait.until(
                d -> !picker.findElement(By.cssSelector(".app-date-picker__panel")).isDisplayed());
    }

    public static boolean selectForLocator(WebDriver driver, By locator, String value) {
        String selector = locator.toString();
        String normalized = selector.toLowerCase(Locale.ROOT);
        if (java.util.regex.Pattern.compile("placeholder\\s*=\\s*['\"]yyyy-mm-dd['\"]")
                .matcher(normalized)
                .find()) return new AppDatePicker(driver).selectField("date", value);
        if (!normalized.contains("date") && !selector.contains("تاريخ")) return false;
        var named =
                java.util.regex.Pattern.compile("(?:name|label-text)\\s*=\\s*['\"]([^'\"]+)['\"]")
                        .matcher(selector);
        if (named.find()) return new AppDatePicker(driver).selectField(named.group(1), value);
        return false;
    }

    private void open(WebElement picker) {
        var trigger = picker.findElement(By.cssSelector(".app-date-picker__trigger"));
        ((JavascriptExecutor) driver)
                .executeScript(
                        "arguments[0].scrollIntoView({block:'center',behavior:'instant'})",
                        trigger);
        wait.withMessage("التقويم مغطى بتحميل الشاشة ولم يصبح جاهزًا للاختيار")
                .until(
                        d -> {
                            picker.findElement(By.cssSelector(".app-date-picker__trigger")).click();
                            return true;
                        });
        wait.until(
                d -> picker.findElement(By.cssSelector(".app-date-picker__panel")).isDisplayed());
    }

    private YearMonth month(WebElement picker) {
        String caption =
                picker.findElement(By.cssSelector(".app-date-picker__month-label")).getText();
        return YearMonth.from(DocumentDates.parse("1 " + caption));
    }

    private void choose(WebElement picker, LocalDate date) {
        YearMonth target = YearMonth.from(date);
        for (int attempts = 0; attempts < 240; attempts++) {
            YearMonth shown = month(picker);
            if (shown.equals(target)) break;
            var buttons = picker.findElements(By.cssSelector(".app-date-picker__nav-btn"));
            if (buttons.size() != 2)
                throw new IllegalStateException("أزرار التقويم الجديد غير واضحة");
            buttons.get(target.isBefore(shown) ? 0 : 1).click();
            wait.until(d -> !month(picker).equals(shown));
        }
        if (!month(picker).equals(target))
            throw new IllegalStateException("التاريخ المطلوب خارج مدى التنقل المدعوم");
        wait.withMessage("لم يظهر يوم التقويم المطلوب " + date)
                .until(
                        d -> {
                            for (var button :
                                    picker.findElements(
                                            By.cssSelector(
                                                    ".app-date-picker__day:not(.is-outside)"))) {
                                String day = button.getText().strip();
                                if (day.equals(Integer.toString(date.getDayOfMonth()))
                                        && button.isDisplayed()
                                        && button.isEnabled()) {
                                    button.click();
                                    return true;
                                }
                            }
                            return false;
                        });
    }
}
