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
                        return new Connection("tester", "main", "commit");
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
            input.put("sendMail", false).put("rerunSource", "f4dfd7a4-44ae-467e-8dd0-bd0d0614f2a6");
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
        var disabled = DesktopRunProcess.studioCommand(folder, "fake-classpath", defaults);
        Assert.assertTrue(enabled.contains("-Dvideo.enabled=true"));
        Assert.assertTrue(enabled.contains("-Dfixture.pagination.scope=class"));
        Assert.assertTrue(disabled.contains("-Dfixture.pagination.scope=case"));
        Assert.assertTrue(enabled.contains("-Dfixture.dataset.scope=class"));
        Assert.assertTrue(disabled.contains("-Dfixture.dataset.scope=case"));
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
