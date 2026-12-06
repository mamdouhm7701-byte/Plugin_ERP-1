/* شرح الملف: يتأكد أن مراجعة البحث في البيانات الأساسية موجودة مرة واحدة في ملفاتها، وأن المخازن وجهات الصرف تراجعان كاستعراض دون بحث غير موجود، مع بقاء حالات البنوك مستقلة. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class BasicMasterFilterSuiteSelectionTest {
    private List<String> classes(String file) throws Exception {
        var result = new ArrayList<String>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests())
                for (var type : test.getXmlClasses()) result.add(type.getName());
        return result;
    }

    @Test
    public void basicFilterClassIsSelectedOncePerRelevantReview() throws Exception {
        String type = "Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterFilterValuesTest";
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/basic-data/basic-data-testng.xml",
                        "additional/internal/reviews/modules/inventory/list-data-depth-testng.xml",
                        "additional/internal/reviews/modules/basic-data/basic-master-filter-review-testng.xml"))
            Assert.assertEquals(Collections.frequency(classes(file), type), 1, file);
        Assert.assertEquals(
                classes(
                        "additional/internal/reviews/modules/basic-data/basic-master-filter-review-testng.xml"),
                List.of(type, "Plugin_ERP.Tests.LoginTest.BasicDataTest.BankListFilterValuesTest"));
    }

    @Test
    public void searchCasesExcludeScreensWithoutSearchAndKeepTheirRowsCovered() {
        var scenario = new Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterFilterValuesTest();
        Assert.assertEquals(scenario.screens().length, 6);
        Assert.assertEquals(scenario.displayOnlyScreens().length, 2);
        var actual = new HashSet<String>();
        for (Object[] row : scenario.screens()) Assert.assertTrue(actual.add(row[0].toString()));
        Assert.assertFalse(actual.contains("المخزن"));
        Assert.assertFalse(actual.contains("جهة الصرف"));
        Assert.assertFalse(actual.contains("البنك"));
        Assert.assertEquals(
                Arrays.stream(scenario.displayOnlyScreens())
                        .map(row -> row[0].toString())
                        .collect(java.util.stream.Collectors.toSet()),
                Set.of("المخزن", "جهة الصرف"));
    }
}
