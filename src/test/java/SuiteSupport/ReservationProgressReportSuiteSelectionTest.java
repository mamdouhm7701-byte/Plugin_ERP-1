/* شرح الملف: يثبت اختيار حالات تقرير الحجوزات الثلاث فقط، مع ثبات الحزم السريعة والعزل. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.XmlClass;
import org.testng.xml.internal.Parser;

public final class ReservationProgressReportSuiteSelectionTest {
    private static final String TYPE = "Invoice.ReservationProgressReportContentTest";
    private static final String DELIVERY = "Invoice.ConcreteReservationDeliveryTest";

    @Test
    public void deliveryTrackingHasElevenUniqueManualCasesAndNoLegacyReport() throws Exception {
        var screen = entries("suites/business/concrete/concrete-reservation-delivery-testng.xml");
        Assert.assertEquals(screen.size(), 1);
        Assert.assertEquals(screen.getFirst().getName(), DELIVERY);
        var methods = BusinessLevelContracts.methods(screen.getFirst());
        Assert.assertEquals(methods.size(), 11);
        var ids = new TreeSet<String>();
        for (var method : methods) {
            var test = Class.forName(DELIVERY).getMethod(method).getAnnotation(Test.class);
            Assert.assertTrue(ids.add(test.description()), method);
        }
        Assert.assertEquals(
                ids,
                Set.of(
                        "CR-8630-01",
                        "CR-8630-02",
                        "CR-8630-03",
                        "CR-8630-04",
                        "CR-8630-05",
                        "CR-8630-06",
                        "CR-8630-07",
                        "CR-8630-08",
                        "CR-8630-09",
                        "CR-8630-10",
                        "CR-8630-11"));
        for (var path :
                List.of("suites/business/concrete/all-testng.xml", "regression-testng.xml")) {
            var matching =
                    entries(path).stream().filter(c -> c.getName().equals(DELIVERY)).toList();
            Assert.assertEquals(matching.size(), 1, path);
            Assert.assertEquals(
                    new TreeSet<>(BusinessLevelContracts.methods(matching.getFirst())),
                    new TreeSet<>(methods),
                    path);
        }
        Assert.assertFalse(BranchIsolationListener.independent(DELIVERY));
    }

    @Test
    public void filterReviewSelectsOnlyTheFourAdditionalReservations() throws Exception {
        var review =
                entries("suites/business/concrete/reviews/reservation-filters-8630-testng.xml");
        Assert.assertEquals(review.size(), 1);
        var selected = review.getFirst();
        Assert.assertEquals(selected.getName(), DELIVERY);
        var ids = new ArrayList<String>();
        for (String method : BusinessLevelContracts.methods(selected)) {
            ids.add(
                    Class.forName(DELIVERY)
                            .getMethod(method)
                            .getAnnotation(Test.class)
                            .description());
        }
        Collections.sort(ids);
        Assert.assertEquals(ids, List.of("CR-8630-08", "CR-8630-09", "CR-8630-10", "CR-8630-11"));
    }

    @Test
    public void selectsThreeReservationDeliveryStateMethodsOnce() throws Exception {
        for (String file :
                List.of(
                        "additional/internal/reviews/business/concrete/reservation-progress-report-review-testng.xml")) {
            var matches = entries(file).stream().filter(c -> c.getName().equals(TYPE)).toList();
            Assert.assertEquals(matches.size(), 1);
            Assert.assertEquals(
                    matches.getFirst().getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of(
                            "unexecutedReservationShowsOriginalTwoAndRemainingTwoWithZeroDelivered",
                            "partiallyDeliveredReservationShowsOneDeliveredAndOneRemaining",
                            "fullyDeliveredReservationShowsTwoDeliveredAndZeroRemaining"));
        }
    }

    @Test
    public void staysExclusiveAndKeepsQuickSuiteSelectionsUnchanged() throws Exception {
        Assert.assertFalse(BranchIsolationListener.independent(TYPE));
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertFalse(entries(file).stream().anyMatch(c -> c.getName().equals(TYPE)));
    }

    @Test
    public void businessSelectionRequiresConcreteNetAndKeepsQuickLevelsUnchanged() {
        for (var activity : Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.values())
            for (var tax : Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.values()) {
                var request =
                        new Plugin_ERP.BranchProfiles.BusinessRunRequest(
                                activity,
                                Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,
                                tax,
                                Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.PERIODIC,
                                false);
                boolean applicable =
                        activity == Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.CONCRETE
                                && tax
                                        == Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy
                                                .NET_BASED;
                Assert.assertEquals(
                        BusinessRunSuites.businessContracts(request).stream()
                                .anyMatch(c -> c.getName().equals(TYPE)),
                        applicable);
                Assert.assertEquals(
                        BusinessRunSuites.businessContracts(request).stream()
                                .anyMatch(c -> c.getName().equals(DELIVERY)),
                        applicable);
                for (String quick : List.of("Smoke", "Sanity", "E2E"))
                    Assert.assertFalse(
                            BusinessLevelContracts.missing(request, quick, List.of()).stream()
                                    .anyMatch(c -> c.getName().equals(DELIVERY)),
                            quick);
                for (String level : List.of("Smoke", "Sanity", "E2E"))
                    Assert.assertFalse(
                            BusinessLevelContracts.missing(request, level, List.of()).stream()
                                    .anyMatch(c -> c.getName().equals(TYPE)),
                            level);
            }
    }

    private List<XmlClass> entries(String file) throws Exception {
        var out = new ArrayList<XmlClass>();
        for (var suite : new Parser("src/test/resources/" + file).parseToList())
            for (var test : suite.getTests()) out.addAll(test.getXmlClasses());
        return out;
    }
}
