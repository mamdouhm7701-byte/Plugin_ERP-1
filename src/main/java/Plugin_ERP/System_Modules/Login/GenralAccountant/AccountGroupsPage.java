/* شرح الملف: يفتح مجموعات الحسابات ويبحث في قائمتها ويقرأ الكود والاسم الظاهرين. ينتظر النتيجة المطلوبة من الجدول نفسه، حتى لا يقبل نتائج البحث القديمة أثناء التحديث. */
package Plugin_ERP.System_Modules.Login.GenralAccountant;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.*;

import io.qameta.allure.Step;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.*;
import java.util.function.Predicate;

public final class AccountGroupsPage {
    private final WebDriver driver;
    private final ScreenPage screen;

    public AccountGroupsPage(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
    }

    @Step("فتح مجموعات الحسابات")
    public void open() {
        screen.open("accountGroups", "مجموعات الحسابات");
    }

    @Step("البحث في مجموعات الحسابات بالنص {text}")
    public void search(String text) {
        screen.type(By.cssSelector("input[placeholder*='بحث']"), text);
    }

    private List<Map<String, String>> rows() {
        return DisplayedTableRow.visibleRows(driver, "اسم المجموعة");
    }

    private void await(Predicate<List<Map<String, String>>> expected, String reason) {
        new WebDriverWait(driver, Duration.ofSeconds(25))
                .withMessage(reason)
                .until(
                        d -> {
                            var current = rows();
                            return current != null && expected.test(current);
                        });
    }

    @Step("انتظار صفوف مجموعات الحسابات للأكواد {codes} فقط")
    public void awaitExactCodes(List<String> codes) {
        await(
                rows -> DisplayedTableRow.codesMatch(rows, codes),
                "نتيجة بحث مجموعات الحسابات لم تطابق الأكواد المطلوبة");
    }

    @Step("التحقق من رجوع أكواد مجموعات التجربة {codes}")
    public void awaitContainsCodes(List<String> codes) {
        await(
                rows ->
                        codes.stream()
                                .allMatch(
                                        code ->
                                                rows.stream()
                                                                .filter(
                                                                        row ->
                                                                                code.equals(
                                                                                        row.get(
                                                                                                "الكود")))
                                                                .count()
                                                        == 1),
                "لم تظهر مجموعات التجربة بعد مسح البحث");
    }

    @Step("قراءة صف مجموعة الحسابات {name}")
    public Map<String, String> row(String name) {
        return DisplayedTableRow.findByText(driver, "اسم المجموعة", name);
    }
}
