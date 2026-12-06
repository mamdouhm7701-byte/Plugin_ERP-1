/* شرح الملف: يراجع اختيار ست حالات بحث المخازن في الملف المستقل والمخازن فقط، دون تكرار الحالات الموروثة أو زيادة التشغيل السريع أو التوازي غير المثبت. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class WarehouseCodeFilterSuiteSelectionTest {
    private static final String TYPE = "StoreTest.StoreCodeFilterValuesTest";

    @Test
    public void selectsOnlyThreeMethodsForTwoKinds() throws Exception {
        var expected =
                Set.of(
                        "matchingCodeShowsOnlyItsDocumentAndCorrectVisibleValues",
                        "missingCodeClearsThePreviouslyDisplayedDocument",
                        "clearingCodeRestoresBothOwnedDocumentsAndTheirValues");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/inventory/warehouse-code-filter-review-testng.xml",
                        "additional/internal/reviews/modules/inventory/store-testng.xml")) {
            var found = entries(file).stream().filter(c -> c.getName().equals(TYPE)).toList();
            Assert.assertEquals(found.size(), 1);
            var actual =
                    found.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(actual.size(), 3);
            Assert.assertEquals(Set.copyOf(actual), expected);
        }
        Assert.assertEquals(new StoreTest.StoreCodeFilterValuesTest().searchableKinds().length, 2);
    }

    @Test
    public void keepsSharedImmutableSourcesExclusiveAndOutOfQuickSuites() throws Exception {
        Assert.assertFalse(BranchIsolationListener.independent(TYPE));
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(entries(file).stream().anyMatch(c -> c.getName().equals(TYPE)));
    }

    private List<XmlClass> entries(String file) throws Exception {
        var out = new ArrayList<XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) out.addAll(test.getXmlClasses());
        return out;
    }
}
