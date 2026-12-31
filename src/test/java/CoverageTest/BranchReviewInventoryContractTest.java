package CoverageTest;

import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.BranchProfiles.BranchSnapshot;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class BranchReviewInventoryContractTest {
    private static final BranchSnapshot CURRENT =
            new BranchSnapshot(
                    "http://test.example:15055",
                    "owned",
                    ActivityType.PUBLIC,
                    DiscountLevel.ITEMS,
                    TaxPolicy.ITEM_BASED,
                    StocktakingMethod.CONTINUOUS);

    private JSONObject row() {
        return new JSONObject(CURRENT.fields())
                .put("current", true)
                .put("index", 1)
                .put("costPricePolicy", "LastPrice");
    }

    private JSONObject inventory(JSONObject row) {
        return new JSONObject().put("rows", new JSONArray().put(row)).put("total", 1);
    }

    @Test
    public void incompletePageOrMissingSelectedBranchCannotPass() {
        BranchReviewInventory.verify(inventory(row()), CURRENT);
        Assert.expectThrows(
                AssertionError.class,
                () -> BranchReviewInventory.verify(inventory(row()).put("total", 2), CURRENT));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        BranchReviewInventory.verify(
                                inventory(row().put("current", false)), CURRENT));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        BranchReviewInventory.verify(
                                inventory(row().put("taxPolicy", "NetBased")), CURRENT));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        BranchReviewInventory.verify(
                                inventory(row().put("costPricePolicy", "")), CURRENT));
    }

    @Test
    public void missingFieldsAreNotTreatedAsDisabled() {
        var fields = Map.of("enableCostCenters", "ERP-1818");
        Map<String, Object> disabled = Map.of("enableCostCenters", false);
        BranchReviewInventory.compare(disabled, disabled, fields);
        Assert.expectThrows(
                AssertionError.class,
                () -> BranchReviewInventory.compare(disabled, Map.of(), fields));
        Assert.expectThrows(
                AssertionError.class,
                () -> BranchReviewInventory.compare(Map.of(), Map.of(), fields));
        Assert.expectThrows(
                AssertionError.class,
                () ->
                        BranchReviewInventory.compare(
                                disabled, Map.of("enableCostCenters", true), fields));
    }

    @Test
    public void currentReviewMetadataHasDistinctFieldsAndReportDestinations() throws Exception {
        var names = new HashSet<String>();
        var tabs = new HashSet<String>();
        var ids = new HashSet<String>();
        for (Object value :
                new JSONArray(Files.readString(Path.of("docs/testing/test-branch-fields.json")))) {
            var field = (JSONObject) value;
            Assert.assertTrue(names.add(field.getString("field")));
            Assert.assertTrue(field.getString("case").matches("ERP-[0-9]{4}"));
        }
        Assert.assertEquals(names.size(), 41);
        for (Object value :
                new JSONObject(Files.readString(Path.of("docs/testing/report-tab-reference.json")))
                        .getJSONArray("reports")) {
            var tab = (JSONObject) value;
            Assert.assertTrue(tab.getString("route").matches("[a-z-]+"));
            Assert.assertTrue(tabs.add(tab.getString("route") + "/" + tab.getString("title")));
            Assert.assertTrue(ids.add(tab.getString("id")));
        }
        Assert.assertEquals(tabs.size(), 78);
    }
}
