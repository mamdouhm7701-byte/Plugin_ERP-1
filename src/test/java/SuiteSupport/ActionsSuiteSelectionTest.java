/* شرح الملف: يتأكد أن مراجعة الإجراءات تختار حالتي البحث وحالة النسخ فقط، وأن بحث الإجراءات لا يضاف للتشغيل السريع أو يعمل متوازيًا دون إثبات العزل. */
package SuiteSupport;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

import java.util.*;

public final class ActionsSuiteSelectionTest {
    private static final String SEARCH = "Invoice.ActionsSearchCoverageTest";

    @Test
    public void selectsOnlyTheTwoIndependentSearchCases() throws Exception {
        var expected =
                Set.of(
                        "codeSearchReturnsOnlyOwnedInvoiceWithCorrectTypeDateAndPayment",
                        "missingCodeClearsThePreviouslyDisplayedInvoice");
        for (String file :
                List.of("sales-actions-review-testng.xml", "coverage-expansion-testng.xml")) {
            var matches = entries(file).stream().filter(c -> SEARCH.equals(c.getName())).toList();
            Assert.assertEquals(matches.size(), 1);
            var methods =
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(methods.size(), 2);
            Assert.assertEquals(Set.copyOf(methods), expected);
        }
        var copy =
                entries("sales-actions-review-testng.xml").stream()
                        .filter(c -> c.getName().equals("Invoice.ActionsCoverageTest"))
                        .toList();
        Assert.assertEquals(copy.size(), 1);
        Assert.assertEquals(
                copy.getFirst().getIncludedMethods().stream()
                        .map(org.testng.xml.XmlInclude::getName)
                        .toList(),
                List.of("copiesOwnedInvoiceIntoUnsavedFormWithoutChangingSource"));
    }

    @Test
    public void keepsSearchCasesExclusiveWithoutExpandingQuickSuites() throws Exception {
        Assert.assertFalse(BranchIsolationListener.independent(SEARCH));
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(entries(file).stream().anyMatch(c -> c.getName().equals(SEARCH)));
    }

    private List<XmlClass> entries(String file) throws Exception {
        var result = new ArrayList<XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) result.addAll(test.getXmlClasses());
        return result;
    }
}
