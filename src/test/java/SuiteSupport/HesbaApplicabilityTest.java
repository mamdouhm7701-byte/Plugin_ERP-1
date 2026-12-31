/* شرح الملف: يتأكد أن حسبة فقط هي اللي بتتشال منها حالات الشاشات المخفية. */
package SuiteSupport;

import Plugin_ERP.Util.HesbaProduct;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.json.JSONObject;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.*;

public class HesbaApplicabilityTest {
    private static XmlSuite suite(String... classes) {
        var suite = new XmlSuite();
        var test = new XmlTest(suite);
        test.setXmlClasses(
                new ArrayList<>(Arrays.stream(classes).map(c -> new XmlClass(c, false)).toList()));
        return suite;
    }

    @Test
    public void onlyHesbaHostsAreHesba() {
        Assert.assertTrue(HesbaProduct.isHesbaUrl("http://test.hesbaksa.com:15055"));
        Assert.assertTrue(HesbaProduct.isHesbaUrl("https://hesba.hesbaksa.com"));
        Assert.assertFalse(HesbaProduct.isHesbaUrl("http://test.plugin-erp.com:15055"));
        Assert.assertFalse(HesbaProduct.isHesbaUrl("https://nothesbaksa.com"));
    }

    @Test
    public void githubPreflightFiltersTheSelectedTargetBeforeBranchPreparation() throws Exception {
        Path output = Files.createTempDirectory("hesba-plan-");
        String hidden = "suites/modules/basic-data/account-groups-testng.xml";
        String visible = "suites/modules/basic-data/bank-testng.xml";
        var business = StudioSelections.draft(StudioSelectionsTest.input()).business();
        var target = BusinessRunTarget.configured("Test", "HesbaTestURL");
        var allHidden =
                new BusinessRunDialog.Selection(
                        business, "XML:" + hidden, "LocalHeadless", target, 3);
        Assert.expectThrows(
                IllegalArgumentException.class,
                () -> StudioHrRun.planRun(Path.of(""), allHidden, output.resolve("hidden"), true));
        var combined =
                new BusinessRunDialog.Selection(
                        business, "XML:" + hidden + "|" + visible, "LocalHeadless", target, 3);
        var methods =
                BusinessRegressionMatrix.methods(
                        StudioHrRun.planRun(
                                Path.of(""), combined, output.resolve("combined"), true));
        Assert.assertTrue(methods.stream().anyMatch(m -> m.contains("BankListFilterValuesTest")));
        Assert.assertFalse(methods.stream().anyMatch(m -> m.contains("AccountGroup")));
        var omitted =
                new JSONObject(
                                Files.readString(
                                        output.resolve("combined/activity-applicability.json")))
                        .getJSONArray("notApplicable");
        Assert.assertTrue(
                omitted.toList().stream()
                        .anyMatch(
                                item ->
                                        item instanceof Map<?, ?> row
                                                && "CoverageTest.AccountGroupsCoverageTest"
                                                        .equals(row.get("class"))
                                                && Boolean.FALSE.equals(
                                                        row.get("countsAsPassed"))));
        var plugin =
                new BusinessRunDialog.Selection(
                        business,
                        "XML:" + hidden,
                        "LocalHeadless",
                        new BusinessRunTarget("Cloud", "Demo", "https://example.invalid", "", null),
                        3);
        Assert.assertFalse(
                BusinessRegressionMatrix.methods(
                                StudioHrRun.planRun(
                                        Path.of(""), plugin, output.resolve("plugin"), true))
                        .isEmpty());
    }

    @Test
    public void everyHiddenEntryNamesAnExistingTest() throws Exception {
        for (String entry : HesbaApplicability.hidden(Path.of("")).keySet()) {
            var parts = entry.split("#");
            var type = Class.forName(parts[0], false, getClass().getClassLoader());
            if (parts.length == 2)
                Assert.assertTrue(
                        Arrays.stream(type.getMethods())
                                .anyMatch(m -> m.getName().equals(parts[1])),
                        entry);
        }
    }

    @Test
    public void hiddenScreensAreRemovedForHesbaOnly() {
        var plugin = suite("Purches.purchOrderTest", "StoreTest.StoreCodeFilterValuesTest");
        Assert.assertTrue(HesbaApplicability.apply(false, List.of(plugin)).isEmpty());
        Assert.assertEquals(plugin.getTests().getFirst().getXmlClasses().size(), 2);

        var hesba = suite("Purches.purchOrderTest", "StoreTest.StoreCodeFilterValuesTest");
        Assert.assertFalse(HesbaApplicability.apply(true, List.of(hesba)).isEmpty());
        var kept = hesba.getTests().getFirst().getXmlClasses();
        Assert.assertEquals(kept.size(), 1);
        var methods = BusinessLevelContracts.methods(kept.getFirst());
        Assert.assertFalse(methods.isEmpty());
        Assert.assertTrue(methods.stream().noneMatch(m -> m.contains("Manufacturing")));
    }
}
