/* شرح الملف: اختيار حزمة جاهزة أو البحث عن شاشة، مع شرح الموجود بداخلها ومكان تشغيلها. */
import { useState } from "react";
import { resolveSuite } from "./studioModel";
export type Suite = {
  path: string;
  label: string;
  module: string;
  description: string;
  remote: boolean;
  hesbaHidden?: number;
  total?: number;
};
export function suiteBrief(suite?: Suite) {
  if (!suite) return "اختار حزمة عشان يظهر شرحها هنا.";
  if (suite.path.includes("|")) return suite.description;
  const descriptions: Record<string, string> = {
    "suites/levels/smoke-testng.xml":
      "الأساسيات السريعة المناسبة للنشاط المختار.",
    "suites/levels/sanity-testng.xml":
      "مراجعة مركزة للوظائف المهمة والحالات السلبية.",
    "suites/levels/e2e-testng.xml":
      "رحلات عمل كاملة بتربط أكتر من شاشة.",
    "suites/levels/regression-testng.xml":
      "الحزمة الشاملة للحالات المناسبة للنشاط والإعدادات المختارة.",
    "additional/internal/reviews/modules/sales/sales-invoice-policy-review-testng.xml":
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
  const chosen = resolveSuite(suites, value);
  const combined = search.includes("|");
  const match = combined ? resolveSuite(suites, search) : undefined;
  const filtered = combined ? (match ? [match] : []) : suites.filter(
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
                    "فحص سريع",
                    "فحص مركّز",
                    "دورة عمل كاملة",
                    "اختبارات شاملة",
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
          اختار موديول أو شاشة
        </summary>
        <div className="suite-filters">
          <label className="field">
            <span>ابحث عن شاشة أو ملف</span>
            <input
              type="search"
              value={search}
              dir={combined ? "ltr" : "auto"}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="اسم الشاشة أو مسارات XML مفصولة بعلامة |"
            />
          </label>
          <label className="field">
            <span>القسم</span>
            <select
              disabled={combined}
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
            {combined
              ? "راجع كل مسار. اجمع ملفات الشاشات والموديولات بس، وافصل بينهم بعلامة |."
              : "مفيش نتائج. جرّب اسم أبسط أو اختار كل الأقسام."}
          </p>
        )}
      </details>
    </section>
  );
}
