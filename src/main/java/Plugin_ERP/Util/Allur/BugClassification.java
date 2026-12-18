/* شرح الملف: يصنّف فشل التشغيل بأدلة مستقلة ولا يؤكد عيب تطبيق من رسالة الفشل وحدها. */
package Plugin_ERP.Util.Allur;

import java.util.Locale;

public final class BugClassification {
    public enum Kind {
        CONFIRMED_APPLICATION("عيب تطبيق مؤكد"),
        SUSPECTED_APPLICATION("عيب تطبيق مشتبه"),
        AUTOMATION("مشكلة كود الأتمتة"),
        ENVIRONMENT("مشكلة بيئة أو اتصال"),
        TEST_DATA("مشكلة بيانات اختبار"),
        CONFIGURATION("عدم تطابق إعداد أو نشاط"),
        SETUP("فشل تجهيز"),
        CLEANUP("فشل تنظيف"),
        UNKNOWN("غير محسوم — يحتاج تحقيق");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public record Decision(Kind kind, String reason, String verification) {}

    private BugClassification() {}

    public static Decision classify(
            String status,
            String message,
            String trace,
            String confirmedKind,
            boolean configuration,
            boolean cleanup) {
        if (configuration)
            return new Decision(
                    cleanup ? Kind.CLEANUP : Kind.SETUP,
                    cleanup
                            ? "فشل مسجل في خطوة تنظيف بعد انتهاء الحالة أو أثناء إنهائها."
                            : "فشل مسجل في تجهيز التشغيل قبل اكتمال الحالة.",
                    "يحتاج مراجعة");
        var existing = OutcomeClassification.classify(status, message, trace, confirmedKind);
        String text =
                ((message == null ? "" : message) + "\n" + (trace == null ? "" : trace))
                        .toLowerCase(Locale.ROOT);
        if (existing.kind() == OutcomeClassification.Kind.APPLICATION_DEFECT)
            return new Decision(
                    Kind.CONFIRMED_APPLICATION, existing.reason(), "مؤكد من سجل المتابعة");
        if (existing.kind() == OutcomeClassification.Kind.ENVIRONMENT)
            return new Decision(Kind.ENVIRONMENT, existing.reason(), "يحتاج مراجعة");
        if (contains(
                text,
                "test_configuration:",
                "scenario_not_applicable:",
                "branch profile",
                "cost policy",
                "direct sales/purchases"))
            return new Decision(
                    Kind.CONFIGURATION,
                    "التنفيذ توقف بسبب إعداد تشغيل أو نشاط غير متوافق؛ هذا لا يثبت عيب تطبيق.",
                    "يحتاج مراجعة");
        if (contains(
                text,
                "test data",
                "fixture data",
                "بيانات التجربة غير",
                "missing fixture",
                "invalid fixture"))
            return new Decision(
                    Kind.TEST_DATA,
                    "الدليل يشير إلى بيانات اختبار غير صالحة أو ناقصة.",
                    "يحتاج مراجعة");
        if (existing.kind() == OutcomeClassification.Kind.TEST_DEFECT)
            return new Decision(Kind.AUTOMATION, existing.reason(), "يحتاج مراجعة");
        if (contains(
                        text,
                        "expected [",
                        "الأرقام غير مطابقة",
                        "cost difference",
                        "quantity difference")
                && !contains(
                        text,
                        "timeout",
                        "no such element",
                        "nosuchelement",
                        "stale element",
                        "click intercepted"))
            return new Decision(
                    Kind.SUSPECTED_APPLICATION,
                    "ظهرت مقارنة قيم مختلفة، لكن الاختلاف وحده لا يكفي لتأكيد عيب التطبيق.",
                    "مشتبه — يحتاج تحقق مستقل");
        return new Decision(
                Kind.UNKNOWN,
                "الأدلة الحالية لا تكفي لتحديد المصدر. فشل الانتظار أو العنصر لا يؤكد عيب تطبيق.",
                "يحتاج تحقيق");
    }

    public static Kind parse(String value) {
        if (value == null || value.isBlank()) return Kind.UNKNOWN;
        for (Kind kind : Kind.values())
            if (kind.name().equals(value) || kind.label().equals(value)) return kind;
        throw new IllegalArgumentException("تصنيف غير معروف");
    }

    private static boolean contains(String text, String... markers) {
        for (String marker : markers) if (text.contains(marker)) return true;
        return false;
    }
}
