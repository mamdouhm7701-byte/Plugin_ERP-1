const report = window.REPORT;
const state = { view: "all", q: "", classification: "", verification: "", sort: "duration" };
const kinds = {
  CONFIRMED_APPLICATION: "عيب تطبيق مؤكد",
  SUSPECTED_APPLICATION: "عيب تطبيق مشتبه",
  AUTOMATION: "مشكلة كود الأتمتة",
  ENVIRONMENT: "مشكلة بيئة أو اتصال",
  TEST_DATA: "مشكلة بيانات اختبار",
  CONFIGURATION: "عدم تطابق إعداد أو نشاط",
  SETUP: "فشل تجهيز",
  CLEANUP: "فشل تنظيف",
  UNKNOWN: "غير محسوم — يحتاج تحقيق"
};
function text(value) { return value == null || value === "" ? "غير مسجل" : String(value); }
function matches(row) {
  const hay = [row.module, row.screen, row.title, row.message, row.fullName].join(" ").toLowerCase();
  if (state.q && !hay.includes(state.q.toLowerCase())) return false;
  if (state.classification && row.classification !== state.classification) return false;
  if (state.verification && row.verification !== state.verification) return false;
  if (state.view === "confirmed") return row.classification === "CONFIRMED_APPLICATION";
  if (state.view === "suspected") return row.classification === "SUSPECTED_APPLICATION";
  if (state.view === "automation") return row.classification === "AUTOMATION";
  if (state.view === "environment") return ["ENVIRONMENT", "CONFIGURATION", "SETUP", "TEST_DATA", "CLEANUP"].includes(row.classification);
  return true;
}
function bugText(row) {
  return [
    "عنوان المشكلة: " + text(row.title),
    "الموديول: " + text(row.module),
    "الشاشة: " + text(row.screen),
    "وصف المشكلة: " + text(row.actual),
    "البيانات المستخدمة: " + text(row.testData),
    "الشروط المسبقة: " + text(row.preconditions),
    "خطوات إعادة التجربة:\n" + text(row.steps),
    "النتيجة المتوقعة: " + text(row.expected),
    "النتيجة الفعلية: " + text(row.actual),
    "نقطة الفشل: " + text(row.failurePoint),
    "الأدلة المتاحة: " + text(row.message),
    "التأثير على البيزنس: يحتاج مراجعة قبل اعتماد الأثر.",
    "سبب المشكلة إذا تم إثباته: " + text(row.rootCause),
    "حالة التحقق: " + text(row.verification),
    "الحالات المتأثرة: " + text(row.fullName)
  ].join("\n");
}
async function copy(value) { await navigator.clipboard.writeText(value); }
function render() {
  const counts = {};
  (report.details.failures || []).forEach((row) => { counts[row.fullName] = (counts[row.fullName] || 0) + 1; });
  const failures = (report.details.failures || []).filter(matches).sort((a, b) => {
    if (state.sort === "count") return (counts[b.fullName] || 0) - (counts[a.fullName] || 0);
    if (state.sort === "duration") return (a.durationMs || 0) - (b.durationMs || 0);
    return (b.durationMs || 0) - (a.durationMs || 0);
  });
  document.getElementById("failures").innerHTML = failures.map((row) => `
    <article>
      <h3>${escapeHtml(row.title)}</h3>
      <p class="muted">${escapeHtml(row.module)} · ${escapeHtml(row.screen)} · ${escapeHtml(kinds[row.classification] || row.classificationLabel)}</p>
      <p>${escapeHtml(row.actual)}</p>
      <p><button data-copy="${escapeHtml(row.id)}">نسخ وصف المشكلة</button></p>
      <details>
        <summary>تفاصيل المتابعة</summary>
        <p>عنوان المشكلة: ${escapeHtml(row.title)}</p>
        <p>الموديول: ${escapeHtml(row.module)}</p>
        <p>الشاشة: ${escapeHtml(row.screen)}</p>
        <p>البيانات المستخدمة: ${escapeHtml(row.testData)}</p>
        <p>الشروط المسبقة: ${escapeHtml(row.preconditions)}</p>
        <pre>${escapeHtml(row.steps)}</pre>
        <p>النتيجة المتوقعة: ${escapeHtml(row.expected)}</p>
        <p>النتيجة الفعلية: ${escapeHtml(row.actual)}</p>
        <p>نقطة الفشل: ${escapeHtml(row.failurePoint)}</p>
        <p>الأدلة المتاحة: ${escapeHtml(row.message)}</p>
        <p>API: ${escapeHtml(row.apiEvidence)}</p>
        <p>سبب المشكلة إذا تم إثباته: ${escapeHtml(row.rootCause)}</p>
        <p>حالة التحقق: ${escapeHtml(row.verification)}</p>
        <p>التأثير على البيزنس: ${row.classification === "CONFIRMED_APPLICATION" ? "قد يؤثر على العملية المسجلة في القاعدة المرتبطة." : "الأثر غير مثبت قبل إكمال التحقيق."}</p>
        <p>الحالات المتأثرة: ${escapeHtml(row.fullName)}</p>
        <p>التصنيف الآلي الأصلي: ${escapeHtml(kinds[row.automatedClassification] || row.automatedClassification)}</p>
        <p>التوصية: ${escapeHtml(row.recommendation)}</p>
        <details><summary>تفاصيل تقنية</summary><pre>${escapeHtml(row.trace)}</pre></details>
      </details>
    </article>`).join("") || "<p>لا توجد نتائج مطابقة.</p>";
  document.querySelectorAll("[data-copy]").forEach((button) => {
    button.onclick = () => {
      const row = report.details.failures.find((item) => item.id === button.dataset.copy);
      if (row) copy(bugText(row));
    };
  });
}
function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch]));
}
document.getElementById("search").oninput = (event) => { state.q = event.target.value; render(); };
document.getElementById("classification").onchange = (event) => { state.classification = event.target.value; render(); };
document.getElementById("verification").onchange = (event) => { state.verification = event.target.value; render(); };
document.getElementById("sort").onchange = (event) => { state.sort = event.target.value; render(); };
document.querySelectorAll("[data-view]").forEach((button) => {
  button.onclick = () => {
    state.view = button.dataset.view;
    document.querySelectorAll("[data-view]").forEach((item) => item.setAttribute("aria-selected", item === button));
    render();
  };
});
document.getElementById("theme").onclick = () => {
  const next = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
  document.documentElement.dataset.theme = next;
  localStorage.setItem("qa-theme", next);
};
document.getElementById("print").onclick = () => window.print();
document.documentElement.dataset.theme = localStorage.getItem("qa-theme") || (matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");
render();
