/* شرح الملف: يبني لوحة HTML عربية مستقلة تعمل دون خادم أو مكتبات خارجية. */
package Plugin_ERP.Util.Allur;

import Plugin_ERP.Util.Allur.ReviewJson.*;
import java.nio.charset.StandardCharsets;

final class BugReportHtml {
    private BugReportHtml() {}

    static String render(JSONObject summary, JSONObject details) throws Exception {
        String css = resource("bug-report/dashboard.css");
        String js = resource("bug-report/dashboard.js");
        String payload =
                new JSONObject()
                        .put("summary", summary)
                        .put("details", details)
                        .toString()
                        .replace("<", "\\u003c");
        var html = new StringBuilder();
        html.append("<!doctype html><html lang='ar' dir='rtl'><head><meta charset='UTF-8'>")
                .append("<meta name='viewport' content='width=device-width, initial-scale=1'>")
                .append("<title>تقرير أعطال التشغيل</title><style>")
                .append(css)
                .append("</style></head><body><header><div class='toolbar'>")
                .append("<h1>تقرير أعطال التشغيل</h1>")
                .append("<button id='theme' type='button'>الوضع الفاتح/الداكن</button>")
                .append("<button id='print' type='button'>طباعة</button></div>")
                .append("<p class='muted'>معرف التشغيل: <bdi>")
                .append(BugReportPaths.escape(summary.optString("runId")))
                .append("</bdi></p><div class='cards'>");
        card(html, summary, "passed", "ناجح", "ok");
        card(html, summary, "failed", "فاشل", "bad");
        card(html, summary, "skipped", "متخطى", "");
        if (summary.optInt("unknownStatus") > 0)
            card(html, summary, "unknownStatus", "حالة غير مكتملة", "");
        card(html, summary, "executed", "استدعاءات منفذة", "");
        card(html, summary, "invocations", "الاستدعاءات", "");
        card(html, summary, "uniqueCases", "حالات فريدة", "");
        html.append("<div class='card'><span>المخطط</span><strong>")
                .append(
                        summary.optBoolean("plannedKnown")
                                ? summary.optInt("planned")
                                : "غير محسوب")
                .append("</strong></div><div class='card'><span>غير منفذ</span><strong>")
                .append(
                        summary.optBoolean("notExecutedKnown")
                                ? summary.optInt("notExecuted")
                                : "غير محسوب")
                .append("</strong></div><div class='card'><span>المتبقي</span><strong>")
                .append(
                        summary.optBoolean("remainingKnown")
                                ? summary.optInt("remaining")
                                : "غير محسوب")
                .append("</strong></div><div class='card'><span>نسبة النجاح</span><strong>")
                .append(
                        summary.optBoolean("passRateKnown")
                                ? String.format(
                                        java.util.Locale.US,
                                        "%.1f%%",
                                        summary.optDouble("passRate"))
                                : "غير محسوب")
                .append("</strong></div><div class='card'><span>نسبة الاكتمال</span><strong>")
                .append(
                        summary.optBoolean("completionKnown")
                                ? String.format(
                                        java.util.Locale.US,
                                        "%.1f%%",
                                        summary.optDouble("completion"))
                                : "غير محسوب")
                .append("</strong></div></div>");
        int passed = summary.optInt("passed");
        int failed = summary.optInt("failed");
        int skipped = summary.optInt("skipped");
        int total = Math.max(1, passed + failed + skipped);
        html.append(
                        "<div class='bar' role='img' aria-label='توزيع النتائج'><span class='okbar' style='width:")
                .append(passed * 100 / total)
                .append("%'></span><span class='badbar' style='width:")
                .append(failed * 100 / total)
                .append("%'></span><span class='skipbar' style='width:")
                .append(skipped * 100 / total)
                .append("%'></span></div><p>الموديول/الحزمة: ")
                .append(BugReportPaths.escape(summary.optString("module")))
                .append(" · البيئة: ")
                .append(BugReportPaths.escape(summary.optString("environment")))
                .append(" · النشاط: ")
                .append(BugReportPaths.escape(summary.optString("activity")))
                .append(" · البداية: ")
                .append(BugReportPaths.escape(summary.optString("startedAt")))
                .append(" · النهاية: ")
                .append(BugReportPaths.escape(summary.optString("endedAt")))
                .append(" · المدة: ")
                .append(summary.optInt("durationMs"))
                .append(" مللي ثانية · فشل تجهيز: ")
                .append(summary.optInt("setupFailures"))
                .append(" · فشل تنظيف: ")
                .append(summary.optInt("cleanupFailures"))
                .append("</p>");
        if (!summary.optString("interruption").isBlank())
            html.append("<p class='bad'>")
                    .append(BugReportPaths.escape(summary.optString("interruption")))
                    .append("</p>");
        html.append("<p>عيوب مؤكدة: ")
                .append(summary.optInt("confirmedBugs"))
                .append(" · مشتبهة: ")
                .append(summary.optInt("suspectedBugs"))
                .append(" · أعطال أتمتة: ")
                .append(summary.optInt("automationIssues"))
                .append(" · حالات فاشلة: ")
                .append(summary.optInt("failed"))
                .append("</p></header><main><div class='views'>")
                .append(tab("all", "كل حالات الفشل", true))
                .append(tab("confirmed", "عيوب التطبيق المؤكدة", false))
                .append(tab("suspected", "العيوب المشتبهة", false))
                .append(tab("automation", "مشاكل الأتمتة", false))
                .append(tab("environment", "البيئة والإعداد", false))
                .append(
                        "</div><div class='filters'><input id='search' placeholder='بحث بالموديول أو الشاشة أو الحالة'>")
                .append("<select id='classification'><option value=''>كل التصنيفات</option>");
        for (var kind : BugClassification.Kind.values())
            html.append("<option value='")
                    .append(kind.name())
                    .append("'>")
                    .append(BugReportPaths.escape(kind.label()))
                    .append("</option>");
        html.append("</select><select id='verification'><option value=''>كل حالات التحقق</option>")
                .append(
                        "<option>مؤكد من سجل المتابعة</option><option>مشتبه — يحتاج تحقق مستقل</option>")
                .append("<option>يحتاج مراجعة</option><option>يحتاج تحقيق</option></select>")
                .append("<select id='sort'><option value='duration'>ترتيب حسب المدة</option>")
                .append("<option value='durationDesc'>ترتيب حسب المدة تنازليًا</option>")
                .append("<option value='count'>ترتيب حسب عدد مرات الفشل</option></select></div>");
        html.append(
                "<h2>نتائج الموديولات</h2><table><thead><tr><th>الموديول</th><th>ناجح</th><th>فاشل</th><th>متخطى</th></tr></thead><tbody>");
        JSONArray modules = details.optJSONArray("modules");
        if (modules != null)
            for (int i = 0; i < modules.length(); i++) {
                JSONObject module = modules.getJSONObject(i);
                html.append("<tr><td>")
                        .append(BugReportPaths.escape(module.optString("module")))
                        .append("</td><td>")
                        .append(module.optInt("passed"))
                        .append("</td><td>")
                        .append(module.optInt("failed"))
                        .append("</td><td>")
                        .append(module.optInt("skipped"))
                        .append("</td></tr>");
            }
        html.append("</tbody></table><h2>مجموعات الفشل</h2>");
        JSONArray groups = details.optJSONArray("groups");
        if (groups != null)
            for (int i = 0; i < groups.length(); i++) {
                JSONObject group = groups.getJSONObject(i);
                html.append("<article><strong>")
                        .append(BugReportPaths.escape(group.optString("title")))
                        .append("</strong><p>")
                        .append(BugReportPaths.escape(group.optString("rootCause")))
                        .append(" · ")
                        .append(group.optInt("count"))
                        .append(" حالة</p></article>");
            }
        JSONObject comparison = details.optJSONObject("comparison");
        if (comparison != null && !comparison.optString("previousRunId").isBlank()) {
            html.append("<h2>مقارنة إعادة الاختبار</h2><p>")
                    .append(BugReportPaths.escape(comparison.optString("note")))
                    .append("</p><p>اتحلت: ")
                    .append(size(comparison.optJSONArray("resolved")))
                    .append(" · لسه فاشلة: ")
                    .append(size(comparison.optJSONArray("stillFailing")))
                    .append(" · فشل جديد: ")
                    .append(size(comparison.optJSONArray("newFailures")))
                    .append(" · لم تُعد: ")
                    .append(size(comparison.optJSONArray("notRetested")))
                    .append("</p>");
        }
        html.append("<h2>تفاصيل الفشل</h2><div id='failures'></div></main>")
                .append("<script>window.REPORT=")
                .append(payload)
                .append(";")
                .append(js)
                .append("</script></body></html>");
        return html.toString();
    }

    static String index(JSONArray reports) throws Exception {
        var html =
                new StringBuilder(
                        "<!doctype html><html lang='ar' dir='rtl'><head><meta charset='UTF-8'><title>سجل تقارير الأعطال</title><style>"
                                + resource("bug-report/dashboard.css")
                                + "</style></head><body><header><h1>سجل تقارير الأعطال</h1>"
                                + "<p class='muted'>التقارير المحلية المتاحة. افتح الملف مباشرة بدون خادم.</p>"
                                + "<div class='filters'><input id='historySearch' placeholder='بحث في السجل'>"
                                + "<select id='historySort'><option value='date'>الأحدث</option><option value='failed'>الأكثر فشلًا</option></select></div>"
                                + "</header><main><table><thead><tr>"
                                + "<th>التشغيل</th><th>التاريخ</th><th>الموديول</th><th>النشاط</th><th>البيئة</th><th>المدة</th>"
                                + "<th>ناجح</th><th>فاشل</th><th>متخطى</th><th>مؤكد</th><th>مشتبه</th><th>أتمتة</th><th>الحالة</th><th>التقرير</th></tr></thead><tbody id='historyRows'>");
        for (int i = 0; i < reports.length(); i++) {
            JSONObject row = reports.getJSONObject(i);
            html.append("<tr data-failed='")
                    .append(row.optInt("failed"))
                    .append("' data-date='")
                    .append(BugReportPaths.escape(row.optString("generatedAt")))
                    .append("'><td><bdi>")
                    .append(BugReportPaths.escape(row.optString("runId")))
                    .append("</bdi></td><td>")
                    .append(BugReportPaths.escape(row.optString("generatedAt")))
                    .append("</td><td>")
                    .append(BugReportPaths.escape(row.optString("module")))
                    .append("</td><td>")
                    .append(BugReportPaths.escape(row.optString("activity")))
                    .append("</td><td>")
                    .append(BugReportPaths.escape(row.optString("environment")))
                    .append("</td><td>")
                    .append(row.optInt("durationMs"))
                    .append("</td><td>")
                    .append(row.optInt("passed"))
                    .append("</td><td>")
                    .append(row.optInt("failed"))
                    .append("</td><td>")
                    .append(row.optInt("skipped"))
                    .append("</td><td>")
                    .append(row.optInt("confirmedBugs"))
                    .append("</td><td>")
                    .append(row.optInt("suspectedBugs"))
                    .append("</td><td>")
                    .append(row.optInt("automationIssues"))
                    .append("</td><td>")
                    .append(BugReportPaths.escape(row.optString("status")))
                    .append("</td><td>");
            if (row.optBoolean("available"))
                html.append("<a href='")
                        .append(BugReportPaths.escape(row.optString("href")))
                        .append("'>فتح</a>");
            else html.append(BugReportPaths.escape(row.optString("status")));
            html.append("</td></tr>");
        }
        return html.append(
                        "</tbody></table></main><script>"
                                + "const rows=[...document.querySelectorAll('#historyRows tr')];"
                                + "const search=document.getElementById('historySearch');"
                                + "const sort=document.getElementById('historySort');"
                                + "function refresh(){const q=search.value.trim();"
                                + "rows.forEach(r=>r.style.display=!q||r.textContent.includes(q)?'':'none');"
                                + "const body=document.getElementById('historyRows');"
                                + "[...rows].sort((a,b)=>sort.value==='failed'?Number(b.dataset.failed)-Number(a.dataset.failed):String(b.dataset.date).localeCompare(String(a.dataset.date))).forEach(r=>body.appendChild(r));}"
                                + "search.oninput=refresh;sort.onchange=refresh;</script></body></html>")
                .toString();
    }

    private static int size(JSONArray array) {
        return array == null ? 0 : array.length();
    }

    private static void card(
            StringBuilder html, JSONObject summary, String key, String label, String style) {
        html.append("<div class='card ")
                .append(style)
                .append("'><span>")
                .append(label)
                .append("</span><strong>")
                .append(summary.optInt(key))
                .append("</strong></div>");
    }

    private static String tab(String id, String label, boolean selected) {
        return "<button class='tab' data-view='"
                + id
                + "' aria-selected='"
                + selected
                + "'>"
                + label
                + "</button>";
    }

    private static String resource(String name) throws Exception {
        try (var stream = BugReportHtml.class.getClassLoader().getResourceAsStream(name)) {
            if (stream == null) throw new IllegalStateException("Missing report resource: " + name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
