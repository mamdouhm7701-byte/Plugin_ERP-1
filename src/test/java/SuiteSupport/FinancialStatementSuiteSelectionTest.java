/* شرح الملف: يتأكد أن مراجعات القوائم المالية الأربع تظهر مرة واحدة في ملفها وفي المبيعات، وتظل متتابعة لأن بياناتها مرحلة وثابتة داخل المجموعة. لا يكررها في ملفات التشغيل السريعة. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class FinancialStatementSuiteSelectionTest {
    private List<String> classes(String file) throws Exception {
        var result = new ArrayList<String>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests())
                for (var entry : test.getXmlClasses()) result.add(entry.getName());
        return result;
    }

    @Test
    public void statementReviewIsSelectedOnceAndNotPromotedToParallelOrQuickSuites()
            throws Exception {
        String type = "Invoice.FinancialStatementReportContentTest";
        Assert.assertEquals(
                classes(
                        "additional/internal/reviews/modules/sales/financial-statement-review-testng.xml"),
                List.of(type));
        Assert.assertEquals(
                Collections.frequency(
                        classes("additional/internal/reviews/modules/sales/sales-testng.xml"),
                        type),
                1);
        Assert.assertFalse(
                BranchIsolationListener.independent(type),
                "المراجعات المالية التي تربط حسابات الفرع تظل حصرية");
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(classes(file).contains(type));
    }

    @Test
    public void reportCasesStayIndependentWithBothBalanceLayouts() {
        long count =
                Arrays.stream(
                                Invoice.FinancialStatementReportContentTest.class
                                        .getDeclaredMethods())
                        .filter(method -> method.isAnnotationPresent(Test.class))
                        .count();
        Assert.assertEquals(count, 3L);
        Assert.assertEquals(
                new Invoice.FinancialStatementReportContentTest().balanceLayouts().length, 2);
    }
}
