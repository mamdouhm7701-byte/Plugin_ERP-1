/* شرح الملف: يثبت أن تشغيل GitHub يقرأ الاختيارات كاملة والأسرار من البيئة فقط، ويرفض أي اختيار غير صالح قبل تجهيز الفرع. */
package SuiteSupport;

import Plugin_ERP.Util.PropertyReader;
import java.util.*;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class GitHubBusinessRunTest {
    @Test
    public void trustedHrOriginIsOptionalAndScopedToTheSelectedTenant() throws Exception {
        var env = settings();
        var target = GitHubBusinessRun.selection(env).target();
        var runtime = new Properties();
        try {
            GitHubBusinessRun.configureHrOrigin(target, env, runtime);
            Assert.assertTrue(runtime.isEmpty());
            env.put("ERP_HR_WORKSPACE_URL", "https://hr.example.invalid:8443/");
            GitHubBusinessRun.configureHrOrigin(target, env, runtime);
            Assert.assertEquals(
                    runtime, Map.of("qa.HrWorkspaceUrl", "https://hr.example.invalid:8443"));
            Assert.assertFalse(target.description().containsKey("qa.HrWorkspaceUrl"));
            for (String suffix : List.of("/employees", "?query", "#fragment")) {
                env.put("ERP_HR_WORKSPACE_URL", "https://hr.example.invalid" + suffix);
                Assert.expectThrows(
                        IllegalArgumentException.class,
                        () -> GitHubBusinessRun.configureHrOrigin(target, env, runtime));
            }
            String workflow =
                    java.nio.file.Files.readString(
                            java.nio.file.Path.of(".github/workflows/erp-live.yml"));
            Assert.assertTrue(
                    workflow.contains(
                            "ERP_HR_WORKSPACE_URL: ${{ secrets[format('ERP_{0}_HR_WORKSPACE_URL', inputs.product == 'Hesba' && 'HESBA' || inputs.tenant)]"));
        } finally {
            target.clearSecrets();
        }
    }

    @Test
    public void githubKeepsThreeToSixWorkersWithoutChangingLocalResourceProtection() {
        var github = new GitHubBusinessRun.GitHubRunListener();
        var local = new BusinessRunListener();
        for (int requested = 3; requested <= 6; requested++) {
            Assert.assertEquals(github.resourceWorkerLimit(requested, 0.5, 2), requested);
            Assert.assertEquals(local.resourceWorkerLimit(requested, 0.5, 2), 1);
        }
        Assert.assertEquals(local.resourceWorkerLimit(1, 8, 16), 1);
        Assert.assertEquals(local.resourceWorkerLimit(6, 8, 16), 6);
        for (int invalid : new int[] {0, 1, 2, 7}) {
            Assert.expectThrows(
                    IllegalArgumentException.class,
                    () -> github.resourceWorkerLimit(invalid, 8, 16));
        }
    }

    @Test
    public void unsuccessfulCleanupOrCapacityBlockCannotTurnIntoGreenWorkflow() {
        Assert.assertEquals(GitHubBusinessRun.completionExit(0, true, false, false), 2);
        Assert.assertEquals(GitHubBusinessRun.completionExit(0, true, true, true), 2);
        Assert.assertEquals(GitHubBusinessRun.completionExit(1, true, true, false), 1);
        Assert.assertEquals(GitHubBusinessRun.completionExit(0, true, true, false), 0);
        Assert.assertEquals(GitHubBusinessRun.completionExit(2, false, false, false), 2);
    }

    private Map<String, String> settings() {
        return new HashMap<>(
                Map.of(
                        "ERP_URL",
                        "https://example.invalid",
                        "ERP_USERNAME",
                        "fixture-user",
                        "ERP_PASSWORD",
                        "fixture-value",
                        "ERP_RUN_OPTIONS",
                        new JSONObject(
                                        Map.of(
                                                "suite",
                                                "Smoke",
                                                "environment",
                                                "Cloud",
                                                "tenant",
                                                "qa",
                                                "activity",
                                                "RESTAURANT",
                                                "tax",
                                                "ITEM_BASED",
                                                "discount",
                                                "ITEMS",
                                                "stocktaking",
                                                "CONTINUOUS",
                                                "additional_tax",
                                                true,
                                                "browsers",
                                                "3"))
                                .toString()));
    }

    @Test
    public void hesbaSelectionMatchesStudioAndRequiresTheExactEnvironment() {
        for (String environment : List.of("Test", "Cloud")) {
            String tenant = environment.equals("Test") ? "HesbaTestURL" : "Hesba";
            var draft =
                    StudioSelections.draft(
                            StudioSelectionsTest.input()
                                    .put("environment", environment)
                                    .put("tenant", tenant));
            var inputs =
                    new DesktopGitHubRequest(
                                    "example/erp",
                                    "main",
                                    "hosted",
                                    "suites/levels/smoke-testng.xml",
                                    draft)
                            .payload()
                            .getJSONObject("inputs");
            Assert.assertEquals(inputs.getString("product"), "Hesba");
            Assert.assertFalse(
                    inputs.has("url") || inputs.has("username") || inputs.has("password"));
            var env = settings();
            env.put("ERP_URL", PropertyReader.getProperty(tenant));
            for (String entered : List.of(tenant, "")) {
                env.put("ERP_RUN_OPTIONS", inputs.put("tenant", entered).toString());
                var choice = GitHubBusinessRun.selection(env);
                try {
                    Assert.assertEquals(choice.target().description().get("tenant"), tenant);
                    Assert.assertEquals(
                            choice.target().description().get("environment"), environment);
                    Assert.assertTrue(
                            choice.business().directSales() && choice.business().directPurchases());
                } finally {
                    choice.target().clearSecrets();
                }
            }
            for (String url :
                    List.of(
                            "https://example.invalid",
                            PropertyReader.getProperty(
                                    environment.equals("Test") ? "Hesba" : "HesbaTestURL"))) {
                env.put("ERP_URL", url);
                Assert.expectThrows(
                        IllegalArgumentException.class, () -> GitHubBusinessRun.selection(env));
            }
        }
    }

    @Test
    public void hesbaRejectsMixedTargetsUnsupportedOptionsAndMissingSecrets() {
        var env = settings();
        env.put("ERP_URL", PropertyReader.getProperty("Hesba"));
        var inputs =
                new JSONObject(env.get("ERP_RUN_OPTIONS"))
                        .put("tenant", "")
                        .put("product", "Hesba");
        for (var override :
                List.of(
                        Map.of("product", "Plugin", "tenant", "Demo"),
                        Map.of("product", "unknown"),
                        Map.of("tenant", "Demo"),
                        Map.of("direct_sales", false),
                        Map.of("direct_purchases", false),
                        Map.of(
                                "suite",
                                "Custom XML",
                                "xml_path",
                                "CostCalculationV2/suites/01-purchases-testng.xml"))) {
            var invalid = new JSONObject(inputs.toString());
            override.forEach(invalid::put);
            env.put("ERP_RUN_OPTIONS", invalid.toString());
            Assert.expectThrows(
                    IllegalArgumentException.class, () -> GitHubBusinessRun.selection(env));
        }
        env.put("ERP_RUN_OPTIONS", inputs.toString());
        env.remove("ERP_PASSWORD");
        Assert.expectThrows(IllegalArgumentException.class, () -> GitHubBusinessRun.selection(env));
    }

    @org.testng.annotations.DataProvider(name = "costSuites")
    public Object[][] costSuites() {
        return new Object[][] {
            {"CostCalculationV2/suites/01-purchases-testng.xml"},
            {"CostCalculationV2/suites/02-sales-returns-testng.xml"}
        };
    }

    @Test(dataProvider = "costSuites")
    public void costSuitesRequireTheirExactConfiguredTarget(String path) {
        Assert.assertTrue(DesktopGitHubRequest.supported(path));
        Assert.assertFalse(
                DesktopGitHubRequest.supported("CostCalculationV2/suites/02-opening-testng.xml"));
        var env = settings();
        var options = new JSONObject(env.get("ERP_RUN_OPTIONS"));
        options.put("suite", "Custom XML").put("xml_path", path).put("tenant", "Cost");
        env.put("ERP_RUN_OPTIONS", options.toString());
        env.put("ERP_URL", Plugin_ERP.Util.PropertyReader.getProperty("Cost"));
        var choice = GitHubBusinessRun.selection(env);
        try {
            Assert.assertEquals(choice.level(), "XML:" + path);
            Assert.assertEquals(choice.target().description().get("tenant"), "Cost");
        } finally {
            choice.target().clearSecrets();
        }
        options.put("environment", "Test");
        env.put("ERP_RUN_OPTIONS", options.toString());
        Assert.expectThrows(IllegalArgumentException.class, () -> GitHubBusinessRun.selection(env));
        options.put("environment", "Cloud");
        env.put("ERP_RUN_OPTIONS", options.toString());
        env.put("ERP_URL", "https://example.invalid/");
        Assert.expectThrows(IllegalArgumentException.class, () -> GitHubBusinessRun.selection(env));
        env.put("ERP_URL", Plugin_ERP.Util.PropertyReader.getProperty("Cost"));
        options.put("tenant", "Demo");
        env.put("ERP_RUN_OPTIONS", options.toString());
        Assert.expectThrows(IllegalArgumentException.class, () -> GitHubBusinessRun.selection(env));
    }

    @Test
    public void preservesAllBusinessOptionsAndKeepsCredentialsOutOfDescriptions() {
        var choice = GitHubBusinessRun.selection(settings());
        try {
            Assert.assertEquals(choice.level(), "Smoke");
            Assert.assertEquals(choice.workers(), 3);
            Assert.assertEquals(choice.execution(), "LocalHeadless");
            Assert.assertEquals(choice.business().tax().name(), "ITEM_BASED");
            Assert.assertEquals(choice.business().discount().name(), "ITEMS");
            Assert.assertEquals(choice.business().stocktaking().name(), "CONTINUOUS");
            Assert.assertTrue(choice.business().additionalTax());
            Assert.assertFalse(choice.target().description().toString().contains("fixture-value"));
        } finally {
            choice.target().clearSecrets();
        }
    }

    @Test
    public void rejectsMissingSecretsInvalidWorkersAndAdditionalTaxOutsideRestaurants() {
        var env = settings();
        env.remove("ERP_PASSWORD");
        Assert.expectThrows(IllegalArgumentException.class, () -> GitHubBusinessRun.selection(env));
        var invalid = settings();
        var options = new JSONObject(invalid.get("ERP_RUN_OPTIONS"));
        options.put("browsers", 7);
        invalid.put("ERP_RUN_OPTIONS", options.toString());
        Assert.expectThrows(
                IllegalArgumentException.class, () -> GitHubBusinessRun.selection(invalid));
        options.put("browsers", 3).put("activity", "PUBLIC");
        invalid.put("ERP_RUN_OPTIONS", options.toString());
        Assert.expectThrows(
                IllegalArgumentException.class, () -> GitHubBusinessRun.selection(invalid));
    }

    @Test
    public void githubResolvesSalesReturnsOnBothEnvironments() {
        String path = "suites/modules/sales/sales-return-testng.xml";
        for (String environment : List.of("Cloud", "Test")) {
            for (String input :
                    List.of(
                            path,
                            "sales-return-testng.xml",
                            "src/test/resources/" + path,
                            ".\\src\\test\\resources\\" + path.replace('/', '\\'),
                            "suites/modules/sales/linked-sales-return-testng.xml")) {
                var env = settings();
                var options = new JSONObject(env.get("ERP_RUN_OPTIONS"));
                options.put("environment", environment)
                        .put("suite", "Custom XML")
                        .put("xml_path", input);
                env.put("ERP_RUN_OPTIONS", options.toString());
                var choice = GitHubBusinessRun.selection(env);
                try {
                    Assert.assertEquals(choice.level(), "XML:" + path);
                    Assert.assertEquals(
                            choice.target().description().get("environment"), environment);
                } finally {
                    choice.target().clearSecrets();
                }
            }
        }
    }

    @Test
    public void githubRejectsAmbiguousUnsafeAndIsolatedNames() {
        for (String input :
                List.of(
                        "",
                        "all-testng.xml",
                        "missing-testng.xml",
                        "../sales-return-testng.xml",
                        "suites/modules/sales/../sales/sales-return-testng.xml",
                        "ci-testng.xml",
                        "01-purchases-testng.xml",
                        "src/test/resources/CostCalculationV2/suites/01-purchases-testng.xml",
                        "sales-return-testng.xml|smoke-testng.xml",
                        "sales-return-testng.xml|",
                        "sales-return-testng.xml|hr-regression-testng.xml"))
            Assert.expectThrows(
                    IllegalArgumentException.class, () -> GitHubBusinessRun.suitePath(input));
        Assert.assertEquals(
                GitHubBusinessRun.suitePath("suites/modules/sales/all-testng.xml"),
                "suites/modules/sales/all-testng.xml");
        Assert.assertEquals(
                GitHubBusinessRun.suitePath("smoke-testng.xml"), "suites/levels/smoke-testng.xml");
    }

    @Test
    public void githubKeepsCombinedErpScreensAndDropsDuplicateSelections() {
        String sales = "suites/modules/sales/sales-return-testng.xml";
        String bank = "suites/modules/basic-data/bank-testng.xml";
        Assert.assertEquals(
                GitHubBusinessRun.suitePath(
                        "sales-return-testng.xml | src/test/resources/" + bank + "|" + sales),
                sales + "|" + bank);
    }

    @Test
    public void githubReportsOnlySafeAuthenticationCauses() throws Exception {
        var constructor =
                Plugin_ERP.Util.ApiLoginFailure.class.getDeclaredConstructor(
                        String.class, int.class, String.class);
        constructor.setAccessible(true);
        var login = constructor.newInstance("REJECTED", 0, "No HTTP response");
        Assert.assertEquals(
                GitHubBusinessRun.failureReason(new IllegalStateException("private", login)),
                login.getMessage());
        Assert.assertFalse(
                GitHubBusinessRun.failureReason(new IllegalStateException("private"))
                        .contains("private"));
    }

    @Test
    public void customSelectionAcceptsOnlyOrganizedErpScreenScope() {
        var env = settings();
        var options = new JSONObject(env.get("ERP_RUN_OPTIONS"));
        options.put("suite", "Custom XML")
                .put("xml_path", "suites/modules/basic-data/bank-testng.xml");
        env.put("ERP_RUN_OPTIONS", options.toString());
        var choice = GitHubBusinessRun.selection(env);
        try {
            Assert.assertTrue(choice.level().startsWith("XML:suites/modules/"));
        } finally {
            choice.target().clearSecrets();
        }
        options.put("xml_path", "additional/internal/reviews/hr/hr-regression-testng.xml");
        env.put("ERP_RUN_OPTIONS", options.toString());
        var hr = GitHubBusinessRun.selection(env);
        Assert.assertEquals(
                hr.level(), "XML:additional/internal/reviews/hr/hr-regression-testng.xml");
        hr.target().clearSecrets();
        options.put("xml_path", "suites/hr/screens/../../../smoke-testng.xml");
        env.put("ERP_RUN_OPTIONS", options.toString());
        Assert.expectThrows(IllegalArgumentException.class, () -> GitHubBusinessRun.selection(env));
    }

    @Test
    public void githubParsesBothIndependentStockEffectsWithoutReplacingFalse() {
        for (boolean sales : new boolean[] {true, false})
            for (boolean purchases : new boolean[] {true, false}) {
                var env = settings();
                var options = new JSONObject(env.get("ERP_RUN_OPTIONS"));
                options.put("direct_sales", sales).put("direct_purchases", purchases);
                env.put("ERP_RUN_OPTIONS", options.toString());
                var choice = GitHubBusinessRun.selection(env);
                try {
                    Assert.assertEquals(choice.business().directSales(), sales);
                    Assert.assertEquals(choice.business().directPurchases(), purchases);
                } finally {
                    choice.target().clearSecrets();
                }
            }
    }

    @Test
    public void githubAcceptsEachSelectedCostPolicyAndRejectsUnknownPolicy() {
        for (String policy : java.util.List.of("PricesAverage", "LastPrice")) {
            var env = settings();
            var options = new JSONObject(env.get("ERP_RUN_OPTIONS")).put("cost_policy", policy);
            env.put("ERP_RUN_OPTIONS", options.toString());
            var choice = GitHubBusinessRun.selection(env);
            try {
                Assert.assertEquals(choice.business().costPolicy(), policy);
            } finally {
                choice.target().clearSecrets();
            }
        }
        var env = settings();
        env.put(
                "ERP_RUN_OPTIONS",
                new JSONObject(env.get("ERP_RUN_OPTIONS"))
                        .put("cost_policy", "unknown")
                        .toString());
        Assert.expectThrows(IllegalArgumentException.class, () -> GitHubBusinessRun.selection(env));
    }
}
