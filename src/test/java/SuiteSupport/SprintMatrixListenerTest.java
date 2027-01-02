/* شرح الملف: يثبت أن ملف الاسبرنت يشغل كل حالات كروته بإعداداتها، ومتاح من الاستوديو وGitHub. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BusinessRunRequest;
import java.nio.file.*;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class SprintMatrixListenerTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static final String SPRINT_30 = "suites/sprints/sprint-30-testng.xml";

    private static BusinessRunRequest userChoice() {
        return new BusinessRunRequest(
                ActivityType.RESTAURANT,
                DiscountLevel.ITEMS,
                TaxPolicy.ITEM_BASED,
                StocktakingMethod.PERIODIC,
                true);
    }

    @Test
    public void sprintRoundsKeepTheirOwnSettingsAndEveryCardCase() throws Exception {
        var sources = new IdentityHashMap<BusinessRegressionMatrix.Round, List<String>>();
        var rounds =
                SprintMatrixListener.plan(
                        ROOT,
                        SPRINT_30,
                        userChoice(),
                        Files.createTempDirectory("sprint-plan-"),
                        sources);
        Assert.assertEquals(rounds.size(), 3);
        Assert.assertEquals(
                rounds.stream().map(r -> r.business().activity()).toList(),
                List.of(ActivityType.PUBLIC, ActivityType.CONCRETE, ActivityType.CONCRETE));
        for (var round : rounds) {
            Assert.assertEquals(round.business().tax(), TaxPolicy.NET_BASED);
            var catalogue = SuiteOrganization.entries(ROOT);
            for (String path : sources.get(round)) {
                var entry = catalogue.get(path);
                if (entry == null) continue; // Review files are not Studio catalogue entries.
                for (Object method : entry.getJSONArray("methods"))
                    Assert.assertTrue(
                            round.methods().contains(method.toString()), path + " " + method);
            }
        }
        Assert.assertTrue(
                rounds.get(1).methods().stream()
                        .anyMatch(m -> m.startsWith("CoverageTest.ConcreteCarMaintenanceTest#")));
        Assert.assertTrue(
                rounds.get(2)
                        .methods()
                        .contains(
                                "Invoice.ConcreteBlockSystemTest#enabledBlockSystemRejectsExchangeSaveWithoutCustomer"));
    }

    @Test
    public void sprintIsListedInStudioAcceptedByGitHubAndMayKeepData() {
        var listed =
                SprintMatrixListener.entries(ROOT).stream()
                        .map(XmlSuiteCatalog.Entry::path)
                        .toList();
        Assert.assertTrue(listed.contains(SPRINT_30));
        Assert.assertTrue(DesktopGitHubRequest.supported(SPRINT_30));
        Assert.assertEquals(GitHubBusinessRun.suitePath("sprint-30-testng.xml"), SPRINT_30);
        Assert.assertFalse(TestSupport.RunCleanupPolicy.combinableScreen(SPRINT_30));
        Assert.assertTrue(
                XmlSuiteCatalog.loadInternal(ROOT).stream()
                        .noneMatch(e -> e.path().startsWith(SprintMatrixListener.FOLDER)));
    }
}
