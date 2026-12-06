/* شرح الملف: يثبت اختيار حالتي كشف الأستاذ بالرئيسي فقط مرة واحدة في المبيعات وملف المراجعة، دون توسيع الحزم السريعة أو توازٍ غير مثبت. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class MainLedgerReportSuiteSelectionTest {
    private static final String TYPE = "Invoice.MainLedgerReportContentTest";

    @Test
    public void selectsBothMainLedgerViewsOnce() throws Exception {
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/accounting/main-ledger-report-review-testng.xml",
                        "additional/internal/reviews/modules/sales/sales-testng.xml")) {
            var matches = entries(file).stream().filter(c -> c.getName().equals(TYPE)).toList();
            Assert.assertEquals(matches.size(), 1);
            Assert.assertEquals(
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of(
                            "detailedMainLedgerShowsPostedChildAndIndependentBalance",
                            "totalMainLedgerShowsPostedChildAndIndependentBalance"));
        }
    }

    @Test
    public void staysExclusiveAndKeepsQuickSuiteSelectionsUnchanged() throws Exception {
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
