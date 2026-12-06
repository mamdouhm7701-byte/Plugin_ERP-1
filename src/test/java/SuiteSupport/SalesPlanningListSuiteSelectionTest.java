/* شرح الملف: يتأكد أن مراجعة عرض السعر وأمر البيع تختار حالتي الاستعراض فقط في المبيعات والملف المستقل، وتبقى خارج التشغيل السريع والتوازي غير المثبت. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class SalesPlanningListSuiteSelectionTest {
    private static final String TYPE = "Invoice.SalesPlanningListValuesTest";

    @Test
    public void selectsOnlyTheTwoPlanningDocumentRows() throws Exception {
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/sales/sales-planning-list-review-testng.xml",
                        "additional/internal/reviews/modules/sales/sales-testng.xml")) {
            var found = entries(file).stream().filter(c -> c.getName().equals(TYPE)).toList();
            Assert.assertEquals(found.size(), 1);
            Assert.assertEquals(
                    found.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of("savedPlanningDocumentMatchesItsVisibleRowWithoutStockOrCustomerDebt"));
        }
        Assert.assertEquals(new Invoice.SalesPlanningListValuesTest().documentKinds().length, 2);
    }

    @Test
    public void staysExclusiveWithoutExpandingQuickSuites() throws Exception {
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
