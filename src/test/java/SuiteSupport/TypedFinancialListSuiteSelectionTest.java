/* شرح الملف: يتأكد أن مراجعة استعراض المصروفات والإيرادات تشغل حالاتها الست فقط، وتدخل مجموعة الحركات المالية مرة واحدة، دون إضافة وقت إلى التشغيل السريع أو تشغيل خطوات عامة مكررة. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class TypedFinancialListSuiteSelectionTest {
    private static final String TYPE = "FinancialMovementsTest.FinancialTypedListValuesTest";

    @Test
    public void typedListSelectsOnlyItsSixInvocations() throws Exception {
        var expected =
                Set.of(
                        "typedMovementShowsItsTypeAndLeavesAccountColumnEmpty",
                        "directMovementShowsItsAccountAndLeavesTypeColumnEmpty",
                        "taxableExpenseShowsCheckAndIndependentTaxAmounts",
                        "untaxableExpenseShowsCrossAndKeepsEnteredValue");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/typed-financial-list-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = entries(file).stream().filter(e -> TYPE.equals(e.getName())).toList();
            Assert.assertEquals(matches.size(), 1);
            var names =
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(names.size(), 4);
            Assert.assertEquals(Set.copyOf(names), expected);
        }
        Assert.assertEquals(
                new FinancialMovementsTest.FinancialTypedListValuesTest().movementKinds().length,
                2);
    }

    @Test
    public void typedListStaysExclusiveAndDoesNotExpandQuickSuites() throws Exception {
        Assert.assertFalse(BranchIsolationListener.independent(TYPE));
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(entries(file).stream().anyMatch(e -> TYPE.equals(e.getName())));
    }

    private List<XmlClass> entries(String file) throws Exception {
        var entries = new ArrayList<XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) entries.addAll(test.getXmlClasses());
        return entries;
    }
}
