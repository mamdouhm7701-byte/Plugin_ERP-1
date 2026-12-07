/* شرح الملف: يثبت أن تشغيل GitHub يقرأ الاختيارات كاملة والأسرار من البيئة فقط، ويرفض أي اختيار غير صالح قبل تجهيز الفرع. */
package SuiteSupport;

import java.util.*;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class GitHubBusinessRunTest {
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
