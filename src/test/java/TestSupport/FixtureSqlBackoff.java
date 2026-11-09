/* شرح الملف: يترك مهلة قصيرة فقط عند خطأ SQL مؤقت معروف، داخل عدد محاولات التنظيف الحالي، ثم يترك قراءة النتيجة والملكية قبل أي حذف جديد. */
package TestSupport;

import java.util.Locale;
import java.util.function.LongConsumer;

final class FixtureSqlBackoff {
    private FixtureSqlBackoff() {}

    static void beforeReadback(AssertionError failure, int attempt) {
        beforeReadback(
                failure,
                attempt,
                millis -> {
                    try {
                        Thread.sleep(millis);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(
                                "Cleanup retry interrupted; recovery journal retained",
                                interrupted);
                    }
                });
    }

    static void beforeReadback(AssertionError failure, int attempt, LongConsumer pause) {
        if (attempt < 1
                || attempt >= 3
                || !(failure instanceof FixtureApiFailure api)
                || api.status != 500) return;
        String message = String.valueOf(api.getMessage()).toLowerCase(Locale.ROOT);
        boolean transientSql =
                message.contains("enableretryonfailure")
                        || message.contains("transient failure")
                        || (message.contains("deadlock") && message.contains("victim"));
        if (!transientSql) return;
        FixtureCleanupTiming.measure("retryBackoff", () -> pause.accept(250L * attempt));
    }
}
