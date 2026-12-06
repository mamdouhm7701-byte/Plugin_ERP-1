/* شرح الملف: تحويل سبب توقف الشاشة إلى جملة مفهومة مع إبقاء الخطأ الأصلي للمراجعة.
 * فائدته: يوضح ما لم يكتمل دون افتراض أن السبب عيب في البرنامج.
 */
package Plugin_ERP.Util.Allur;

import java.util.Locale;

public final class ReadableFailure {
    private static final java.util.regex.Pattern TESTNG_VALUES =
            java.util.regex.Pattern.compile(
                    "expected \\[(.*?)\\] but found \\[(.*)\\]",
                    java.util.regex.Pattern.CASE_INSENSITIVE);

    private ReadableFailure() {}

    public static String describe(String message, String step) {
        String raw = message == null ? "" : message;
        if (raw.startsWith("الأرقام غير مطابقة في ")) return comparisonLines(raw);
        if (raw.startsWith("The following asserts failed:"))
            return "تفاصيل التحققات اللي فشلت\n"
                    + comparisonLines(raw.substring("The following asserts failed:".length()));
        String text = raw.toLowerCase(Locale.ROOT);
        if (text.contains("err_internet_disconnected")
                || text.contains("branch profile") && text.contains("mismatch")
                || text.contains("branch settings save was not confirmed"))
            return DirectFailureReason.explain(raw, "");
        String action = step == null || step.isBlank() ? "الخطوة المطلوبة" : step;
        if (text.contains("browser_session_unavailable")
                || text.contains("timed out receiving message from renderer"))
            return "المتصفح توقف عن الاستجابة؛ لم تكتمل الخطوة. احتفظ بسجلات البيانات للتنظيف ولا تعتبرها نتيجة بيزنس.";
        if (Plugin_ERP.Util.CapacityFailure.matches(raw))
            return Plugin_ERP.Util.CapacityFailure.explanation();
        if (text.contains("element click intercepted"))
            return "تعذر الضغط أثناء «" + action + "»: يوجد عنصر آخر يغطي مكان الضغط.";
        if (text.contains("stale element"))
            return "تغير محتوى الشاشة أثناء «" + action + "» قبل اكتمال التعامل معه.";
        if (text.contains("no such element"))
            return "لم يظهر العنصر المطلوب لإكمال «" + action + "».";
        if (text.contains("expected condition failed") || text.contains("timeoutexception"))
            return "انتهت مهلة الانتظار ولم يكتمل «"
                    + action
                    + "». راجع صورة الشاشة والطلب المسجل؛ انتهاء الانتظار وحده لا يحدد السبب.";
        if (text.contains("network error")
                || text.contains("connection refused")
                || text.contains("connection reset"))
            return "تعذر الاتصال بالخدمة أثناء «" + action + "».";
        String first =
                raw.lines()
                        .map(ReadableFailure::plainComparison)
                        .findFirst()
                        .orElse("لم يسجل سبب التوقف.");
        return first.length() > 500 ? first.substring(0, 500) + "…" : first;
    }

    private static String comparisonLines(String message) {
        return message.lines()
                .map(String::strip)
                .filter(line -> !line.isBlank() && !line.startsWith("OUTCOME:"))
                .limit(12)
                .map(ReadableFailure::plainComparison)
                .map(line -> line.length() > 300 ? line.substring(0, 300) + "…" : line)
                .collect(java.util.stream.Collectors.joining("\n"));
    }

    private static String plainComparison(String line) {
        var match = TESTNG_VALUES.matcher(line);
        return match.find()
                ? line.substring(0, match.start())
                        + "المتوقع "
                        + match.group(1)
                        + "، الفعلي "
                        + match.group(2)
                        + line.substring(match.end())
                : line;
    }

    static String invoicePolicy(ReviewJson.JSONObject test) {
        String tax = "", discount = "";
        var parameters = test.optJSONArray("parameters");
        if (parameters == null) return "";
        for (int i = 0; i < parameters.length(); i++) {
            var parameter = parameters.getJSONObject(i);
            String value = parameter.optString("value");
            if (parameter.optString("name").equals("reviewTaxPolicy"))
                tax =
                        switch (value) {
                            case "NetBased" -> "ضريبة على الصافي";
                            case "ItemBased" -> "ضريبة على الأصناف";
                            case "PriceIncluded" -> "السعر شامل الضريبة";
                            default -> "";
                        };
            if (parameter.optString("name").equals("reviewDiscountLevel"))
                discount =
                        switch (value) {
                            case "Transaction" -> "خصم الحركة";
                            case "Items" -> "خصم الأصناف";
                            default -> "";
                        };
        }
        return String.join(
                " · ",
                java.util.stream.Stream.of(tax, discount).filter(v -> !v.isBlank()).toList());
    }
}
