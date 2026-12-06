package Plugin_ERP.Util.Allur;

import java.util.Locale;

/** Evidence-based Arabic summaries. Original exceptions/statuses remain unchanged. */
public final class DirectFailureReason {
    private DirectFailureReason() {}

    public static String explain(String message, String trace) {
        String text =
                ((message == null ? "" : message) + "\n" + (trace == null ? "" : trace))
                        .toLowerCase(Locale.ROOT);
        if (text.contains("err_internet_disconnected"))
            return "المتصفح أبلغ أن الاتصال بالإنترنت انقطع، فلم يقدر يفتح البرنامج أو يكمل الطلب.";
        if (text.contains("err_name_not_resolved") || text.contains("unknownhostexception"))
            return "الجهاز لم يستطع الوصول لعنوان الخدمة؛ تعذر معرفة عنوان الخادم.";
        if (text.contains("connection refused") || text.contains("err_connection_refused"))
            return "تعذر فتح الاتصال: الخادم رفض الاتصال على العنوان المطلوب.";
        if (text.contains("not applicable to the selected cost policy"))
            return "الحالة تحتاج طريقة تكلفة مختلفة عن المختارة؛ لم تُنفذ ولا تُحسب ناجحة. شغّلها منفصلة بالإعداد المناسب.";
        if (text.contains("branch cost policy differs")
                || text.contains("persisted cost policy does not match"))
            return "طريقة التكلفة الفعلية مختلفة عن الاختيار المحفوظ للرن؛ الحماية أوقفت التنفيذ ولم تغيّر إعداد الفرع.";
        if (text.contains("branch direct sales/purchases differ")
                || text.contains("persisted direct sales/purchases do not match"))
            return "وضع المبيعات أو المشتريات الفعلي مختلف عن اختيار المباشر وغير المباشر للرن؛ الحماية أوقفت التنفيذ.";
        if (text.contains("branch profile") && text.contains("mismatch")) {
            if (text.contains("taxpolicy"))
                return "طريقة الضريبة الموجودة في الفرع مختلفة عن المطلوبة للتجربة؛ الحماية أوقفت الخطوات قبل استخدام إعدادات غلط.";
            if (text.contains("discountlevel"))
                return "نوع الخصم الموجود في الفرع مختلف عن المطلوب للتجربة؛ الحماية منعت استكمال الحالة.";
            return "إعدادات الفرع الفعلية مختلفة عن إعدادات التجربة؛ الحماية منعت استكمال الحالة.";
        }
        if (text.contains("origin or branch changed")
                || text.contains("ownership")
                || text.contains("refusing unrelated"))
            return "تعذر التأكد أن السجل يخص الاختبار وفي الفرع الصحيح؛ الحماية رفضت التعامل معه.";
        if (text.contains("branch settings save was not confirmed"))
            return "لم يصل تأكيد حفظ إعدادات الفرع خلال وقت الانتظار؛ لا يمكن اعتبار الإعدادات اتغيرت بنجاح.";
        if (text.contains("execution timeout expired"))
            return "الطلب وصل للخادم، لكن قاعدة البيانات لم تكمل تنفيذه قبل انتهاء المهلة.";
        if (text.contains("fixture delete") && text.contains("500"))
            return "طلب حذف بيانات الاختبار رجع بخطأ داخلي من الخادم؛ الحذف غير مؤكد وسجلات الاسترجاع محفوظة.";
        if (text.contains("deadlocked") && text.contains("victim"))
            return "قاعدة البيانات ألغت الطلب بسبب تعارض بين عمليتين على نفس البيانات.";
        if (text.contains("browser_session_unavailable")
                || text.contains("invalid session id")
                || text.contains("tab crashed"))
            return "جلسة المتصفح اتقفلت أو توقفت عن العمل، لذلك لم تكتمل الخطوة.";
        if (text.contains("element click intercepted"))
            return "عنصر آخر ظاهر على الشاشة غطّى الزر ومنع الضغط عليه.";
        if (text.contains("no such element") || text.contains("nosuchelementexception"))
            return "العنصر المطلوب لم يظهر على الشاشة، فلم يستطع الاختبار تنفيذ الخطوة.";
        if (text.contains("stale element"))
            return "الشاشة اتحدثت، والعنصر الذي كان الاختبار يتعامل معه لم يعد موجودًا بنفس حالته.";
        if (text.contains("status\":403")
                || text.contains("status: 403")
                || text.contains("status code 403"))
            return "الخدمة رفضت الطلب لأن الحساب لا يملك الصلاحية المطلوبة.";
        if (text.contains("status\":401")
                || text.contains("status: 401")
                || text.contains("status code 401"))
            return "الخدمة لم تقبل جلسة الدخول الحالية، ويحتاج الطلب إلى جلسة صالحة.";
        if (text.contains("fixture cleanup failed")
                || text.contains("owned branch cleanup")
                || text.contains("pending fixture recovery"))
            return "لم يتأكد حذف كل بيانات الاختبار؛ تم الاحتفاظ بسجلاتها للمراجعة بدل اعتبار التنظيف ناجحًا.";
        if (text.contains("expected [") && text.contains("but found [")
                || text.contains("quantity difference")
                || text.contains("cost difference"))
            return "النتيجة الفعلية مختلفة عن النتيجة المطلوبة. القيم المسجلة موضحة في المقارنة، ولا يكفي الاختلاف وحده لتحديد مصدر الخطأ.";
        if (text.contains("timeoutexception") || text.contains("expected condition failed"))
            return "انتهى وقت الانتظار قبل ظهور النتيجة المطلوبة. لم يتحدد السبب الأصلي من رسالة الانتظار وحدها.";
        if (text.contains("network error") || text.contains("connection reset"))
            return "الاتصال بالخدمة تعطل أثناء الطلب، ولم تكتمل الاستجابة المطلوبة.";
        if (text.contains("تم طلب إيقاف"))
            return "تم طلب إيقاف التشغيل؛ لم تبدأ الحالة التالية حتى يكتمل التنظيف.";
        return "التنفيذ توقف، لكن الأدلة المسجلة لا تكفي لتحديد السبب بدقة. راجع الطلب الذي فشل وصورة الخطوة؛ لم نفترض سببًا غير مؤكد.";
    }

    public static String html(String message, String trace) {
        return html(message, trace, "");
    }

    public static String html(String message, String trace, String confirmedKind) {
        return "<section dir=\"rtl\" lang=\"ar\" style=\"padding:16px;border:1px solid #e6bcbc;margin:16px 0;line-height:2\"><h2>وقفنا ليه؟</h2><p>"
                + explain(message, trace)
                + "</p>"
                + OutcomeClassification.source(message, trace, confirmedKind).html()
                + "</section>";
    }
}
