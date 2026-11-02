/* شرح الملف: يفتح استعراض البيانات الأساسية ويبحث بالاسم ويقرأ صفوف الجدول بعد انتهاء التحميل. يفصل القائمة الخالية عن القائمة التي لم ينته تحميلها، حتى تكون نتيجة البحث واضحة. */
package Plugin_ERP.System_Modules.Login.BasicData;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.AbstractForDealer;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.SearchInput;

import io.qameta.allure.Step;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.*;
import java.util.function.Predicate;

public final class BasicMasterListPage extends AbstractForDealer {
    private final Pages destination;
    private final String nameColumn;

    public BasicMasterListPage(WebDriver driver, Pages destination, String nameColumn) {
        super(driver);
        this.destination = destination;
        this.nameColumn = nameColumn;
    }

    @Step("فتح استعراض البيانات الأساسية المطلوب")
    public void open() {
        NavigationHelper(destination);
    }

    @Step("البحث في قائمة البيانات الأساسية عن {query}")
    public void search(String query) {
        SearchInput.submit(driver, By.cssSelector("input[placeholder*='بحث']"), query);
    }

    public List<Map<String, String>> awaitRows(Predicate<List<Map<String, String>>> expected) {
        return new WebDriverWait(driver, Duration.ofSeconds(25))
                .withMessage("لم تظهر نتائج البحث المطلوبة في قائمة " + nameColumn)
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, nameColumn);
                            return rows != null && expected.test(rows) ? rows : null;
                        });
    }
}
