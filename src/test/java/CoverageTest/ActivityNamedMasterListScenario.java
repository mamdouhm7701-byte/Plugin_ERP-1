/* شرح الملف: أربع مراجعات مستقلة لقوائم البيانات الخاصة بالأنشطة: اسم وكود سجلين، البحث عن واحد، البحث دون نتائج، ومسح البحث. يقرأ الأعمدة التي تظهر للمستخدم ولا يكتفي بفتح الشاشة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.DisplayedTableRow;

import TestSupport.BasicDataFixtures;
import TestSupport.BasicDataScenarioTest;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.*;

public abstract class ActivityNamedMasterListScenario extends BasicDataScenarioTest {
    protected abstract String endpoint();

    protected abstract String route();

    protected abstract String title();

    protected String nameHeading() {
        return "الاسم";
    }

    protected Map<String, Object> fixtureValues() {
        return Map.of();
    }

    protected void verifyAdditionalColumns(
            BasicDataFixtures.Record record, Map<String, String> row) {}

    private record Pair(BasicDataFixtures.Record first, BasicDataFixtures.Record second) {}

    private ScreenPage page;

    private Pair openRecords() {
        var pair =
                new Pair(
                        basicData().fixture("list-one", endpoint(), fixtureValues()),
                        basicData().fixture("list-two", endpoint(), fixtureValues()));
        page = new ScreenPage(driver);
        page.open(route(), title());
        verify(pair.first());
        verify(pair.second());
        return pair;
    }

    private void verify(BasicDataFixtures.Record record) {
        var row = DisplayedTableRow.findByText(driver, nameHeading(), record.name());
        Assert.assertEquals(row.get(nameHeading()), record.name(), "اسم السجل في الاستعراض");
        Assert.assertEquals(
                row.get("الكود"),
                basicData().read(record).get("code").toString(),
                "كود نفس السجل في الاستعراض");
        verifyAdditionalColumns(record, row);
    }

    private void only(BasicDataFixtures.Record record) {
        String code = basicData().read(record).get("code").toString();
        new WebDriverWait(driver, Duration.ofSeconds(25))
                .withMessage("نتيجة البحث لا تخص السجل المختار وحده")
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, nameHeading());
                            return rows != null
                                    && DisplayedTableRow.codesMatch(rows, List.of(code));
                        });
        verify(record);
    }

    private void empty() {
        new WebDriverWait(driver, Duration.ofSeconds(25))
                .withMessage("بقيت سجلات ظاهرة رغم البحث غير المطابق")
                .until(
                        d -> {
                            var rows = DisplayedTableRow.visibleRows(d, nameHeading());
                            return rows != null && rows.isEmpty();
                        });
    }

    @Test
    public void listMatchesBothOwnedNamesAndCodes() {
        openRecords();
    }

    @Test
    public void exactNameSearchShowsOnlySelectedRecord() {
        var pair = openRecords();
        page.search(pair.first().name());
        only(pair.first());
    }

    @Test
    public void missingNameSearchReturnsNoRecords() {
        openRecords();
        page.search("QA-NOT-FOUND-" + UUID.randomUUID());
        empty();
    }

    @Test
    public void clearingSearchRestoresBothRecordsWithCorrectCodes() {
        var pair = openRecords();
        page.search(pair.first().name());
        only(pair.first());
        page.search("");
        verify(pair.first());
        verify(pair.second());
    }
}
