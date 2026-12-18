import { useEffect, useState } from "react";
import type { RunState } from "./studioModel";

type ReportRow = {
  runId: string;
  generatedAt?: string;
  module?: string;
  activity?: string;
  environment?: string;
  durationMs?: number;
  passed?: number;
  failed?: number;
  skipped?: number;
  confirmedBugs?: number;
  suspectedBugs?: number;
  automationIssues?: number;
  available?: boolean;
  evidenceAvailable?: boolean;
  status?: string;
};

type FailureRow = {
  id: string;
  title: string;
  classification: string;
  className: string;
  method: string;
  causeGroup?: string;
};

type GroupRow = { id: string; title: string; count: number };

function recorded(value?: string) {
  return Boolean(value && value !== "غير مسجل" && value !== "غير محدد");
}

function reportTitle(entry: RunState | undefined, row: ReportRow) {
  if (entry?.suiteName) return entry.suiteName;
  const module = row.module?.replace(/^XML:/, "") || "";
  return recorded(module) ? module : "تقرير أعطال";
}

function countLine(row: ReportRow) {
  const parts = [
    `${row.passed ?? 0} ناجح`,
    `${row.failed ?? 0} فشل`,
    `${row.skipped ?? 0} متخطى`,
  ];
  if ((row.confirmedBugs ?? 0) > 0) parts.push(`مؤكد ${row.confirmedBugs}`);
  if ((row.suspectedBugs ?? 0) > 0) parts.push(`مشتبه ${row.suspectedBugs}`);
  if ((row.automationIssues ?? 0) > 0) parts.push(`أتمتة ${row.automationIssues}`);
  return parts.join(" · ");
}

function when(value?: string) {
  return value ? new Date(value).toLocaleString("ar-EG") : "";
}

const kinds = [
  ["", "كل التصنيفات"],
  ["CONFIRMED_APPLICATION", "عيب تطبيق مؤكد"],
  ["SUSPECTED_APPLICATION", "عيب تطبيق مشتبه"],
  ["AUTOMATION", "مشكلة كود الأتمتة"],
  ["ENVIRONMENT", "مشكلة بيئة أو اتصال"],
  ["TEST_DATA", "مشكلة بيانات اختبار"],
  ["CONFIGURATION", "عدم تطابق إعداد أو نشاط"],
  ["SETUP", "فشل تجهيز"],
  ["CLEANUP", "فشل تنظيف"],
  ["UNKNOWN", "غير محسوم — يحتاج تحقيق"],
];

export function BugReportHistory({
  runs,
  busy,
  onOpen,
  onRegenerate,
  onDelete,
  onRerun,
  onCompare,
  onAllure,
  api,
}: {
  runs: RunState[];
  busy: boolean;
  onOpen: (entry: RunState) => void;
  onRegenerate: (entry: RunState) => void;
  onDelete: (entry: RunState) => void;
  onRerun: (entry: RunState, extra?: object) => void;
  onCompare: (current: string, previous: string) => void;
  onAllure?: (entry: RunState) => void;
  api: <T>(path: string, body?: object) => Promise<T>;
}) {
  const [rows, setRows] = useState<ReportRow[]>([]);
  const [query, setQuery] = useState("");
  const [kind, setKind] = useState("");
  const [sort, setSort] = useState("date");
  const [current, setCurrent] = useState("");
  const [previous, setPrevious] = useState("");
  const [selected, setSelected] = useState("");
  const [failures, setFailures] = useState<FailureRow[]>([]);
  const [groups, setGroups] = useState<GroupRow[]>([]);
  const [picked, setPicked] = useState<string[]>([]);
  const [classification, setClassification] = useState("UNKNOWN");
  useEffect(() => {
    api<{ reports: ReportRow[] }>("bug-report/history")
      .then((data) => setRows(data.reports || []))
      .catch(() => setRows([]));
  }, [api, runs]);
  const local = (id: string) => runs.find((entry) => entry.localId === id);
  const studioRows = rows.filter((row) => Boolean(local(row.runId)));
  const visible = studioRows
    .filter((row) => [reportTitle(local(row.runId), row), row.runId, row.module, row.activity, row.environment].join(" ").includes(query))
    .filter((row) => !kind || (kind === "CONFIRMED_APPLICATION" ? (row.confirmedBugs ?? 0) > 0 : kind === "SUSPECTED_APPLICATION" ? (row.suspectedBugs ?? 0) > 0 : kind === "AUTOMATION" ? (row.automationIssues ?? 0) > 0 : true))
    .sort((a, b) => sort === "failed" ? (b.failed ?? 0) - (a.failed ?? 0) : String(b.generatedAt || "").localeCompare(String(a.generatedAt || "")));
  const methodsOf = (items: FailureRow[]) => [...new Set(items.map((item) => item.className + "#" + item.method))];
  const optionLabel = (row: ReportRow) => [reportTitle(local(row.runId), row), when(row.generatedAt)].filter(Boolean).join(" · ");
  return (
    <section className="card">
      <h2>سجل تقارير الأعطال</h2>
      <p className="hint">التقارير السابقة محفوظة. حذف تقرير HTML لا يمسح نتائج Allure أو سجلات التنظيف.</p>
      <input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="بحث في سجل التقارير" />
      <select value={kind} onChange={(event) => setKind(event.target.value)}>
        {kinds.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select>
      <select value={sort} onChange={(event) => setSort(event.target.value)}>
        <option value="date">الأحدث</option>
        <option value="failed">الأكثر فشلًا</option>
      </select>
      <div className="run-history-actions">
        <select value={previous} onChange={(event) => setPrevious(event.target.value)}>
          <option value="">التقرير السابق</option>
          {studioRows.map((row) => <option key={"p" + row.runId} value={row.runId}>{optionLabel(row)}</option>)}
        </select>
        <select value={current} onChange={(event) => setCurrent(event.target.value)}>
          <option value="">التقرير الحالي</option>
          {studioRows.map((row) => <option key={"c" + row.runId} value={row.runId}>{optionLabel(row)}</option>)}
        </select>
        <button className="secondary" disabled={!current || !previous} onClick={() => onCompare(current, previous)}>مقارنة التقريرين</button>
      </div>
      {selected && local(selected) && (
        <div className="run-history-actions">
          <select value={classification} onChange={(event) => setClassification(event.target.value)}>
            {kinds.filter(([value]) => value).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
          {failures.map((item) => (
            <label key={item.id}>
              <input type="checkbox" checked={picked.includes(item.id)} onChange={(event) => setPicked((old) => event.target.checked ? [...old, item.id] : old.filter((id) => id !== item.id))} />
              {item.title}
              <button className="secondary" disabled={busy} onClick={() => api("bug-report/classify", { localId: selected, failureId: item.id, classification, note: "مراجعة يدوية من الاستوديو" }).then(() => setSelected(selected))}>
                تحديث تصنيف: {item.title}
              </button>
              <button className="secondary" disabled={busy} onClick={() => onRerun(local(selected)!, { methods: [item.className + "#" + item.method] })}>إعادة هذه الحالة</button>
            </label>
          ))}
          <button className="secondary" disabled={busy || !picked.length} onClick={() => onRerun(local(selected)!, { methods: methodsOf(failures.filter((item) => picked.includes(item.id))) })}>إعادة المحدد</button>
          <button className="secondary" disabled={busy} onClick={() => onRerun(local(selected)!, { classification })}>إعادة تصنيف محدد</button>
          {groups.map((group) => (
            <button key={group.id} className="secondary" disabled={busy} onClick={() => onRerun(local(selected)!, { groupId: group.id })}>إعادة المجموعة: {group.title}</button>
          ))}
        </div>
      )}
      <ul className="run-list">
        {visible.map((row) => {
          const entry = local(row.runId);
          return (
            <li key={row.runId}>
              <div>
                <strong>{reportTitle(entry, row)}</strong>
                <small>{countLine(row)}</small>
                <small>{when(row.generatedAt)}{row.available === false && row.status ? " · " + row.status : ""}{row.evidenceAvailable === false ? " · أدلة التشغيل الأصلية غير متاحة" : ""}</small>
              </div>
              {entry && (
                <div className="run-history-actions">
                  {onAllure && entry.allureRunId && <button className="secondary" disabled={busy} onClick={() => onAllure(entry)}>فتح Allure</button>}
                  <button className="secondary" disabled={busy} onClick={() => onOpen(entry)}>فتح التقرير</button>
                  <button className="secondary" disabled={busy} onClick={() => {
                    setSelected(row.runId);
                    setPicked([]);
                    api<{ details: { failures: FailureRow[]; groups: GroupRow[] } }>("bug-report/details", { localId: row.runId })
                      .then((data) => { setFailures(data.details.failures || []); setGroups((data.details.groups || []).filter((group) => group.count > 1)); })
                      .catch(() => { setFailures([]); setGroups([]); });
                  }}>مراجعة التصنيف</button>
                  {row.evidenceAvailable && <button className="secondary" disabled={busy} onClick={() => onRegenerate(entry)}>إعادة التوليد</button>}
                  {(entry.failed ?? 0) > 0 && <button className="secondary" disabled={busy} onClick={() => onRerun(entry)}>إعادة الفاشل</button>}
                  {row.available && <button className="secondary stop-run" disabled={busy} onClick={() => onDelete(entry)}>حذف التقرير</button>}
                </div>
              )}
            </li>
          );
        })}
      </ul>
    </section>
  );
}
