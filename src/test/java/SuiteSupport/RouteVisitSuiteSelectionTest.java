/* شرح الملف: يثبت اختيار حالات بيانات خطوط السير السبع مع الفلاتر الأربعة كثلاث عشرة نتيجة مستقلة، وبقاء حالة الإنشاء القديمة وعدم زيادة التشغيل السريع أو السماح بتوازٍ غير مؤهل. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class RouteVisitSuiteSelectionTest {
    private static final String TYPE = "DealerModelTest.RouteVisitListValuesTest";

    @Test
    public void selectsOnlyTheIndependentRouteReportMethod() throws Exception {
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/dealers/route-report-content-review-testng.xml",
                        "additional/internal/reviews/modules/dealers/dealer-model-testng.xml")) {
            var found =
                    entries(file).stream()
                            .filter(
                                    c ->
                                            c.getName()
                                                    .equals(
                                                            "DealerModelTest.RouteReportContentTest"))
                            .toList();
            Assert.assertEquals(found.size(), 1);
            Assert.assertEquals(
                    found.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of("filteredReportMatchesBothVisitDatesAndZeroMovementAmounts"));
        }
        Assert.assertEquals(new DealerModelTest.RouteReportContentTest().filterKinds().length, 2);
        Assert.assertFalse(
                BranchIsolationListener.independent("DealerModelTest.RouteReportContentTest"));
    }

    @Test
    public void selectsOnlyTheThirteenRouteDataAndFilterInvocations() throws Exception {
        var expected =
                Set.of(
                        "conflictingCustomerAndReferenceFiltersExcludeBothRoutes",
                        "groupedRouteShowsItsOwnTitleAndBothVisitDates",
                        "expandedVisitsShowExactCustomerStatusCodesAndEnteredDates",
                        "matchingTitleShowsOnlyTheRequestedRouteWithCorrectDates",
                        "missingTitleClearsThePreviouslyDisplayedRoute",
                        "clearingTitleRestoresBothOwnedRoutes",
                        "matchingReferenceFilterKeepsOnlyItsOwnedRoute",
                        "differentAgentExcludesThePreviouslyMatchedRoute");
        for (String file :
                List.of(
                        "additional/internal/reviews/modules/dealers/route-visit-data-review-testng.xml",
                        "additional/internal/reviews/modules/dealers/dealer-model-testng.xml")) {
            var selected = entries(file).stream().filter(c -> c.getName().equals(TYPE)).toList();
            Assert.assertEquals(selected.size(), 1);
            var methods =
                    selected.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList();
            Assert.assertEquals(methods.size(), 8);
            Assert.assertEquals(Set.copyOf(methods), expected);
        }
        Assert.assertEquals(new DealerModelTest.RouteVisitListValuesTest().filters().length, 4);
        Assert.assertEquals(
                new DealerModelTest.RouteVisitListValuesTest().conflictingFilters().length, 3);
        Assert.assertEquals(
                entries("additional/internal/reviews/modules/dealers/dealer-model-testng.xml")
                        .stream()
                        .filter(c -> c.getName().equals("DealerModelTest.RoutLineTest"))
                        .count(),
                1L);
    }

    @Test
    public void remainsExclusiveWithoutExpandingQuickSuites() throws Exception {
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
