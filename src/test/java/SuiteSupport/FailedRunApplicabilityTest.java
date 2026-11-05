/* شرح الملف: يثبت أن إعادة الفاشل تحترم النشاط والضريبة والخصم، وتحفظ دليل الحالات غير المناسبة دون اعتبارها نجاحًا أو مسح سجلها الأصلي. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public class FailedRunApplicabilityTest {
    private static final String TYPE = "Invoice.ReservationProgressReportContentTest";
    private static final Set<String> CONCRETE =
            Set.of(
                    TYPE + "#unexecutedReservationShowsOriginalTwoAndRemainingTwoWithZeroDelivered",
                    TYPE + "#partiallyDeliveredReservationShowsOneDeliveredAndOneRemaining",
                    TYPE + "#fullyDeliveredReservationShowsTwoDeliveredAndZeroRemaining");
    private static final String COMMON = FailedRunReplayTest.Probe.class.getName() + "#actualCase";

    private BusinessRunRequest request(
            ActivityType activity, TaxPolicy tax, DiscountLevel discount) {
        return new BusinessRunRequest(activity, discount, tax, StocktakingMethod.PERIODIC, false);
    }

    @Test
    public void publicReplayKeepsCommonCasesAndReportsAllConcreteMethodsAsOutOfScope()
            throws Exception {
        var methods = new TreeSet<>(CONCRETE);
        methods.add(COMMON);
        Path folder = Files.createTempDirectory("replay-public-scope-");
        var retained =
                FailedRunApplicability.retain(
                        request(
                                ActivityType.PUBLIC,
                                TaxPolicy.NET_BASED,
                                DiscountLevel.TRANSACTION),
                        methods,
                        folder,
                        1);
        Assert.assertEquals(retained, Set.of(COMMON));
        Assert.assertEquals(methods.size(), 4, "The saved source selection must remain intact");
        var proof = new JSONObject(Files.readString(folder.resolve("rerun-applicability-1.json")));
        Assert.assertFalse(proof.getBoolean("countsAsPassed"));
        Assert.assertTrue(proof.getBoolean("originalFailureContextPreserved"));
        Assert.assertEquals(proof.getJSONArray("requested").length(), 4);
        var omitted = proof.getJSONArray("notApplicable").getJSONObject(0);
        Assert.assertEquals(omitted.getString("class"), TYPE);
        Assert.assertEquals(
                new HashSet<>(omitted.getJSONArray("methods").toList()),
                CONCRETE.stream()
                        .map(s -> s.substring(s.indexOf('#') + 1))
                        .collect(java.util.stream.Collectors.toSet()));
        Assert.assertFalse(omitted.getBoolean("countsAsPassed"));
    }

    @Test
    public void concreteReplayRetainsAllThreeMethodsUnderTheirRequiredPolicy() throws Exception {
        var retained =
                FailedRunApplicability.retain(
                        request(
                                ActivityType.CONCRETE,
                                TaxPolicy.NET_BASED,
                                DiscountLevel.TRANSACTION),
                        CONCRETE,
                        Files.createTempDirectory("replay-concrete-scope-"),
                        1);
        Assert.assertEquals(retained, CONCRETE);
        Assert.assertTrue(
                FailedRunApplicability.retain(
                                request(
                                        ActivityType.CONCRETE,
                                        TaxPolicy.ITEM_BASED,
                                        DiscountLevel.TRANSACTION),
                                CONCRETE,
                                Files.createTempDirectory("replay-concrete-tax-scope-"),
                                1)
                        .isEmpty());
    }

    @Test
    public void draftCatalogueRulesMatchTheirExplicitTaxAndDiscountRequirements() {
        var rules = SuiteOrganization.catalog(Path.of("")).getJSONObject("rules");
        for (var activity : ActivityType.values())
            for (var tax : TaxPolicy.values())
                for (var discount : DiscountLevel.values())
                    for (String type :
                            List.of(
                                    "Invoice.SalesNetBasedDraftTest",
                                    "Purches.PurchaseNetBasedDraftTest"))
                        Assert.assertEquals(
                                SuiteOrganization.applicable(
                                        rules.getJSONObject(type),
                                        request(activity, tax, discount)),
                                tax == TaxPolicy.NET_BASED && discount == DiscountLevel.TRANSACTION,
                                type);
        Assert.assertFalse(
                SuiteOrganization.applicable(
                        rules.getJSONObject("Purches.PurchaseNetBasedDraftTest"), null));
    }

    @Test
    public void replayRoundPlannerAppliesApplicabilityBeforeAnyBranchPreparation()
            throws Exception {
        String key = "ScopeTenant.Username";
        String previous = System.getProperty(key);
        String passwordKey = "ScopeTenant.Password";
        String previousPassword = System.getProperty(passwordKey);
        try {
            System.setProperty(key, "scope-user");
            System.setProperty(passwordKey, "synthetic-scope-password");
            var selection =
                    new JSONObject()
                            .put("environment", "Cloud")
                            .put("tenant", "ScopeTenant")
                            .put("url", "https://example.invalid")
                            .put("userHash", FailedRunStore.userHash("scope-user"))
                            .put("activity", "PUBLIC")
                            .put("tax", "NET_BASED")
                            .put("discount", "TRANSACTION")
                            .put("stocktaking", "PERIODIC")
                            .put("additionalTax", false)
                            .put("level", "Regression")
                            .put("execution", "LocalHeadless")
                            .put("workers", 3)
                            .put("resourceProtection", false);
            var methods = new TreeSet<>(CONCRETE);
            methods.add(COMMON);
            var context =
                    new JSONObject().put("selection", selection).put("failedMethods", methods);
            var listener = new FailedRunMatrixListener(List.of(context), Set.of());
            var rounds = listener.planRounds(Files.createTempDirectory("replay-round-scope-"));
            Assert.assertEquals(rounds.size(), 1);
            Assert.assertEquals(rounds.getFirst().methods(), Set.of(COMMON));
            Assert.assertEquals(context.getJSONArray("failedMethods").length(), 4);
            context.put("failedMethods", CONCRETE);
            Assert.expectThrows(
                    IllegalStateException.class,
                    () ->
                            listener.planRounds(
                                    Files.createTempDirectory("replay-all-incompatible-")));
        } finally {
            if (previous == null) System.clearProperty(key);
            else System.setProperty(key, previous);
            if (previousPassword == null) System.clearProperty(passwordKey);
            else System.setProperty(passwordKey, previousPassword);
        }
    }
}
