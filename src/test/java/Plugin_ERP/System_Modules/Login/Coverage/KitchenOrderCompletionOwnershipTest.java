package Plugin_ERP.System_Modules.Login.Coverage;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

public final class KitchenOrderCompletionOwnershipTest {
    private Map<String, Object> projection(String id, String code, Object line) {
        return Map.of("id", id, "code", code, "lines", List.of(line));
    }

    @Test
    public void projectedOrderRequiresIndependentDetailOwnershipEvenWhenEveryListedFieldMatches() {
        var listed =
                Map.<String, Object>of(
                        "id",
                        "owned-id",
                        "code",
                        "1",
                        "notes",
                        "QA-SP-owned",
                        "lines",
                        List.of(Map.of("itemId", "owned-item")));
        Assert.assertTrue(
                KitchenOrderCompletionPage.ownedMetadata(
                        listed, "owned-id", "1", "QA-SP-owned", "owned-item", true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        listed, "owned-id", "1", "QA-SP-owned", "owned-item", false));
    }

    @Test
    public void
            omittedKitchenProjectionFieldsRequirePositiveDetailsAndNeverPermitConflictingIdentity() {
        var minimal = projection("owned-id", "1", Map.of("lineSerial", 1));
        Assert.assertTrue(
                KitchenOrderCompletionPage.ownedMetadata(
                        minimal, "owned-id", "1", "QA-SP-owned", "owned-item", true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        minimal, "owned-id", "1", "QA-SP-owned", "owned-item", false));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        minimal, "other-id", "1", "QA-SP-owned", "owned-item", true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        minimal, "owned-id", "2", "QA-SP-owned", "owned-item", true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        projection("owned-id", "1", Map.of("itemId", "foreign-item")),
                        "owned-id",
                        "1",
                        "QA-SP-owned",
                        "owned-item",
                        true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        Map.of(
                                "id",
                                "owned-id",
                                "code",
                                "1",
                                "notes",
                                "foreign-marker",
                                "lines",
                                List.of(Map.of("itemId", "owned-item"))),
                        "owned-id",
                        "1",
                        "QA-SP-owned",
                        "owned-item",
                        true));
        Assert.assertFalse(
                KitchenOrderCompletionPage.ownedMetadata(
                        Map.of("id", "owned-id", "code", "1", "lines", List.of()),
                        "owned-id",
                        "1",
                        "QA-SP-owned",
                        "owned-item",
                        true));
    }
}
