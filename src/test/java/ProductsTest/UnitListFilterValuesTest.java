/* شرح الملف: يراجع استعراض الوحدات ببيانات معلومة: كود واسم وحدتين، والبحث عن واحدة دون الأخرى، والبحث بلا نتائج، ومسح البحث لاستعادة السجلين. كل مراجعة حالة مستقلة ببيانات خاصة تُحذف بعد الاختبار. */
package ProductsTest;

import Plugin_ERP.System_Modules.Login.Products.*;
import Plugin_ERP.Util.DisplayedTableRow;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.*;

public final class UnitListFilterValuesTest extends ProductScenarioTest {
    protected Kind kind() {
        return Kind.UNIT;
    }

    protected ProductsModulePage modulePage() {
        return new UnitePage(driver);
    }

    private record Pair(ProductsTestData.Record first, ProductsTestData.Record second) {}

    private Pair openOwnedUnits() {
        var pair = new Pair(data.unit(1), data.unit(2));
        page.prOpen(kind().route);
        verify(pair.first());
        verify(pair.second());
        return pair;
    }

    private void verify(ProductsTestData.Record unit) {
        var row = page.prDisplayedRow("اسم الوحدة", unit.name());
        Assert.assertEquals(row.get("اسم الوحدة"), unit.name(), "اسم الوحدة في الاستعراض");
        Assert.assertEquals(
                row.get("الكود"),
                data.read(unit).get("code").toString(),
                "كود نفس الوحدة في الاستعراض");
    }

    private void excludes(ProductsTestData.Record unit) {
        new WebDriverWait(driver, Duration.ofSeconds(25))
                .withMessage("الوحدة غير المطلوبة ما زالت ظاهرة بعد البحث: " + unit.name())
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, "اسم الوحدة");
                            return rows != null
                                    && rows.stream()
                                            .noneMatch(
                                                    row ->
                                                            unit.name()
                                                                    .equals(row.get("اسم الوحدة")));
                        });
    }

    @Test
    public void listMatchesCodesAndNamesOfBothOwnedUnits() {
        openOwnedUnits();
    }

    @Test
    public void exactNameSearchKeepsOnlySelectedOwnedUnit() {
        var pair = openOwnedUnits();
        page.prSearch(pair.first().name());
        verify(pair.first());
        excludes(pair.second());
    }

    @Test
    public void missingNameSearchRemovesBothPreviouslyVisibleUnits() {
        var pair = openOwnedUnits();
        page.prSearch(marker + "-NO-MATCH");
        excludes(pair.first());
        excludes(pair.second());
    }

    @Test
    public void clearingSearchRestoresBothUnitsWithCorrectCodes() {
        var pair = openOwnedUnits();
        page.prSearch(pair.first().name());
        verify(pair.first());
        excludes(pair.second());
        page.prSearch("");
        verify(pair.first());
        verify(pair.second());
    }
}
