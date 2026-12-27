/* شرح الملف: يثبت إرسال نفس اختيارات البيزنس إلى GitHub بدون أسرار ERP، ومتابعة رقم الرن الصحيح، وعدم بدء أي CI أثناء الفحص المحلي. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DesktopGitHubClientTest {
    private static DesktopGitHubRequest request() {
        return new DesktopGitHubRequest(
                "example/erp",
                "feature/ui",
                "hosted",
                "suites/levels/smoke-testng.xml",
                new DesktopRunDraft(
                        new BusinessRunRequest(
                                ActivityType.RESTAURANT,
                                DiscountLevel.ITEMS,
                                TaxPolicy.PRICE_INCLUDED,
                                StocktakingMethod.CONTINUOUS,
                                true),
                        "Cloud",
                        "Demo",
                        6,
                        false,
                        true));
    }

    @Test
    public void retentionRequiresExplicitDispatchAndMatchesWorkflow() throws Exception {
        var base = request();
        Assert.assertFalse(base.payload().getJSONObject("inputs").has("retain_test_data"));
        var retained =
                new DesktopGitHubRequest(
                        base.repository(),
                        base.branch(),
                        base.runner(),
                        "suites/modules/inventory/exchange-order-testng.xml",
                        base.draft(),
                        false,
                        false,
                        true);
        var inputs = retained.payload().getJSONObject("inputs");
        Assert.assertTrue(inputs.getBoolean("retain_test_data"));
        Assert.assertEquals(inputs.getString("xml_path"), retained.suitePath());
        String workflow =
                java.nio.file.Files.readString(
                        java.nio.file.Path.of(".github/workflows/erp-live.yml"));
        Assert.assertTrue(workflow.contains("retain_test_data:"));
        Assert.assertTrue(workflow.contains("toJSON(inputs)"));
    }

    @Test
    public void mapsEveryBusinessPolicyToTheExistingWorkflowWithoutErpCredentials() {
        int count = 0;
        for (var activity : ActivityType.values())
            for (var tax : TaxPolicy.values())
                for (var discount : DiscountLevel.values())
                    for (var stock : StocktakingMethod.values())
                        for (boolean additional :
                                activity == ActivityType.RESTAURANT
                                        ? new boolean[] {false, true}
                                        : new boolean[] {false}) {
                            var draft =
                                    new DesktopRunDraft(
                                            new BusinessRunRequest(
                                                    activity, discount, tax, stock, additional),
                                            "Test",
                                            "TenantOne",
                                            3,
                                            true,
                                            false);
                            var payload =
                                    new DesktopGitHubRequest(
                                                    "example/erp",
                                                    "main",
                                                    "hosted",
                                                    "suites/levels/regression-testng.xml",
                                                    draft)
                                            .payload();
                            var inputs = payload.getJSONObject("inputs");
                            Assert.assertEquals(inputs.getString("suite"), "Regression");
                            Assert.assertEquals(inputs.getString("activity"), activity.name());
                            Assert.assertEquals(inputs.getString("tax"), tax.name());
                            Assert.assertEquals(inputs.getString("discount"), discount.name());
                            Assert.assertEquals(inputs.getString("stocktaking"), stock.name());
                            Assert.assertEquals(inputs.getBoolean("additional_tax"), additional);
                            Assert.assertEquals(inputs.getString("browsers"), "3");
                            Assert.assertFalse(
                                    payload.toString()
                                            .toLowerCase(Locale.ROOT)
                                            .contains("password"));
                            Assert.assertFalse(inputs.has("url"));
                            Assert.assertFalse(inputs.has("username"));
                            count++;
                        }
        Assert.assertEquals(count, 72);
    }

    @Test
    public void opensOnlyTheUnexpiredReportForTheCurrentAttempt() throws Exception {
        var receipt = DesktopGitHubClient.reference("example/erp", "42");
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            Assert.assertFalse(command.contains("POST"));
                            String path = command.get(2);
                            String response =
                                    switch (path) {
                                        case "user" -> "{\"login\":\"tester\"}";
                                        case "repos/example/erp/actions/runs/42" ->
                                                "{\"id\":42,\"run_attempt\":2,\"status\":\"completed\"}";
                                        case "repos/example/erp/actions/runs/42/artifacts?name=erp-42-2" ->
                                                """
                                                {"artifacts":[
                                                  {"id":6,"name":"erp-42-1","expired":false},
                                                  {"id":7,"name":"erp-42-2","expired":true},
                                                  {"id":8,"name":"erp-42-2","expired":false}
                                                ]}
                                                """;
                                        default -> throw new AssertionError(path);
                                    };
                            return new DesktopCommands.Result(0, response, "");
                        })) {
            Assert.assertEquals(client.reportArtifact(receipt), receipt.url() + "/artifacts/8");
        }
    }

    @Test
    public void rejectsUnsupportedSuitesAndUnsafeRepositoryOrRef() {
        Assert.assertFalse(DesktopGitHubRequest.validRepository("../.."));
        Assert.assertFalse(DesktopGitHubRequest.validRepository("example/."));
        Assert.assertFalse(
                DesktopGitHubRequest.supported(
                        "additional/internal/reviews/modules/sales/invoice-tax-review-testng.xml"));
        Assert.assertFalse(DesktopGitHubRequest.supported("suites/modules/../secrets-testng.xml"));
        Assert.assertTrue(DesktopGitHubRequest.supported("suites/business/restaurant-testng.xml"));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        new DesktopGitHubRequest(
                                "example/erp;run",
                                "main",
                                "hosted",
                                request().suitePath(),
                                request().draft()));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        new DesktopGitHubRequest(
                                "example/erp",
                                "main\nnext",
                                "hosted",
                                request().suitePath(),
                                request().draft()));
        var single =
                new DesktopRunDraft(request().draft().business(), "Cloud", "Demo", 1, true, false);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        new DesktopGitHubRequest(
                                "example/erp", "main", "hosted", request().suitePath(), single));
    }

    @Test
    public void connectionCheckNeverDispatchesAndChecksTheSelectedBranch() throws Exception {
        var commands = new ArrayList<List<String>>();
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            commands.add(List.copyOf(command));
                            String endpoint = command.get(2);
                            if (endpoint.equals("user")) return ok("{\"login\":\"example-user\"}");
                            if (endpoint.equals("repos/example/erp"))
                                return ok("{\"default_branch\":\"main\"}");
                            if (endpoint.endsWith("/actions/workflows/erp-live.yml"))
                                return ok("{\"state\":\"active\"}");
                            if (endpoint.contains("/contents/")) {
                                Assert.assertTrue(endpoint.endsWith("ref=feature%2Fui"));
                                return ok(
                                        new JSONObject()
                                                .put(
                                                        "content",
                                                        Base64.getEncoder()
                                                                .encodeToString(
                                                                        "on:\n  workflow_dispatch:\n"
                                                                                .getBytes(
                                                                                        StandardCharsets
                                                                                                .UTF_8)))
                                                .toString());
                            }
                            throw new AssertionError(endpoint);
                        })) {
            Assert.assertEquals(client.check("example/erp", "feature/ui").user(), "example-user");
        }
        Assert.assertTrue(commands.stream().noneMatch(command -> command.contains("POST")));
        Assert.assertTrue(
                commands.stream().noneMatch(command -> command.toString().contains("dispatches")));
    }

    @Test
    public void missingPublishedBranchIsReportedWithoutEchoingGitHubOutput() throws Exception {
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            Assert.assertFalse(command.contains("POST"));
                            return switch (command.get(2)) {
                                case "user" -> ok("{\"login\":\"example-user\"}");
                                case "repos/example/erp" -> ok("{\"default_branch\":\"main\"}");
                                case "repos/example/erp/actions/workflows/erp-live.yml" ->
                                        ok("{\"state\":\"active\"}");
                                case "repos/example/erp/contents/.github/workflows/erp-live.yml?ref=TestCodeX" ->
                                        new DesktopCommands.Result(
                                                1,
                                                "",
                                                "gh: No commit found for the ref TestCodeX (HTTP 404)");
                                default -> throw new AssertionError(command.get(2));
                            };
                        })) {
            var failure =
                    Assert.expectThrows(
                            IllegalStateException.class,
                            () -> client.check("example/erp", "TestCodeX"));
            Assert.assertTrue(failure.getMessage().contains("الفرع المرفوع مش موجود"));
            Assert.assertFalse(failure.getMessage().contains("TestCodeX"));
        }
    }

    @Test
    public void dispatchesOnceAndTracksOnlyTheReturnedRunIdentity() throws Exception {
        var posts = new ArrayList<JSONObject>();
        var endpoints = new ArrayList<String>();
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            String endpoint = command.get(2);
                            endpoints.add(endpoint);
                            if (endpoint.equals("user")) return ok("{\"login\":\"user\"}");
                            if (command.contains("POST")) {
                                posts.add(new JSONObject(input));
                                return ok(
                                        "{\"workflow_run_id\":42,\"html_url\":\"https://untrusted.invalid/other\"}");
                            }
                            if (endpoint.endsWith("/actions/runs/42"))
                                return ok(
                                        "{\"id\":42,\"status\":\"in_progress\",\"conclusion\":null}");
                            if (endpoint.endsWith("/jobs?per_page=100"))
                                return ok(
                                        "{\"jobs\":[{\"status\":\"in_progress\",\"name\":\"live\",\"steps\":[{\"status\":\"in_progress\",\"name\":\"Run selected ERP tests and owned cleanup\"}]}]}");
                            throw new AssertionError(endpoint);
                        })) {
            var receipt = client.dispatch(request());
            Assert.assertEquals(receipt.id(), 42L);
            Assert.assertEquals(receipt.url(), "https://github.com/example/erp/actions/runs/42");
            var progress = client.progress(receipt);
            Assert.assertFalse(progress.completed());
            Assert.assertEquals(progress.step(), "Run selected ERP tests and owned cleanup");
        }
        Assert.assertEquals(posts.size(), 1);
        Assert.assertEquals(posts.getFirst().getString("ref"), "feature/ui");
        Assert.assertFalse(endpoints.stream().anyMatch(path -> path.endsWith("/actions/runs")));
    }

    @Test
    public void acceptedEmptyResponseDoesNotGuessTheLatestRunOrResend() throws Exception {
        int[] posts = {0};
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            if (command.get(2).equals("user")) return ok("{\"login\":\"user\"}");
                            posts[0]++;
                            return ok("");
                        })) {
            var receipt = client.dispatch(request());
            Assert.assertEquals(receipt.id(), 0L);
            Assert.expectThrows(IllegalArgumentException.class, () -> client.progress(receipt));
        }
        Assert.assertEquals(posts[0], 1);
    }

    @Test
    public void rejectsAResponseForAnotherRun() throws Exception {
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) ->
                                command.get(2).equals("user")
                                        ? ok("{\"login\":\"user\"}")
                                        : ok("{\"id\":99,\"status\":\"completed\"}"))) {
            Assert.expectThrows(
                    IllegalStateException.class,
                    () ->
                            client.progress(
                                    new DesktopGitHubClient.Receipt(
                                            "example/erp",
                                            42,
                                            "https://github.com/example/erp/actions/runs/42")));
        }
    }

    @Test
    public void usesSavedGitCredentialOnlyInChildEnvironment() throws Exception {
        int[] attempts = {0};
        var commands = new ArrayList<String>();
        var inputs = new ArrayList<String>();
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            commands.add(command.toString());
                            inputs.add(input);
                            if (command.getFirst().equals("git"))
                                return ok("username=user\npassword=private-git-token\n");
                            if (command.get(2).equals("user") && attempts[0]++ == 0)
                                return new DesktopCommands.Result(1, "", "authentication required");
                            Assert.assertEquals(env.get("GH_TOKEN"), "private-git-token");
                            return ok("{\"workflow_run_id\":42,\"login\":\"user\"}");
                        })) {
            Assert.assertEquals(client.dispatch(request()).id(), 42L);
        }
        Assert.assertFalse(commands.toString().contains("private-git-token"));
        Assert.assertFalse(inputs.toString().contains("private-git-token"));
    }

    @Test
    public void uncertainDispatchIsNotAutomaticallyRepeated() throws Exception {
        int[] posts = {0};
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            if (command.get(2).equals("user")) return ok("{\"login\":\"user\"}");
                            posts[0]++;
                            return new DesktopCommands.Result(1, "", "connection interrupted");
                        })) {
            var failure =
                    Assert.expectThrows(
                            IllegalStateException.class, () -> client.dispatch(request()));
            Assert.assertTrue(failure.getMessage().contains("تجنب تشغيل مكرر"));
        }
        Assert.assertEquals(posts[0], 1);
    }

    @Test
    public void completedFailureRemainsFailureAndMissingCliIsExplained() throws Exception {
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            if (command.get(2).equals("user")) return ok("{\"login\":\"user\"}");
                            return command.get(2).contains("/jobs?")
                                    ? ok("{\"jobs\":[]}")
                                    : ok(
                                            "{\"id\":42,\"status\":\"completed\",\"conclusion\":\"failure\"}");
                        })) {
            var state =
                    client.progress(
                            new DesktopGitHubClient.Receipt(
                                    "example/erp",
                                    42,
                                    "https://github.com/example/erp/actions/runs/42"));
            Assert.assertTrue(state.completed());
            Assert.assertEquals(state.conclusion(), "failure");
            Assert.assertEquals(DesktopGitHubClient.resultLabel(state.conclusion()), "فشل");
            Assert.assertNotEquals(DesktopGitHubClient.resultLabel(""), "ناجح");
        }
        try (var client =
                new DesktopGitHubClient(
                        (command, env, input) -> {
                            throw new java.io.IOException("missing executable");
                        })) {
            var failure =
                    Assert.expectThrows(
                            IllegalStateException.class, () -> client.check("example/erp", "main"));
            Assert.assertTrue(failure.getMessage().contains("GitHub CLI"));
        }
    }

    private static DesktopCommands.Result ok(String json) {
        return new DesktopCommands.Result(0, json, "");
    }
}
