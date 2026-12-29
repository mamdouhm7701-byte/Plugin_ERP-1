/* شرح الملف: يثبت احتفاظ فرع Smoke المقصود، ومنع حذف بيانات تشغيل سابق، وعدم اعتبار الاحتفاظ فشل تنضيف. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BranchProfile;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.BranchProfiles.BranchSnapshot;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

public final class RunOwnedFixtureRetentionTest {
    private static final String KITCHEN =
            "suites/business/restaurant/kitchen-orders-testng.xml"
                    + "|suites/business/restaurant/kitchen-orders-board-testng.xml"
                    + "|suites/business/restaurant/kitchen-orders-board-identity-testng.xml";
    private final String previousLevel = System.getProperty(TestSupport.RunCleanupPolicy.LEVEL);
    private final String previousEnabled = System.getProperty(TestSupport.RunCleanupPolicy.ENABLED);

    @AfterMethod(alwaysRun = true)
    public void restore() {
        restore(TestSupport.RunCleanupPolicy.LEVEL, previousLevel);
        restore(TestSupport.RunCleanupPolicy.ENABLED, previousEnabled);
    }

    @Test
    public void combinedKitchenScreensRespectCleanupAndReachThePlanner() throws Exception {
        var request = new JSONObject().put("level", "XML:" + GitHubBusinessRun.suitePath(KITCHEN));
        TestSupport.RunCleanupPolicy.install(request);
        Assert.assertTrue(TestSupport.RunCleanupPolicy.cleanupEnabled());
        TestSupport.RunCleanupPolicy.install(request.put("cleanUpTestData", false));
        Assert.assertTrue(TestSupport.RunCleanupPolicy.retainOwnedFixtures());
        Path output = Files.createTempDirectory("kitchen-selection-");
        var business = StudioSelections.draft(StudioSelectionsTest.input()).business();
        var plan =
                BusinessRunSuites.plan(
                        Path.of(""), business, request.getString("level"), 3, output);
        Assert.assertFalse(plan.isEmpty());
        var selection = new JSONObject(Files.readString(output.resolve("xml-selection.json")));
        Assert.assertEquals(
                selection.getJSONArray("selectedFiles").toList(),
                java.util.List.of(KITCHEN.split("\\|")));
        TestSupport.RunCleanupPolicy.install(request.put("cleanUpTestData", true));
        Assert.assertTrue(TestSupport.RunCleanupPolicy.cleanupEnabled());
    }

    @Test
    public void studioKeepsCombinedScreensForLocalAndGitHubRequests() {
        var input =
                StudioSelectionsTest.input()
                        .put("environment", "Test")
                        .put("tenant", "TestURL")
                        .put(
                                "suite",
                                KITCHEN + "|suites/business/restaurant/kitchen-orders-testng.xml")
                        .put("cleanUpTestData", false);
        var choice = StudioSelections.selection(input);
        try {
            Assert.assertEquals(choice.level(), "XML:" + KITCHEN);
            var options = StudioRunOptions.from(input);
            TestSupport.RunCleanupPolicy.install(options.json().put("level", choice.level()));
            Assert.assertTrue(TestSupport.RunCleanupPolicy.retainOwnedFixtures());
            var remote =
                    new DesktopGitHubRequest(
                            "owner/repo",
                            "main",
                            "hosted",
                            StudioSelections.suite(input),
                            StudioSelections.draft(input),
                            false,
                            false,
                            !options.cleanUpTestData());
            var inputs = remote.payload().getJSONObject("inputs");
            Assert.assertEquals(inputs.getString("suite"), "Custom XML");
            Assert.assertEquals(inputs.getString("xml_path"), KITCHEN);
            Assert.assertTrue(inputs.getBoolean("retain_test_data"));
        } finally {
            choice.target().clearSecrets();
        }
    }

    @Test
    public void invalidScreenCombinationsCannotDisableCleanup() {
        for (String extra :
                java.util.List.of(
                        "",
                        "suites/levels/smoke-testng.xml",
                        "suites/hr/hr-testng.xml",
                        "suites/modules/reviews/check-testng.xml",
                        "suites/modules/../sales/sales-return-testng.xml",
                        "CostCalculationV2/suites/01-purchases-testng.xml")) {
            String invalid = KITCHEN + "|" + extra;
            TestSupport.RunCleanupPolicy.install(
                    new JSONObject().put("level", "XML:" + invalid).put("cleanUpTestData", false));
            Assert.assertTrue(TestSupport.RunCleanupPolicy.cleanupEnabled(), invalid);
            Assert.assertFalse(DesktopGitHubRequest.supported(invalid), invalid);
            Assert.expectThrows(
                    IllegalArgumentException.class,
                    () -> StudioSelections.suite(new JSONObject().put("suite", invalid)));
        }
    }

    @Test
    public void ownedRetentionWritesRetainedStatusWithoutDeletingTheBranch() throws Exception {
        Path project = Files.createTempDirectory("retain-owned-").toAbsolutePath();
        var profile = ownedProfile();
        Path registry = project.resolve("config/business-branch-state/0123456789abcdef.json");
        Files.createDirectories(registry.getParent());
        Files.writeString(
                registry,
                new JSONObject()
                        .put("status", "VERIFIED")
                        .put("profile", profile.name())
                        .put("branchId", profile.expected().branchId())
                        .put("origin", profile.expected().origin())
                        .toString());
        Path output = project.resolve("out");
        Path folder = Files.createDirectories(project.resolve("target/store-fixtures"));
        Path old = folder.resolve("old.json");
        Files.writeString(old, "[{}]");
        Files.setLastModifiedTime(old, java.nio.file.attribute.FileTime.fromMillis(1));
        Files.writeString(
                folder.resolve("current.json"),
                new org.json.JSONArray()
                        .put(new JSONObject().put("branchId", profile.expected().branchId()))
                        .toString());
        RunOwnedFixtureRetention.complete(project, profile, output, System.nanoTime(), 10000);
        var cleanup = new JSONObject(Files.readString(output.resolve("branch-cleanup.json")));
        Assert.assertEquals(cleanup.getString("status"), "RETAINED_BY_USER");
        Assert.assertFalse(cleanup.getBoolean("deleted"));
        Assert.assertEquals(
                cleanup.getJSONArray("journals").toList(),
                java.util.List.of("target/store-fixtures/current.json"));
        Assert.assertTrue(Files.exists(old));
        Assert.assertEquals(
                new JSONObject(Files.readString(registry)).getString("status"), "RETAINED_BY_USER");
        Assert.assertTrue(
                new JSONObject(Files.readString(output.resolve("cleanup-policy.json")))
                        .has("cleanupMillis"));
    }

    @Test
    public void smokeAndSanityRetainOnlyWhenRequested() throws Exception {
        var profile = ownedProfile();
        var retained = new ArrayList<BranchProfile>();
        var removed = new ArrayList<BranchProfile>();
        var listener =
                new BusinessRunListener() {
                    @Override
                    void retainOwnedBranch(BranchProfile owned, Path evidence) {
                        retained.add(owned);
                    }

                    @Override
                    void cleanupOwnedBranch(BranchProfile owned, Path evidence) {
                        removed.add(owned);
                    }
                };
        TestSupport.RunCleanupPolicy.install(
                new JSONObject().put("level", "Smoke").put("cleanUpTestData", false));
        listener.confirmedBranchCreated(profile);
        listener.onExecutionFinish();
        Assert.assertEquals(retained, java.util.List.of(profile));
        Assert.assertTrue(removed.isEmpty());
        Assert.assertFalse(listener.cleanupDeferred());

        retained.clear();
        TestSupport.RunCleanupPolicy.install(
                new JSONObject().put("level", "Sanity").put("cleanUpTestData", false));
        listener.confirmedBranchCreated(profile);
        listener.onExecutionFinish();
        Assert.assertEquals(retained, java.util.List.of(profile));
        Assert.assertTrue(removed.isEmpty());

        retained.clear();
        TestSupport.RunCleanupPolicy.install(
                new JSONObject()
                        .put("level", "XML:suites/levels/e2e-testng.xml")
                        .put("cleanUpTestData", false));
        listener.confirmedBranchCreated(profile);
        listener.onExecutionFinish();
        Assert.assertEquals(retained, java.util.List.of(profile));
        Assert.assertTrue(removed.isEmpty());

        retained.clear();
        TestSupport.RunCleanupPolicy.install(new JSONObject().put("level", "Sanity"));
        listener.confirmedBranchCreated(profile);
        listener.onExecutionFinish();
        Assert.assertTrue(retained.isEmpty());
        Assert.assertEquals(removed, java.util.List.of(profile));
    }

    @Test
    public void defaultSmokeCleanupStillDeletesOwnedBranch() throws Exception {
        var profile =
                BranchProfiles.load("demo-concrete-reference", Path.of("config/branch-profiles"))
                        .orElseThrow();
        TestSupport.RunCleanupPolicy.install(new JSONObject().put("level", "Smoke"));
        var removed = new ArrayList<BranchProfile>();
        var listener =
                new BusinessRunListener() {
                    @Override
                    void cleanupOwnedBranch(BranchProfile owned, Path evidence) {
                        removed.add(owned);
                    }
                };
        listener.confirmedBranchCreated(profile);
        listener.onExecutionFinish();
        Assert.assertEquals(removed, java.util.List.of(profile));
        Assert.assertFalse(listener.cleanupDeferred());
    }

    @Test
    public void stopOnlyRemainsDistinctFromIntentionalRetention() throws Exception {
        var profile =
                BranchProfiles.load("demo-concrete-reference", Path.of("config/branch-profiles"))
                        .orElseThrow();
        Path output = Files.createTempDirectory("studio-stop-retain-");
        String property = "erp.studio.stop.file";
        String previous = System.getProperty(property);
        TestSupport.RunCleanupPolicy.install(
                new JSONObject().put("level", "Smoke").put("cleanUpTestData", false));
        try {
            System.setProperty(property, output.resolve(StudioStopControl.FILE).toString());
            var retained = new ArrayList<BranchProfile>();
            var removed = new ArrayList<BranchProfile>();
            var listener =
                    new BusinessRunListener() {
                        @Override
                        void retainOwnedBranch(BranchProfile owned, Path evidence) {
                            retained.add(owned);
                        }

                        @Override
                        void cleanupOwnedBranch(BranchProfile owned, Path evidence) {
                            removed.add(owned);
                        }
                    };
            listener.confirmedBranchCreated(profile);
            StudioStopControl.request(output, true);
            listener.onExecutionFinish();
            Assert.assertTrue(listener.cleanupDeferred());
            Assert.assertTrue(retained.isEmpty());
            Assert.assertTrue(removed.isEmpty());
        } finally {
            if (previous == null) System.clearProperty(property);
            else System.setProperty(property, previous);
        }
    }

    @Test
    public void retainedLifecycleIsNotACleanupFailure() {
        var retained =
                BranchLifecycleView.calculate(
                        new JSONObject().put("status", "RETAINED_BY_USER"),
                        new JSONObject().put("status", "RETAINED_BY_USER"),
                        new JSONObject().put("cleaned", true),
                        true);
        Assert.assertEquals(retained.getString("status"), "RETAINED_BY_USER");
        Assert.assertFalse(retained.getBoolean("hold"));
        var failed =
                BranchLifecycleView.calculate(
                        new JSONObject().put("status", "VERIFIED"),
                        new JSONObject().put("status", "RECOVERY_REQUIRED"),
                        new JSONObject().put("cleaned", false),
                        true);
        Assert.assertEquals(failed.getString("status"), "RECOVERY_REQUIRED");
        Assert.assertTrue(failed.getBoolean("hold"));
    }

    @Test
    public void laterCleanupRunDoesNotAdoptPreviousRetainedJournals() throws Exception {
        Path project = Files.createTempDirectory("retain-isolation-");
        Path journal = project.resolve("target/sales-fixtures/aaaaaaaa-bbb.json");
        Files.createDirectories(journal.getParent());
        Files.writeString(
                journal,
                "[{\"branchId\":\"previous-retained\",\"id\":\"old\",\"origin\":\"https://erp.example\"}]");
        Assert.assertTrue(BusinessBranchCleanup.pendingRecovery(project, "previous-retained"));
        Assert.assertFalse(BusinessBranchCleanup.pendingRecovery(project, "next-run-branch"));
        BranchLifecycleView.requireUsable(project, "next-run-branch");
        Assert.expectThrows(
                IllegalStateException.class,
                () -> BranchLifecycleView.requireUsable(project, "previous-retained"));
    }

    private static BranchProfile ownedProfile() {
        return new BranchProfile(
                "business-0123456789abcdef",
                new BranchSnapshot(
                        "https://erp.example",
                        "owned-branch",
                        ActivityType.PUBLIC,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC));
    }

    private static void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }
}
