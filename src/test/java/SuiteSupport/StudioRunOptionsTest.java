package SuiteSupport;

import java.nio.file.Path;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class StudioRunOptionsTest {
    @Test
    public void rejectsNewRemoteOptionsBeforeDispatchWhenTheBranchHasAnOldWorkflow()
            throws Exception {
        var client =
                new DesktopGitHubClient() {
                    @Override
                    Connection check(String repository, String branch) {
                        return new Connection("tester", "main", "commit", false, false, false);
                    }

                    @Override
                    Receipt dispatch(DesktopGitHubRequest request) {
                        throw new AssertionError("Unsupported workflow must not dispatch");
                    }
                };
        var run = new StudioGitHubRun(client);
        try {
            var input =
                    new JSONObject()
                            .put("repository", "example/erp")
                            .put("branch", "main")
                            .put("runner", "hosted")
                            .put("suite", "suites/levels/smoke-testng.xml")
                            .put("environment", "Cloud")
                            .put("tenant", "Demo")
                            .put("activity", "PUBLIC")
                            .put("discount", "TRANSACTION")
                            .put("tax", "NET_BASED")
                            .put("stocktaking", "PERIODIC")
                            .put("additionalTax", false)
                            .put("workers", 3)
                            .put("headless", true)
                            .put("resourceProtection", true)
                            .put("sendMail", true);
            run.check(input);
            Assert.expectThrows(IllegalArgumentException.class, () -> run.start(input));
            Assert.assertFalse(run.active());
            input.put("sendMail", false).put("cleanUpTestData", false);
            Assert.expectThrows(IllegalArgumentException.class, () -> run.start(input));
            Assert.assertFalse(run.active());
            input.put("cleanUpTestData", true).put("tenant", "Hesba");
            Assert.expectThrows(IllegalArgumentException.class, () -> run.start(input));
            Assert.assertFalse(run.active());
            input.put("tenant", "Demo").put("rerunSource", "f4dfd7a4-44ae-467e-8dd0-bd0d0614f2a6");
            Assert.expectThrows(IllegalArgumentException.class, () -> run.start(input));
            Assert.assertFalse(run.active());
        } finally {
            run.close();
        }
    }

    @Test
    public void optionsAreExplicitAndChildCannotSendDuplicateEmails() {
        var defaults = StudioRunOptions.from(new JSONObject());
        Assert.assertFalse(defaults.sendMail());
        Assert.assertFalse(defaults.recordVideo());
        Assert.assertTrue(defaults.cleanUpTestData());
        Assert.assertFalse(
                StudioRunOptions.from(new JSONObject().put("cleanUpTestData", false))
                        .cleanUpTestData());
        var yes =
                StudioRunOptions.from(
                        new JSONObject()
                                .put("sendMail", true)
                                .put("recordVideo", true)
                                .put("paginationScope", "class")
                                .put("shareSalesBrowseData", true));
        Assert.assertEquals(StudioRunOptions.from(yes.json()), yes);
        Path folder = Path.of("target/contract-run");
        var enabled = DesktopRunProcess.studioCommand(folder, "fake-classpath", yes);
        var disabledOptions =
                StudioRunOptions.from(new JSONObject().put("shareSalesBrowseData", false));
        var disabled = DesktopRunProcess.studioCommand(folder, "fake-classpath", disabledOptions);
        Assert.assertTrue(defaults.shareSalesBrowseData());
        Assert.assertFalse(
                StudioRunOptions.from(new JSONObject().put("mode", "github"))
                        .shareSalesBrowseData());
        Assert.assertTrue(
                DesktopRunProcess.studioCommand(folder, "fake-classpath", defaults)
                        .contains("-Dfixture.sales.browse.scope=measured"));
        Assert.assertTrue(enabled.contains("-Dvideo.enabled=true"));
        Assert.assertTrue(enabled.contains("-Dfixture.cleanup.enabled=true"));
        Assert.assertTrue(
                DesktopRunProcess.studioCommand(
                                folder,
                                "fake-classpath",
                                StudioRunOptions.from(
                                        new JSONObject().put("cleanUpTestData", false)))
                        .contains("-Dfixture.cleanup." + "enabled=" + Boolean.FALSE));
        Assert.assertTrue(enabled.contains("-Dfixture.pagination.scope=class"));
        Assert.assertTrue(disabled.contains("-Dfixture.pagination.scope=case"));
        Assert.assertTrue(enabled.contains("-Dfixture.sales.browse.scope=measured"));
        Assert.assertTrue(disabled.contains("-Dfixture.sales.browse.scope=case"));
        Assert.assertTrue(
                enabled.stream().noneMatch(value -> value.startsWith("-Dfixture.dataset.scope=")));
        Assert.assertTrue(
                disabled.stream()
                        .noneMatch(value -> value.startsWith("-Dfixture.purchase.browse.scope=")));
        Assert.assertEquals(
                yes.json().getInt("sharingSettingsVersion"),
                Plugin_ERP.Util.FixtureSharingSettings.VERSION);
        Assert.assertTrue(disabled.contains("-Dvideo.enabled=" + false));
        Assert.assertTrue(enabled.contains("-Dreport.mail.enabled=" + false));
        Assert.assertTrue(
                enabled.contains(
                        "-Derp.rerun.store=" + folder.resolve("rerun-context").toAbsolutePath()));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioRunOptions.from(new JSONObject().put("rerunSource", "../other")));
    }
}
