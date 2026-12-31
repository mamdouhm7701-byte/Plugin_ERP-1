/* شرح الملف: قراءة شرح كل حالة وخطواتها ونتيجتها المطلوبة.
 */
package Plugin_ERP.Util.Allur;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

public final class ScenarioCaseDescriptions {
    private static final Map<String, CaseDetails> CASES = load();

    private ScenarioCaseDescriptions() {}

    public static String html(String className, String method) {
        CaseDetails details = CASES.get(className + "#" + method);
        // Both receipt-order classes inherit these unchanged StoreMovementScreenTest cases.
        if (details == null
                && className.equals("StoreTest.AdditionClosedPeriodTest")
                && method.startsWith("SM_"))
            details = CASES.get("StoreTest.AdditionOrderTest#" + method);
        if (details == null) return null;
        boolean cost =
                className.startsWith("Purches.CostV2")
                        || className.startsWith("StoreTest.CostV2")
                        || className.startsWith("CostCalculationV2.");
        return explanationHtml(details, cost);
    }

    private static String explanationHtml(CaseDetails details, boolean cost) {
        var out =
                new StringBuilder(
                        "<div lang=\"ar\" dir=\"rtl\" style=\"text-align:right;line-height:2;max-width:900px;padding:16px\">");
        listSection(out, "هدف التجربة", details.objective());
        listSection(out, "قبل ما تبدأ", details.preconditions());
        listSection(out, "بيانات التجربة", details.data());
        out.append("<h3 style=\"margin-top:28px\">خطوات التجربة</h3>");
        String group = "";
        for (String step : details.steps()) {
            String[] parts = step.split(" \\|\\| ", 3);
            if (parts.length != 3) {
                String[] old = step.split("النتيجة المطلوبة:", 2);
                parts =
                        new String[] {
                            "خطوات هذه الحالة", old[0].trim(), old.length == 2 ? old[1].trim() : ""
                        };
            }
            if (!group.equals(parts[0])) {
                if (!group.isEmpty()) out.append("</ol>");
                group = parts[0];
                if (!group.equals("خطوات هذه الحالة"))
                    out.append("<h4 style=\"margin-top:24px\">")
                            .append(escape(group))
                            .append("</h4>");
                out.append("<ol>");
            }
            out.append(
                            "<li style=\"margin-bottom:20px;padding:8px\"><div><strong>اعمل إيه؟</strong></div><div>")
                    .append(escape(parts[1]))
                    .append("</div>");
            if (!parts[2].isBlank())
                out.append(
                                "<div style=\"margin-top:8px\"><strong>المفروض يحصل إيه؟</strong></div><div>")
                        .append(escape(parts[2]))
                        .append("</div>");
            out.append("</li>");
        }
        if (!group.isEmpty()) out.append("</ol>");
        listSection(out, "النتيجة المطلوبة", details.expected());
        section(
                out,
                "إزاي تقرأ النتيجة؟",
                "الشرح ده بيقول التجربة المفروض تتعمل إزاي. النجاح أو الفشل بيتحدد من الخطوات اللي اتنفذت فعلًا والأرقام اللي ظهرت في التقرير.");
        if (cost)
            section(
                    out,
                    "دقة مقارنة التكلفة",
                    "بنقارن الكمية والتكلفة بالأرقام المطلوبة في كل حالة، من غير تجاهل أي فرق. بعد الحفظ بننتظر تحديث الرصيد لمدة محددة؛ لو الفرق مستمر، الحالة بتفشل.");
        if (!cost)
            section(
                    out,
                    "مراجعة الأرقام",
                    "الأرقام المطلوبة موضحة في الحالة. كميات الأصناف لازم تطابق المطلوب. المبالغ الكسرية تُراجع حسب طريقة التقريب المحددة في الاختبار؛ ظهور الشرح لا يعني نجاح المقارنة.");
        return out.append("</div>").toString();
    }

    private static void listSection(StringBuilder out, String title, String text) {
        out.append("<h3 style=\"margin-top:28px\">").append(escape(title)).append("</h3><ul>");
        for (String line : text.split("[؛;]"))
            if (!line.isBlank())
                out.append("<li style=\"margin-bottom:12px\">")
                        .append(escape(line.trim()))
                        .append("</li>");
        out.append("</ul>");
    }

    /** Presentation only: scope an explanation to this invocation, never mark it executed. */
    public static String scopedCostHtml(
            String className, String method, java.util.Set<Integer> ids) {
        var original = CASES.get(className + "#" + method);
        if (original == null) throw new IllegalArgumentException("Missing scenario explanation");
        java.util.function.Predicate<String> selected =
                text ->
                        ids.stream()
                                .anyMatch(
                                        id ->
                                                text.startsWith("الحالة " + id + " —")
                                                        || text.startsWith("الحالة " + id + ":"));
        var steps = original.steps().stream().filter(selected).toList();
        if (steps.isEmpty())
            throw new IllegalArgumentException("No explanation for selected scenario cases");
        String data =
                java.util.Arrays.stream(original.data().split("؛ (?=الحالة [0-9]+ —)"))
                        .filter(selected)
                        .collect(java.util.stream.Collectors.joining("؛ "));
        String expected =
                java.util.Arrays.stream(original.expected().split("؛ (?=الحالة [0-9]+:)"))
                        .filter(selected)
                        .collect(java.util.stream.Collectors.joining("؛ "));
        return explanationHtml(
                new CaseDetails(
                        "رحلة الشراء والتكلفة",
                        "مراجعة الشراء والتعديلات المطلوبة للإعدادات الموضحة في هذا التشغيل فقط.",
                        original.preconditions(),
                        data,
                        steps,
                        expected),
                true);
    }

    public static int size() {
        return CASES.size();
    }

    public static java.util.Set<String> references() {
        return CASES.keySet();
    }

    public static String title(String className, String method) {
        CaseDetails details = CASES.get(className + "#" + method);
        return details == null ? null : details.title();
    }

    public record Explanation(
            String title,
            String objective,
            String preconditions,
            String data,
            java.util.List<String> steps,
            String expected) {}

    public static Explanation explanation(String className, String method) {
        CaseDetails details = CASES.get(className + "#" + method);
        return details == null
                ? null
                : new Explanation(
                        details.title(),
                        details.objective(),
                        details.preconditions(),
                        details.data(),
                        details.steps(),
                        details.expected());
    }

    private static void section(StringBuilder out, String name, String text) {
        if (!text.isBlank())
            out.append("<h3>").append(name).append("</h3><p>").append(escape(text)).append("</p>");
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    record CaseDetails(
            String title,
            String objective,
            String preconditions,
            String data,
            List<String> steps,
            String expected) {
        CaseDetails {
            steps = List.copyOf(steps);
        }
    }

    private static Map<String, CaseDetails> load() {
        Map<String, CaseDetails> result = new LinkedHashMap<>();
        var resources =
                new java.util.ArrayList<>(
                        List.of(
                                "allure-case-descriptions-master.json",
                                "allure-case-descriptions-transactions.json",
                                "allure-case-descriptions-remaining.json",
                                "allure-case-descriptions-business.json",
                                "allure-case-descriptions-customer-app.json",
                                "allure-case-descriptions-supplement.json"));
        if (Boolean.getBoolean("costv2.localOnly"))
            resources.add("allure-case-descriptions-cost-v2.json");
        for (String name : resources) {
            try (var stream =
                    ScenarioCaseDescriptions.class.getClassLoader().getResourceAsStream(name)) {
                if (stream == null) throw invalid(name, "resource is missing from the classpath");
                Map<String, CaseDetails> entries =
                        parse(name, new InputStreamReader(stream, StandardCharsets.UTF_8));
                for (var entry : entries.entrySet()) {
                    if (result.putIfAbsent(entry.getKey(), entry.getValue()) != null)
                        throw invalid(name, "duplicate case " + entry.getKey());
                }
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read case explanations: " + name, e);
            }
        }
        return Map.copyOf(result);
    }

    static Map<String, CaseDetails> parse(String source, Reader reader) {
        final Object parsed;
        try {
            parsed = new JSONParser().parse(reader);
        } catch (IOException | ParseException e) {
            throw new IllegalStateException("Cannot parse case explanations: " + source, e);
        }
        if (!(parsed instanceof Map<?, ?> root)) throw invalid(source, "root must be an object");
        Map<String, CaseDetails> result = new LinkedHashMap<>();
        for (var entry : root.entrySet()) {
            if (!(entry.getKey() instanceof String key)
                    || key.indexOf('#') <= 0
                    || key.endsWith("#")
                    || key.indexOf('#') != key.lastIndexOf('#'))
                throw invalid(source, "case reference must be Class#method");
            String location = source + " [" + key + "]";
            if (!(entry.getValue() instanceof Map<?, ?> fields))
                throw invalid(location, "case must be an object");
            if (!(fields.get("steps") instanceof List<?> steps) || steps.isEmpty())
                throw invalid(location, "steps must be a nonempty list of text");
            for (Object step : steps) {
                if (!(step instanceof String text) || text.isBlank())
                    throw invalid(location, "each step must be nonblank text");
            }
            result.put(
                    key,
                    new CaseDetails(
                            required(fields, "title", location),
                            required(fields, "objective", location),
                            required(fields, "preconditions", location),
                            required(fields, "data", location),
                            steps.stream().map(String.class::cast).toList(),
                            required(fields, "expected", location)));
        }
        return Map.copyOf(result);
    }

    private static String required(Map<?, ?> fields, String name, String location) {
        if (!(fields.get(name) instanceof String text) || text.isBlank())
            throw invalid(location, name + " must be nonblank text");
        return text;
    }

    private static IllegalStateException invalid(String location, String problem) {
        return new IllegalStateException(
                "Invalid case explanations in " + location + ": " + problem);
    }
}
