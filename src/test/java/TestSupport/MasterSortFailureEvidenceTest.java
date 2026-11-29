/* شرح الملف: يرفض تصنيف اختلاف الترتيب كعيب تطبيق عند غياب سجل أو اختلاف اتجاه العمود، ويقبله فقط عند بقاء نفس الأكواد بترتيب مخالف رغم اتجاه العمود الصحيح. */
package TestSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class MasterSortFailureEvidenceTest {
    @Test
    public void foreignRowsDoNotHideWrongOwnedOrderOrTurnMissingAndDuplicateRowsIntoSuccess() {
        var wrong = state();
        wrong.put("actualCodes", List.of("2", "9", "1"));
        var scoped = MasterSortFailureEvidence.withOwnedCodeScope(wrong);
        Assert.assertEquals(scoped.get("allVisibleCodes"), List.of("2", "9", "1"));
        Assert.assertEquals(scoped.get("actualCodes"), List.of("2", "1"));
        Assert.assertTrue(MasterSortFailureEvidence.indicatesIgnoredOrder(scoped));
        for (var rows :
                List.of(List.of("9", "1", "2"), List.of("9", "2"), List.of("2", "9", "1", "1"))) {
            var candidate = state();
            candidate.put("actualCodes", rows);
            Assert.assertFalse(
                    MasterSortFailureEvidence.indicatesIgnoredOrder(
                            MasterSortFailureEvidence.withOwnedCodeScope(candidate)));
        }
    }

    private Map<String, Object> state() {
        return new HashMap<>(
                Map.of(
                        "headerCount",
                        1L,
                        "direction",
                        "ascending",
                        "expectedDirection",
                        "ascending",
                        "expectedCodes",
                        List.of("1", "2"),
                        "actualCodes",
                        List.of("2", "1")));
    }

    @Test
    public void requiresSameCompleteCodeSetCorrectHeaderDirectionAndDifferentOrder() {
        Assert.assertTrue(MasterSortFailureEvidence.indicatesIgnoredOrder(state()));
        for (var change :
                Map.of(
                                "headerCount",
                                2,
                                "direction",
                                "descending",
                                "actualCodes",
                                List.of("1"),
                                "expectedDirection",
                                "none")
                        .entrySet()) {
            var state = state();
            state.put(change.getKey(), change.getValue());
            Assert.assertFalse(
                    MasterSortFailureEvidence.indicatesIgnoredOrder(state), change.getKey());
        }
        var correct = state();
        correct.put("actualCodes", List.of("1", "2"));
        Assert.assertFalse(MasterSortFailureEvidence.indicatesIgnoredOrder(correct));
        var duplicate = state();
        duplicate.put("actualCodes", List.of("1", "1"));
        Assert.assertFalse(MasterSortFailureEvidence.indicatesIgnoredOrder(duplicate));
        Assert.assertFalse(MasterSortFailureEvidence.indicatesIgnoredOrder(Map.of()));
    }
}
