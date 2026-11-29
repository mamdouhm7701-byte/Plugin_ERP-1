/* شرح الملف: ست مراجعات مستقلة لقوائم البيانات الخاصة بالأنشطة: اسم وكود سجلين، البحث عن واحد، البحث دون نتائج، ومسح البحث وترتيب الكود تصاعديًا وتنازليًا. يقرأ الأعمدة التي تظهر للمستخدم ولا يكتفي بفتح الشاشة. */
package CoverageTest;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Util.DisplayedTableRow;
import Plugin_ERP.Util.SearchInput;

import TestSupport.BasicDataFixtures;
import TestSupport.BasicDataScenarioTest;

import org.openqa.selenium.By;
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
    private final Set<BasicDataFixtures.Record> openedRecords = new LinkedHashSet<>();
    private String query;

    private Pair openRecords() {
        var pair =
                new Pair(
                        basicData()
                                .readOnlyMasters()
                                .fixture("list-one", endpoint(), this::fixtureValues),
                        basicData()
                                .readOnlyMasters()
                                .fixture("list-two", endpoint(), this::fixtureValues));
        openedRecords.add(pair.first());
        openedRecords.add(pair.second());
        page = new ScreenPage(driver);
        page.open(route(), title());
        verify(pair.first());
        verify(pair.second());
        return pair;
    }

    @org.testng.annotations.AfterMethod(alwaysRun = true)
    public void verifySharedMasterDataset() {
        if (!openedRecords.isEmpty()) basicData().readOnlyMasters().verify();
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

    private void search(String value) {
        query = value;
        SearchInput.submit(
                driver,
                By.cssSelector("input[placeholder='بحث ....'],input[placeholder='بحث ...']"),
                value);
        page.settled();
    }

    private void only(BasicDataFixtures.Record record) {
        String code = basicData().read(record).get("code").toString();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(25))
                    .withMessage("نتيجة البحث لا تخص السجل المختار وحده")
                    .until(
                            d -> {
                                var rows = DisplayedTableRow.visibleRows(d, nameHeading());
                                return rows != null
                                        && DisplayedTableRow.codesMatch(rows, List.of(code));
                            });
        } catch (org.openqa.selenium.TimeoutException failure) {
            throw searchFailure(failure);
        }
        verify(record);
    }

    private void empty() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(25))
                    .withMessage("بقيت سجلات ظاهرة رغم البحث غير المطابق")
                    .until(
                            d -> {
                                var rows = DisplayedTableRow.visibleRows(d, nameHeading());
                                return rows != null && rows.isEmpty();
                            });
        } catch (org.openqa.selenium.TimeoutException failure) {
            throw searchFailure(failure);
        }
    }

    private AssertionError searchFailure(org.openqa.selenium.TimeoutException failure) {
        Map<String, Object> state;
        try {
            state = TestSupport.MasterSearchFailureEvidence.capture(driver, nameHeading());
        } catch (RuntimeException evidenceFailure) {
            failure.addSuppressed(evidenceFailure);
            return new AssertionError(
                    "تعذر إرفاق حالة البحث؛ خطأ الانتظار الأصلي محفوظ للمراجعة", failure);
        }
        io.qameta.allure.Allure.addAttachment(
                "Search input and table state",
                "application/json",
                org.json.simple.JSONValue.toJSONString(state),
                ".json");
        if (TestSupport.MasterSearchFailureEvidence.filterReachedIdleTable(state, query))
            return new AssertionError(
                    "ACTIVITY_MASTER_SEARCH_FILTER_IGNORED: exact native query reached idle table"
                            + " but visible rows did not match expected search",
                    failure);
        return new AssertionError(
                "لم تطابق نتائج البحث المطلوب؛ حالة الحقل والجدول محفوظة للمراجعة", failure);
    }

    @Test
    public void listMatchesBothOwnedNamesAndCodes() {
        openRecords();
    }

    @Test
    public void exactNameSearchShowsOnlySelectedRecord() {
        var pair = openRecords();
        search(pair.first().name());
        only(pair.first());
    }

    @Test
    public void missingNameSearchReturnsNoRecords() {
        openRecords();
        search("QA-NOT-FOUND-" + UUID.randomUUID());
        empty();
    }

    @Test
    public void clearingSearchRestoresBothRecordsWithCorrectCodes() {
        var pair = openRecords();
        search(pair.first().name());
        only(pair.first());
        search("");
        verify(pair.first());
        verify(pair.second());
    }

    private void verifyCodeOrder(boolean ascending) {
        var expected =
                new ArrayList<>(
                        openedRecords.stream()
                                .map(record -> basicData().read(record).get("code").toString())
                                .toList());
        expected.sort(java.util.Comparator.comparing(java.math.BigDecimal::new));
        if (!ascending) Collections.reverse(expected);
        page.sortColumn("الكود", ascending);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(25))
                    .withMessage("ترتيب أكواد سجلات التجربة لا يطابق اتجاه العمود")
                    .until(
                            d -> {
                                var rows = DisplayedTableRow.visibleRows(d, nameHeading());
                                return rows != null
                                        && rows.stream()
                                                .map(row -> row.get("الكود"))
                                                .filter(expected::contains)
                                                .toList()
                                                .equals(expected);
                            });
        } catch (org.openqa.selenium.TimeoutException failure) {
            var state =
                    TestSupport.MasterSortFailureEvidence.withOwnedCodeScope(
                            TestSupport.MasterSortFailureEvidence.capture(
                                    driver, nameHeading(), expected, ascending));
            io.qameta.allure.Allure.addAttachment(
                    "Native sort direction and owned codes",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(state),
                    ".json");
            if (TestSupport.MasterSortFailureEvidence.indicatesIgnoredOrder(state))
                throw new AssertionError(
                        "ACTIVITY_MASTER_SORT_ORDER_IGNORED: native column indicates requested"
                                + " direction but same complete owned code set has different order",
                        failure);
            throw failure;
        }
        for (var record : openedRecords) verify(record);
    }

    @Test
    public void ascendingCodeSortKeepsBothRecordsAndTheirCorrectColumns() {
        openRecords();
        verifyCodeOrder(false);
        verifyCodeOrder(true);
    }

    @Test
    public void descendingCodeSortKeepsBothRecordsAndTheirCorrectColumns() {
        openRecords();
        verifyCodeOrder(true);
        verifyCodeOrder(false);
    }
}
