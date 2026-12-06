/* شرح الملف: يتحقق أن مراجعة مسودة الجرد تختار حالتي الاستعراض والتفاصيل فقط، وتبقى في الريجريشن دون تكرار الحالات العامة أو زيادة التشغيل السريع. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class StocktakingDraftSuiteSelectionTest {
    private static final String TYPE = "StoreTest.StocktakingDraftListValuesTest";

    @Test
    public void selectsOnlyTheTwoDraftDataCases() throws Exception {
        var expected =
                Set.of(
                        "draftRowShowsItsCodeDateStoreAndNewStatusWithoutChangingStock",
                        "reopenedDraftRetainsFractionalActualQuantityAndNotesWithoutChangingStock");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/inventory/stocktaking-draft-review-testng.xml",
                        "additional/internal/reviews/modules/settings/coverage-expansion-testng.xml")) {
            var found = entries(file).stream().filter(c -> c.getName().equals(TYPE)).toList();
            Assert.assertEquals(found.size(), 1);
            var methods =
                    found.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(methods.size(), 2);
            Assert.assertEquals(Set.copyOf(methods), expected);
        }
    }

    @Test
    public void keepsDraftReviewExclusiveAndOutOfQuickSuites() throws Exception {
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
