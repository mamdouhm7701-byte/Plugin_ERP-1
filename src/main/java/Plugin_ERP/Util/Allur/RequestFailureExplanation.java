package Plugin_ERP.Util.Allur;

import java.util.*;

/** Human explanation of captured failure facts. Never infers an unrecorded response. */
public final class RequestFailureExplanation {
    private RequestFailureExplanation() {}

    public static String meaning(int status) {
        return switch (status) {
            case 400 -> "الخدمة رفضت بيانات الطلب؛ راجع رسالة الرد لمعرفة البيانات غير المقبولة.";
            case 401 -> "الخدمة لم تقبل جلسة الدخول الحالية.";
            case 403 -> "الحساب لا يملك صلاحية تنفيذ الطلب.";
            case 404 -> "الخدمة أو السجل المطلوب غير موجود على العنوان المسجل.";
            case 409 -> "الخدمة رفضت الطلب بسبب تعارض مع حالة البيانات الحالية.";
            case 422 -> "بيانات الطلب وصلت، لكن الخدمة رفضتها أثناء المراجعة.";
            case 429 -> "الخدمة رفضت طلبات إضافية مؤقتًا بسبب كثرة الطلبات.";
            case 500 ->
                    "حصل خطأ داخل الخادم أثناء تنفيذ الطلب؛ رقم الخطأ وحده لا يحدد سببه الداخلي.";
            case 502, 503, 504 -> "الخدمة غير متاحة أو لم يصل ردها في الوقت المطلوب.";
            default -> "الخدمة رجعت ردًا غير ناجح؛ راجع الرقم ورسالة الرد المسجلين.";
        };
    }

    public static List<Map<String, Object>> fromRecordedText(String text) {
        if (text == null) return List.of();
        var endpoint =
                java.util.regex.Pattern.compile(
                                "Fixture (get|create|update|delete) ([A-Za-z][A-Za-z0-9/-]*):")
                        .matcher(text);
        var code =
                java.util.regex.Pattern.compile(
                                "(?:status.{0,3}[:=]\\s*|status code )(4[0-9]{2}|5[0-9]{2})",
                                java.util.regex.Pattern.CASE_INSENSITIVE)
                        .matcher(text);
        if (!endpoint.find() || !code.find()) return List.of();
        String method =
                switch (endpoint.group(1)) {
                    case "create" -> "CREATE";
                    case "update" -> "UPDATE";
                    case "delete" -> "DELETE";
                    default -> "GET";
                };
        return List.of(
                Map.of(
                        "method",
                        method,
                        "path",
                        "/" + endpoint.group(2),
                        "status",
                        Integer.parseInt(code.group(1)),
                        "message",
                        "",
                        "source",
                        "recorded-text"));
    }

    public static String html(List<Map<String, Object>> rows) {
        var out =
                new StringBuilder(
                        "<section dir=\"rtl\" lang=\"ar\" style=\"line-height:2;margin:20px 0\"><h2>تفاصيل الطلب الفاشل</h2>");
        if (rows.isEmpty())
            return out.append(
                            "<p>لم يُسجّل طلب فاشل لهذه الحالة. اسم الخدمة ورقم الخطأ غير مسجلين؛ سبب التوقف قد يكون في الشاشة أو الاتصال قبل وصول رد.</p></section>")
                    .toString();
        out.append(
                "<p>دي ردود فاشلة اتسجلت أثناء الحالة. وجودها لا يثبت وحده أن كل رد هو السبب المباشر للتوقف.</p><ol>");
        for (var row : rows) {
            int status = ((Number) row.get("status")).intValue();
            out.append("<li style=\"margin-bottom:20px\"><p><strong>عنوان الخدمة: </strong><bdi>")
                    .append(escape(Objects.toString(row.get("path"), "غير مسجل")))
                    .append("</bdi></p>");
            out.append("<p><strong>مصدر المعلومة: </strong>")
                    .append(
                            "recorded-text".equals(row.get("source"))
                                    ? "رسالة العطل المسجلة؛ عنوان الخدمة المختصر كما ورد فيها، وليس عنوانًا كاملًا التقطه المتصفح."
                                    : "رد الطلب المسجل من المتصفح أثناء الحالة.")
                    .append("</p>");
            out.append("<p><strong>تصنيف رد الخدمة: </strong>")
                    .append(
                            status >= 500
                                    ? "خطأ من الخادم؛ يحتاج مراجعة الخدمة."
                                    : status == 401 || status == 403
                                            ? "مشكلة دخول أو صلاحيات؛ تحتاج مراجعة الحساب."
                                            : "طلب مرفوض؛ يحتاج مراجعة البيانات وقواعد الخدمة، وليس دليلًا وحده على عيب في البرنامج.")
                    .append("</p>");
            String method = Objects.toString(row.get("method"), "");
            String action =
                    switch (method) {
                        case "GET" -> "قراءة البيانات";
                        case "POST", "CREATE" -> "إرسال البيانات";
                        case "PUT", "PATCH", "UPDATE" -> "تعديل البيانات";
                        case "DELETE" -> "حذف البيانات";
                        default -> "طلب بيانات";
                    };
            out.append("<p><strong>العملية: </strong>")
                    .append(action)
                    .append("</p><p><strong>رقم الخطأ: </strong>")
                    .append(status)
                    .append("</p><p><strong>معناه: </strong>")
                    .append(meaning(status))
                    .append("</p>");
            String message = Objects.toString(row.get("message"), "");
            if (!message.isBlank())
                out.append("<details><summary>رسالة الخدمة كما وصلت</summary><p>")
                        .append(escape(message))
                        .append("</p></details>");
            out.append("</li>");
        }
        return out.append("</ol></section>").toString();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
