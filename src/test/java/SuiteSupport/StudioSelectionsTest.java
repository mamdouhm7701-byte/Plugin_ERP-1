/* شرح الملف: يثبت اختيار الحزم الصحيحة وتطابق إعداداتها ومنع مسارات خارج دليل التشغيل. */
package SuiteSupport;

import java.nio.file.Path;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioSelectionsTest {
    static JSONObject input() {
        return new JSONObject()
                .put("environment", "Cloud")
                .put("tenant", "Demo")
                .put("activity", "RESTAURANT")
                .put("tax", "NET_BASED")
                .put("discount", "ITEMS")
                .put("stocktaking", "PERIODIC")
                .put("additionalTax", true)
                .put("workers", 3)
                .put("headless", true)
                .put("resourceProtection", false);
    }

    @Test
    public void exposesEveryExistingErpSuiteWithoutHrOrInternalFiles() {
        var catalog = StudioSelections.catalog(Path.of(""));
        for (var entry : XmlSuiteCatalog.load(Path.of(""))) {
            Assert.assertEquals(
                    StudioSelections.suite(input().put("suite", entry.path())), entry.path());
            Assert.assertFalse(entry.path().startsWith("hr-"));
        }
        Assert.assertEquals(catalog.length(), XmlSuiteCatalog.load(Path.of("")).size() + 2);
        Assert.assertEquals(
                StudioSelections.suite(input().put("suite", StudioSelections.MATRIX)),
                StudioSelections.MATRIX);
    }

    @Test
    public void salesListMatrixRunsEachActivityOnceWithItsOwnApplicableCases() throws Exception {
        var file = SalesListActivityMatrixListener.FILE;
        Assert.assertEquals(StudioSelections.suite(input().put("suite", file)), file);
        var first = StudioSelections.draft(input()).business();
        var rounds =
                SalesListActivityMatrixListener.plan(
                        first, java.nio.file.Files.createTempDirectory("sales-list-matrix-"));
        Assert.assertEquals(rounds.size(), 5);
        Assert.assertEquals(rounds.getFirst().business(), first);
        Assert.assertEquals(
                rounds.stream().map(r -> r.business().activity()).distinct().count(), 5L);
        for (var round : rounds) {
            Assert.assertEquals(round.business().tax(), first.tax());
            Assert.assertEquals(round.business().discount(), first.discount());
            Assert.assertEquals(round.business().stocktaking(), first.stocktaking());
            Assert.assertEquals(
                    round.methods()
                            .contains(
                                    "Invoice.SalesListCoverageTest#paymentStatusesMatchOwnedAmounts"),
                    round.business().activity()
                            != Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.CAR_SHOWROOM);
            Assert.assertEquals(
                    round.methods().stream()
                            .anyMatch(m -> m.startsWith("SpecialSalesTest.RestaurantInvoiceTest#")),
                    round.business().activity() == first.activity());
            Assert.assertEquals(
                    round.methods()
                            .contains(
                                    "Invoice.CarShowroomSalesTest#chassisInvoiceMatchesOwnedSalesListFilters"),
                    round.business().activity()
                            == Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.CAR_SHOWROOM);
        }
    }

    @Test
    public void rejectsForgedPathsAndPreservesBusinessSettingsForGitHub() {
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioSelections.suite(input().put("suite", "../ci-testng.xml")));
        var draft = StudioSelections.draft(input());
        Assert.assertTrue(draft.business().additionalTax());
        Assert.assertFalse(draft.resourceProtection());
        Assert.assertEquals(draft.workers(), 3);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioSelections.draft(input().put("workers", 7)));
    }

    @Test
    public void matrixCompletionRequiresNonemptyConfirmedRounds() throws Exception {
        var output = java.nio.file.Files.createTempDirectory("studio-matrix-completion-");
        var summary =
                new JSONObject()
                        .put("plannedRounds", 2)
                        .put("complete", false)
                        .put("blocked", true);
        java.nio.file.Files.writeString(output.resolve("matrix-summary.json"), summary.toString());
        Assert.assertFalse(BusinessStabilityChild.matrixCompleted(output));
        summary.put("complete", true).put("blocked", false);
        java.nio.file.Files.writeString(output.resolve("matrix-summary.json"), summary.toString());
        Assert.assertTrue(BusinessStabilityChild.matrixCompleted(output));
        summary.put("plannedRounds", 0);
        java.nio.file.Files.writeString(output.resolve("matrix-summary.json"), summary.toString());
        Assert.assertFalse(BusinessStabilityChild.matrixCompleted(output));
    }
}
