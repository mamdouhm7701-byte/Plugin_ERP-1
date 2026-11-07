/* شرح الملف: يراجع حصر التهدئة في أعطال SQL المؤقتة، من غير زيادة عدد المحاولات أو إخفاء رفض الصلاحيات وأخطاء التطبيق الأخرى. */
package TestSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class FixtureSqlBackoffTest {
    @Test
    public void onlyRecognizedSqlFailuresReceiveTwoBoundedDelays() {
        var pauses = new ArrayList<Long>();
        var sql =
                new FixtureApiFailure(
                        500,
                        "An exception likely due to a transient failure. EnableRetryOnFailure");
        for (int attempt = 1; attempt <= 3; attempt++)
            FixtureSqlBackoff.beforeReadback(sql, attempt, pauses::add);
        Assert.assertEquals(pauses, List.of(250L, 500L));
        FixtureSqlBackoff.beforeReadback(
                new FixtureApiFailure(500, "deadlock victim"), 1, pauses::add);
        Assert.assertEquals(pauses, List.of(250L, 500L, 250L));
    }

    @Test
    public void permissionValidationUnknownServerAndTimeoutFailuresNeverAddDelay() {
        var pauses = new ArrayList<Long>();
        for (var failure :
                List.of(
                        new FixtureApiFailure(403, "transient failure"),
                        new FixtureApiFailure(400, "linked record"),
                        new FixtureApiFailure(500, "entity save failed"),
                        new AssertionError("Delete response timed out")))
            FixtureSqlBackoff.beforeReadback(failure, 1, pauses::add);
        Assert.assertTrue(pauses.isEmpty());
    }
}
