/* شرح الملف: يراجع ترتيب أسماء التعريفات تصاعديًا وتنازليًا وحجم الصفحة والانتقال للصفحة التالية في الشاشات التسع. يقارن أسماء سجلات التجربة كلها دون فقد أو تكرار بين الصفحات. */
package HumanResourcesTest;

import Plugin_ERP.System_Modules.HumanResources.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.*;

public final class HrMasterTableTest extends HrCaseTest {
    @DataProvider
    public Object[][] screens() {
        return Arrays.stream(HrMasterScreen.values())
                .map(s -> new Object[] {s})
                .toArray(Object[][]::new);
    }

    @DataProvider
    public Object[][] nameSortScreens() {
        return Arrays.stream(HrMasterScreen.values())
                .filter(s -> s != HrMasterScreen.SALARY_ITEMS)
                .map(s -> new Object[] {s})
                .toArray(Object[][]::new);
    }

    private List<HrTestData.Record> records(HrMasterScreen screen, int count) throws Exception {
        var records = new ArrayList<HrTestData.Record>();
        for (int i = 0; i < count; i++)
            records.add(
                    data.master(
                            screen,
                            screen == HrMasterScreen.SALARY_ITEMS
                                    ? Map.of("itemType", "earning", "nature", "value")
                                    : Map.of()));
        return records;
    }

    private HrTablePage open(HrMasterScreen screen, int count) {
        new HrMasterPage(driver).open(screen);
        var page = new HrTablePage(driver);
        page.search(data.name("definition-"));
        page.awaitRowCount(count);
        return page;
    }

    private void order(HrMasterScreen screen, boolean descending) throws Exception {
        var records = records(screen, 2);
        var page = open(screen, 2);
        String column = page.label("name");
        page.sort(column);
        if (descending) page.sort(column);
        var expected =
                records.stream()
                        .map(HrTestData.Record::name)
                        .sorted(descending ? Comparator.reverseOrder() : Comparator.naturalOrder())
                        .toList();
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(10))
                .withMessage("ترتيب أسماء التعريفات غير صحيح")
                .until(d -> page.rows().stream().map(r -> r.get(column)).toList().equals(expected));
    }

    @Test(dataProvider = "nameSortScreens")
    public void sortsDefinitionNamesAscending(HrMasterScreen screen) throws Exception {
        order(screen, false);
    }

    @Test(dataProvider = "nameSortScreens")
    public void sortsDefinitionNamesDescending(HrMasterScreen screen) throws Exception {
        order(screen, true);
    }

    private void orderSalaryCodes(boolean descending) throws Exception {
        var records = records(HrMasterScreen.SALARY_ITEMS, 2);
        var page = open(HrMasterScreen.SALARY_ITEMS, 2);
        String column = page.label("code");
        page.sort(column);
        if (descending) page.sort(column);
        var expected =
                records.stream()
                        .map(r -> new java.math.BigInteger(r.code()))
                        .sorted(descending ? Comparator.reverseOrder() : Comparator.naturalOrder())
                        .toList();
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(10))
                .withMessage("أكواد بنود الراتب لم تظهر بالترتيب المطلوب")
                .until(
                        d ->
                                page.rows().stream()
                                        .map(r -> new java.math.BigInteger(r.get(column)))
                                        .toList()
                                        .equals(expected));
    }

    @Test
    public void sortsSalaryItemCodesAscending() throws Exception {
        orderSalaryCodes(false);
    }

    @Test
    public void sortsSalaryItemCodesDescending() throws Exception {
        orderSalaryCodes(true);
    }

    @Test(dataProvider = "screens")
    public void pageSizeLimitsVisibleDefinitions(HrMasterScreen screen) throws Exception {
        records(screen, 16);
        var page = open(screen, 16);
        page.pageSize("15");
        Assert.assertEquals(page.awaitRowCount(15).size(), 15);
    }

    @Test(dataProvider = "screens")
    public void nextPageContainsRemainingDefinitionsWithoutDuplicates(HrMasterScreen screen)
            throws Exception {
        var records = records(screen, 16);
        var page = open(screen, 16);
        page.pageSize("15");
        String column = page.label("name");
        var first = page.awaitRowCount(15).stream().map(r -> r.get(column)).toList();
        page.page(2);
        var second = page.awaitRowCount(1).stream().map(r -> r.get(column)).toList();
        var actual = new ArrayList<>(first);
        actual.addAll(second);
        Assert.assertEquals(new HashSet<>(actual).size(), 16, "تكررت سجلات بين صفحتي الاستعراض");
        Assert.assertEquals(
                new HashSet<>(actual),
                new HashSet<>(records.stream().map(HrTestData.Record::name).toList()),
                "أحد سجلات التجربة فقد بين صفحات الاستعراض");
    }
}
