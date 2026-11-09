/* شرح الملف: اختيار حزمة جاهزة أو البحث عن شاشة، مع شرح الموجود بداخلها ومكان تشغيلها. */
import { useState } from "react";
export type Suite = {
  path: string;
  label: string;
  module: string;
  description: string;
  remote: boolean;
};
export function suiteBrief(suite?: Suite) {
  if (!suite) return "اختار حزمة عشان يظهر شرحها هنا.";
  const descriptions: Record<string, string> = {
    "suites/levels/smoke-testng.xml":
      "عينة سريعة من الأساسيات المناسبة للنشاط المختار، قبل التجربة الأوسع.",
    "suites/levels/sanity-testng.xml":
      "مراجعة مركزة لأهم الوظائف والحالات السلبية الموجودة في الحزمة.",
    "suites/levels/e2e-testng.xml":
      "رحلات عمل تربط كذا شاشة، وتراجع نتيجة الخطوات مع بعض.",
    "suites/levels/regression-testng.xml":
      "كل حالات ERP المتاحة للنشاط والإعدادات المختارة في التشغيل ده.",
    "sales-invoice-policy-review-testng.xml":
      "مراجعة المبيعات ونقاط البيع والمطعم مع السياسات الثلاث ونوعي الخصم في ٦ تركيبات.",
    "regression-business-matrix-testng.xml":
      "الريجريشن أولًا، وبعده الحالات المتأثرة بباقي تركيبات البيزنس. تشغيل طويل.",
  };
  return (
    descriptions[suite.path] ||
    "الاختبارات المكتوبة في المشروع لحزمة «" + suite.label + "»."
  );
}

export function SuitePicker({
  suites,
  value,
  remote,
  onChange,
}: {
  suites: Suite[];
  value: string;
  remote: boolean;
  onChange: (path: string) => void;
}) {
  const [search, setSearch] = useState("");
  const [module, setModule] = useState("");
  const chosen = suites.find((suite) => suite.path === value);
  const filtered = suites.filter(
    (suite) =>
      (!module || suite.module === module) &&
      (suite.label + " " + suite.description + " " + suite.path)
        .toLocaleLowerCase()
        .includes(search.toLocaleLowerCase()),
  );
  return (
    <section className="suite-picker">
      <div className="suite-quick">
        {["smoke", "sanity", "e2e", "regression"].map((name, index) => {
          const path = "suites/levels/" + name + "-testng.xml";
          return (
            <button
              type="button"
              aria-pressed={path === value}
              key={name}
              onClick={() => onChange(path)}
            >
              <strong>{["Smoke", "Sanity", "E2E", "Regression"][index]}</strong>
              <span>
                {
                  [
                    "الأساسيات السريعة",
                    "مراجعة مركزة",
                    "رحلة عمل كاملة",
                    "كل حالات ERP المتاحة",
                  ][index]
                }
              </span>
            </button>
          );
        })}
      </div>
      <div className="suite-explainer">
        <span>اختيارك الحالي</span>
        <h3>{chosen?.label || "اختار حزمة"}</h3>
        <p>{suiteBrief(chosen)}</p>
        {chosen && (
          <details>
            <summary>اعرف تفاصيل الحزمة</summary>
            <p>{chosen.description}</p>
          </details>
        )}
        {remote && chosen && !chosen.remote && (
          <p role="alert">
            الحزمة دي تشغيلها محلي. اختار حزمة رئيسية أو شاشة تدعم GitHub.
          </p>
        )}
      </div>
      <details className="suite-browse">
        <summary>
          عايز شاشة أو مراجعة فواتير أو ريجريشن كل التركيبات؟ ابحث هنا
        </summary>
        <div className="suite-filters">
          <label className="field">
            <span>ابحث عن شاشة أو ملف</span>
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="مثال: المبيعات، الضرائب، المخازن…"
            />
          </label>
          <label className="field">
            <span>القسم</span>
            <select
              value={module}
              onChange={(event) => setModule(event.target.value)}
            >
              <option value="">كل الأقسام</option>
              {[...new Set(suites.map((suite) => suite.module))].map((name) => (
                <option key={name}>{name}</option>
              ))}
            </select>
          </label>
        </div>
        <p className="hint" role="status">
          {filtered.length} حزمة مطابقة. البحث بيعرض النتائج؛ اختيارك بيتغير لما
          تضغط على حزمة.
        </p>
        <div className="suite-results">
          {filtered.map((suite) => (
            <button
              type="button"
              key={suite.path}
              aria-pressed={suite.path === value}
              disabled={remote && !suite.remote}
              onClick={() => onChange(suite.path)}
            >
              <strong>{suite.label}</strong>
              <small>
                {suite.module} · {suite.remote ? "محلي وGitHub" : "محلي"}
              </small>
              <span>{suite.description}</span>
            </button>
          ))}
        </div>
        {!filtered.length && (
          <p className="inline-note">
            مفيش نتائج. جرّب اسم أبسط أو اختار كل الأقسام.
          </p>
        )}
      </details>
    </section>
  );
}
