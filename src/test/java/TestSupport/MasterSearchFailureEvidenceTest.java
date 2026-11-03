/* شرح الملف: يتأكد أن تصنيف فشل البحث يشترط وصول العبارة إلى حقل واحد وجدول واحد انتهى تحميله؛ يرفض التصنيف عند اختلاف العبارة أو وجود تحميل أو أكثر من جدول. */
package TestSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class MasterSearchFailureEvidenceTest {
    private Map<String, Object> state() {
        return new HashMap<>(
                Map.of(
                        "tableCount",
                        1L,
                        "inputCount",
                        1L,
                        "input",
                        "owned-query",
                        "filter",
                        "owned-query",
                        "busy",
                        false));
    }

    @Test
    public void requiresMatchingNativeInputIdleTableAndNonBlankQuery() {
        Assert.assertTrue(
                MasterSearchFailureEvidence.filterReachedIdleTable(state(), "owned-query"));
        for (var change :
                Map.of(
                                "input",
                                "wrong",
                                "filter",
                                "wrong",
                                "busy",
                                true,
                                "tableCount",
                                2L,
                                "inputCount",
                                0L)
                        .entrySet()) {
            var state = state();
            state.put(change.getKey(), change.getValue());
            Assert.assertFalse(
                    MasterSearchFailureEvidence.filterReachedIdleTable(state, "owned-query"),
                    change.getKey());
        }
        Assert.assertFalse(MasterSearchFailureEvidence.filterReachedIdleTable(state(), ""));
        Assert.assertFalse(MasterSearchFailureEvidence.filterReachedIdleTable(state(), null));
        Assert.assertFalse(
                MasterSearchFailureEvidence.filterReachedIdleTable(Map.of(), "owned-query"));
    }
}
