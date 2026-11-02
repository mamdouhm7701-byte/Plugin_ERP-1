/* شرح الملف: يتأكد من اختيار حالات مجموعات الحسابات وشجرة الحسابات وجدول الحسابات مرة واحدة في ملفات المراجعة المناسبة، ويفصل مراجعة البيانات والبحث عن حالات الحفظ والحذف. */
package SuiteSupport;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

import java.nio.file.Path;
import java.util.*;

public final class AccountGroupSuiteSelectionTest {
    private static List<String> classes(String file) throws Exception {
        var result = new ArrayList<String>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests())
                for (var type : test.getXmlClasses()) result.add(type.getName());
        return result;
    }

    @Test
    public void standaloneReviewKeepsLifecycleListAndFiltersSeparate() throws Exception {
        Assert.assertEquals(
                classes("account-group-review-testng.xml"),
                List.of(
                        "CoverageTest.AccountGroupsCoverageTest",
                        "CoverageTest.AccountGroupListValuesTest",
                        "CoverageTest.AccountGroupFilterValuesTest"));
        var entry =
                XmlSuiteCatalog.load(Path.of("")).stream()
                        .filter(e -> e.path().equals("account-group-review-testng.xml"))
                        .findFirst()
                        .orElseThrow();
        Assert.assertTrue(entry.description().contains("البحث"));
        Assert.assertTrue(entry.description().contains("الحذف"));
    }

    @Test
    public void accountFiltersAreSelectedOnceInEachRelevantReview() throws Exception {
        for (String file : List.of("general-accounting-testng.xml", "list-data-depth-testng.xml"))
            Assert.assertEquals(
                    Collections.frequency(
                            classes(file), "CoverageTest.AccountGroupFilterValuesTest"),
                    1,
                    file);
    }

    @Test
    public void treeReviewKeepsTenDataAndSearchCasesOutOfCrud() throws Exception {
        Assert.assertEquals(
                classes("account-tree-review-testng.xml"),
                List.of("CoverageTest.AccountTreeValuesTest"));
        for (String file : List.of("general-accounting-testng.xml", "list-data-depth-testng.xml"))
            Assert.assertEquals(
                    Collections.frequency(classes(file), "CoverageTest.AccountTreeValuesTest"),
                    1,
                    file);
        long methods =
                Arrays.stream(CoverageTest.AccountTreeValuesTest.class.getDeclaredMethods())
                        .filter(method -> method.isAnnotationPresent(Test.class))
                        .count();
        Assert.assertEquals(methods, 5L);
        Assert.assertEquals(
                Plugin_ERP.System_Modules.Login.GenralAccountant.AccountTreePage.Kind.values()
                        .length,
                2);
    }

    @Test
    public void tableReviewSelectsOnlyItsIndependentDataAndFilterClass() throws Exception {
        Assert.assertEquals(
                classes("account-table-review-testng.xml"),
                List.of("CoverageTest.AccountTableValuesTest"));
        for (String file : List.of("general-accounting-testng.xml", "list-data-depth-testng.xml"))
            Assert.assertEquals(
                    Collections.frequency(classes(file), "CoverageTest.AccountTableValuesTest"),
                    1,
                    file);
        long methods =
                Arrays.stream(CoverageTest.AccountTableValuesTest.class.getDeclaredMethods())
                        .filter(method -> method.isAnnotationPresent(Test.class))
                        .count();
        Assert.assertEquals(methods, 5L);
        Assert.assertTrue(
                XmlSuiteCatalog.load(Path.of("")).stream()
                        .anyMatch(
                                entry ->
                                        entry.path().equals("account-table-review-testng.xml")
                                                && entry.description().contains("الرصيد")));
    }
}
