/* شرح الملف: يراجع أن ملف إشعارات الخصم والتحويل يختار ست حالات فقط، وتدخل الحركات المالية مرة واحدة دون توسيع الحزم السريعة أو السماح بتوازٍ غير مثبت. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class OtherFinancialListSuiteSelectionTest {
    private static final String TYPE = "FinancialMovementsTest.OtherFinancialListValuesTest";

    @Test
    public void selectsOnlySixIndependentDiscountAndTransferInvocations() throws Exception {
        var expected =
                Set.of(
                        "discountListShowsItsOwnDealerDateAndValue",
                        "safeToBankTransferDisplaysBothPartiesInTheirOwnColumns",
                        "bankToBankTransferKeepsDifferentBanksInTheirOwnColumns",
                        "customerToSupplierTransferDisplaysBothDealersInTheirOwnColumns",
                        "supplierToCustomerTransferDisplaysBothDealersInTheirOwnColumns");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/finance/other-financial-list-review-testng.xml",
                        "additional/internal/reviews/modules/finance/financial-movements-testng.xml")) {
            var matches = entries(file).stream().filter(c -> c.getName().equals(TYPE)).toList();
            Assert.assertEquals(matches.size(), 1);
            var names =
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(names.size(), 5);
            Assert.assertEquals(Set.copyOf(names), expected);
        }
        Assert.assertEquals(
                new FinancialMovementsTest.OtherFinancialListValuesTest().dealerKinds().length, 2);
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
