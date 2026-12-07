/* شرح الملف: تحديد هل النتيجة عيب تطبيق أو اختبار أو مشكلة بيئة أو حالة لم تنفذ.
 * فائدته: يوضح أساس التصنيف ويترك الفشل غير المثبت للمراجعة دون تغيير نتيجة الاختبار.
 */
package Plugin_ERP.Util.Allur;

import java.util.Locale;

public final class OutcomeClassification {
    public enum Kind {
        APPLICATION_DEFECT("عيب تطبيق"),
        TEST_DEFECT("عيب اختبار"),
        ENVIRONMENT("مشكلة بيئة"),
        NOT_EXECUTED("حالة لم تُنفذ"),
        NEEDS_REVIEW("يحتاج مراجعة"),
        PASSED("ناجح");
        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public record Decision(Kind kind, String reason) {}

    private OutcomeClassification() {}

    public static Decision classify(
            String status, String message, String trace, String confirmedKind) {
        if ("skipped".equals(status))
            return new Decision(
                    Kind.NOT_EXECUTED,
                    Plugin_ERP.Util.CapacityFailure.matches(message)
                            ? "لم تنفذ الحالة لأن عائق سعة الترخيص أوقف بدء حالات جديدة؛ التنظيف مسموح."
                            : "لم تنفذ الحالة؛ راجع سبب التخطي والتجهيز ولا تعتبرها عيب تطبيق.");
        if ("passed".equals(status))
            return new Decision(
                    Kind.PASSED,
                    "نجحت الحالة في هذا التشغيل؛ إغلاق العيب السابق يحتاج مراجعة مستقلة.");
        String text =
                ((message == null ? "" : message) + "\n" + (trace == null ? "" : trace))
                        .toLowerCase(Locale.ROOT);
        if (text.contains("deadlocked") && text.contains("victim"))
            return new Decision(
                    Kind.ENVIRONMENT,
                    "قاعدة البيانات ألغت عملية بسبب تعارض أقفال؛ هذا عائق تنفيذ ولا يثبت فشل قاعدة العمل المختبرة.");
        if (Plugin_ERP.Util.CapacityFailure.matches(text))
            return new Decision(Kind.ENVIRONMENT, Plugin_ERP.Util.CapacityFailure.explanation());
        if (text.contains("transient failure")
                && text.contains("enableretryonfailure")
                && text.contains("usesqlserver"))
            return new Decision(
                    Kind.ENVIRONMENT,
                    "السيرفر أبلغ عن عطل SQL مؤقت أثناء التنفيذ أو التنظيف. احتفظ بسجل الاسترجاع؛ التصنيف لا يعني نجاح الحذف ولا يعيد العملية تلقائيًا.");
        if (text.contains("execution timeout expired")
                && text.contains("timeout period elapsed prior to completion of the operation"))
            return new Decision(
                    Kind.ENVIRONMENT,
                    "طلب البيانات وصل إلى السيرفر لكنه توقف بمهلة قاعدة البيانات. لا نكرر الحفظ أو الحذف تلقائيًا، ولا نعتبره اختلافًا مثبتًا في قاعدة العمل.");
        if (contains(
                text,
                "network error",
                "authentication_environment:",
                "connection refused",
                "connection reset",
                "unknownhostexception",
                "connectexception",
                "sockettimeoutexception",
                "sessionnotcreatedexception",
                "only supports chrome version",
                "browser_session_unavailable",
                "timed out receiving message from renderer",
                "tab crashed",
                "chrome not reachable",
                "invalid session id"))
            return new Decision(
                    Kind.ENVIRONMENT,
                    "دليل الخطأ يشير إلى اتصال أو توافق تشغيل المتصفح؛ لا يثبت خللًا في حسابات التطبيق.");
        String stack = trace == null ? "" : trace.stripLeading().toLowerCase(Locale.ROOT);
        if (text.contains("test_configuration:"))
            return new Decision(
                    Kind.TEST_DEFECT,
                    "إعدادات تشغيل الحالة غير مكتملة؛ اختر ملف البيزنس المطلوب قبل إعادة التشغيل. هذا لا يثبت عيب تطبيق.");
        if (text.contains("scenario_not_applicable:"))
            return new Decision(
                    Kind.TEST_DEFECT,
                    "خطوات الاختبار تطلب تغيير قيمة ثابتة في الشاشة؛ راجع سيناريو النشاط. لم تتخط الحالة ولم يتغير الحقل بالقوة.");
        boolean testNullFailure =
                stack.startsWith("java.lang.nullpointerexception")
                        && contains(
                                stack,
                                "at plugin_erp.",
                                "at suitesupport.",
                                "at invoice.",
                                "at purches.",
                                "at storetest.",
                                "at specialsalestest.",
                                "at testsupport.");
        if (contains(
                        text,
                        "invalidselectorexception",
                        "classcastexception",
                        "erpvue is not defined",
                        "noclassdeffounderror",
                        "classnotfoundexception",
                        "nosuchmethoderror")
                || testNullFailure)
            return new Decision(
                    Kind.TEST_DEFECT,
                    "التنفيذ توقف بخطأ في محدد العنصر أو تحميل الكود أو التعامل مع قيمة غير موجودة؛ راجع كود الاختبار.");
        if ("APPLICATION_DEFECT".equals(confirmedKind))
            return new Decision(
                    Kind.APPLICATION_DEFECT,
                    "الفشل طابق طريقة ورسالة عيب تطبيق مؤكد في سجل المتابعة.");
        if ("TEST_DEFECT".equals(confirmedKind))
            return new Decision(Kind.TEST_DEFECT, "الفشل طابق عيب اختبار مؤكد في سجل المتابعة.");
        if ("ENVIRONMENT".equals(confirmedKind))
            return new Decision(Kind.ENVIRONMENT, "الفشل طابق مشكلة بيئة مؤكدة في سجل المتابعة.");
        return new Decision(
                Kind.NEEDS_REVIEW,
                "اختلاف القيم أو انتهاء الانتظار أو تعذر الضغط وحده لا يحسم هل الخلل في التطبيق أم الاختبار أم البيئة.");
    }

    /** Source is separate from verdict: a failed response does not prove a business defect. */
    public record Source(String label, String evidence, String review) {
        public String summary() {
            return "تصنيف العطل: " + label + " — " + evidence + " المراجعة المطلوبة: " + review;
        }

        public String html() {
            return "<p><strong>تصنيف العطل: </strong>"
                    + label
                    + "</p><p><strong>أساس التصنيف: </strong>"
                    + evidence
                    + "</p><p><strong>المراجعة المطلوبة: </strong>"
                    + review
                    + "</p>";
        }
    }

    public static Source source(String message, String trace, String confirmedKind) {
        String text =
                ((message == null ? "" : message) + "\n" + (trace == null ? "" : trace))
                        .toLowerCase(Locale.ROOT);
        if (contains(
                text,
                "err_internet_disconnected",
                "err_name_not_resolved",
                "err_connection_refused",
                "network error",
                "authentication_environment:",
                "connection refused",
                "connection reset",
                "unknownhostexception",
                "connectexception",
                "sockettimeoutexception"))
            return new Source(
                    "خطأ في الاتصال",
                    "السجل يوضح تعطل الاتصال؛ لم يثبت وجود خطأ في حسابات البرنامج.",
                    "راجع اتصال الجهاز وعنوان الخدمة وإمكانية الوصول إليها.");
        if (contains(
                text,
                "sessionnotcreatedexception",
                "only supports chrome version",
                "browser_session_unavailable",
                "timed out receiving message from renderer",
                "tab crashed",
                "chrome not reachable",
                "invalid session id"))
            return new Source(
                    "خطأ في المتصفح",
                    "السجل يوضح تعطل جلسة المتصفح أو عدم توافق تشغيلها.",
                    "راجع حالة المتصفح وتوافقه مع أداة تشغيله قبل إعادة الحالة.");
        if (contains(text, "execution timeout expired", "deadlocked")
                || text.matches("(?s).*(?:status code|status|http)[^a-z0-9]{0,6}(5[0-9]{2})\\b.*"))
            return new Source(
                    "خطأ من الخادم",
                    "مسجل رد فاشل من الخادم أو عطل في قاعدة البيانات؛ السبب الداخلي يحتاج مراجعة.",
                    "راجع رقم الرد وعنوان الخدمة ورسالتها، ثم سجل الخادم لنفس الطلب.");
        if (text.matches("(?s).*(?:status code|status|http)[^a-z0-9]{0,6}(401|403)\\b.*"))
            return new Source(
                    "مشكلة دخول أو صلاحيات",
                    "الخدمة رفضت جلسة الدخول أو صلاحية الحساب.",
                    "راجع صلاحية الجلسة وصلاحيات الحساب على العملية المطلوبة.");
        if (text.contains("branch profile") && text.contains("mismatch")
                || contains(
                        text,
                        "origin or branch changed",
                        "ownership",
                        "refusing unrelated",
                        "pending fixture recovery"))
            return new Source(
                    "توقف للحماية أو تجهيز البيانات",
                    "الحماية لم تسمح باستكمال التنفيذ بالبيانات أو الإعدادات الحالية.",
                    "راجع إعدادات الفرع وملكية السجلات والتنظيف المعلق؛ لا تتجاوز الحماية.");
        Decision existing = classify("failed", message, trace, confirmedKind);
        if (existing.kind() == Kind.TEST_DEFECT)
            return new Source(
                    "خطأ في الاختبار",
                    existing.reason(),
                    "راجع كود الحالة وتجهيزها قبل إعادة التشغيل.");
        if (existing.kind() == Kind.APPLICATION_DEFECT)
            return new Source(
                    "خطأ مؤكد في البرنامج",
                    existing.reason(),
                    "راجع العيب المسجل مع المسؤول عن البرنامج وأعد اختباره بعد الإصلاح.");
        if (contains(text, "expected [", "cost difference", "quantity difference", "actual="))
            return new Source(
                    "اختلاف في نتيجة البرنامج — يحتاج مراجعة",
                    "النتيجة مختلفة عن المطلوب، لكن الاختلاف وحده لا يثبت عيبًا في البرنامج.",
                    "قارن المتوقع والفعلي بالبيانات والمستندات وإعدادات الضريبة والخصم، ثم راجع توقع الاختبار.");
        if (contains(
                text,
                "no such element",
                "nosuchelementexception",
                "stale element",
                "element click intercepted",
                "timeoutexception",
                "expected condition failed"))
            return new Source(
                    "تعذر تنفيذ خطوة على الشاشة — يحتاج مراجعة",
                    "العنصر لم يظهر أو لم يمكن التعامل معه؛ لا يكفي ذلك لاتهام المتصفح أو البرنامج.",
                    "راجع صورة الخطوة وحالة الشاشة والعنصر المطلوب وتوقيت الانتظار في الاختبار.");
        return new Source(
                "مصدر العطل غير محسوم — يحتاج مراجعة",
                "الأدلة الحالية لا تكفي لتحديد مصدر مؤكد.",
                "راجع آخر خطوة ورسالة العطل والطلبات المسجلة قبل تحديد الجهة المسؤولة.");
    }

    private static boolean contains(String text, String... markers) {
        for (String marker : markers) if (text.contains(marker)) return true;
        return false;
    }
}
