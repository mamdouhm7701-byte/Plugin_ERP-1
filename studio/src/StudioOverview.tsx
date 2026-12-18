import { phases, mailMessages, type RunState } from "./studioModel";
import { BrowserPreviews } from "./BrowserPreviews";

function successRate(run: RunState) {
  if (run.phase === "idle" || (run.mode === "github" && !run.countsAvailable)) return undefined;
  const passed = run.passed ?? 0;
  const executed = passed + (run.failed ?? 0);
  return executed ? passed / executed : undefined;
}

export function runName(run: RunState) {
  if (run.suiteName) return run.suiteName;
  if (run.mode !== "github") return "تشغيل محلي";
  return run.runId ? "GitHub #" + run.runId : "GitHub Actions";
}

type HistoryActions = {
  busy: boolean;
  openingAllure: boolean;
  onRetry: (localId: string) => void;
  onAllure: (entry: RunState) => void;
  onBugReport: (entry: RunState) => void;
  onBugDelete: (entry: RunState) => void;
  onBugRegenerate: (entry: RunState) => void;
  onBugFolder: (entry: RunState) => void;
  onWatch: (url: string) => void;
  onDelete: (entry: RunState) => void;
  onIssues: (entry: RunState) => void;
  onCleanup: () => void;
  cleanupBusy: boolean;
  onMail: (entry: RunState) => void;
  mailReady: boolean;
};

export function RunList({ runs, actions }: { runs: RunState[]; actions?: HistoryActions }) {
  if (!runs.length) return <p className="hint">مفيش تشغيلات محفوظة متاحة حاليًا.</p>;
  return (
    <ul className="run-list">
      {runs.map((entry) => (
        <li key={entry.localId ?? entry.runId}>
          <div>
            <strong><bdi>{runName(entry)}</bdi></strong>
            <small>{entry.mode === "github" ? "GitHub Actions" : "على جهازك"}</small>
            {actions && entry.recordedAt && (
              <small>{new Date(entry.recordedAt).toLocaleString("ar-EG")}</small>
            )}
            {actions && entry.countsAvailable && (
              <small>إجمالي النتائج {(entry.passed ?? 0) + (entry.failed ?? 0) + (entry.skipped ?? 0)} · {entry.passed} ناجح · {entry.failed} فشل · {entry.skipped} متخطّى</small>
            )}
            {actions && entry.totalCases !== undefined && (
              <small>{entry.totalCases} اختبار مخطط · {entry.remainingCases ?? "—"} بلا نتيجة</small>
            )}
            {entry.problem && <small>{entry.problem}</small>}
          </div>
          {entry.url ? (
            <a href={entry.url} target="_blank" rel="noreferrer" className="badge">{phases[entry.phase]} ↗</a>
          ) : <span className="badge">{phases[entry.phase]}</span>}
          {entry.mode === "github" && entry.savedSnapshot && (
            <small className="history-snapshot">آخر حالة محفوظة · تابع الرن لتحديثها</small>
          )}
          {actions && (
            <div className="run-history-actions">
              {entry.allureRunId && (
                <button className="secondary" disabled={actions.openingAllure}
                  onClick={() => actions.onAllure(entry)}>تقرير Allure</button>
              )}
              {entry.localId && (entry.bugReportAvailable || entry.bugReportEvidence || entry.allureRunId) && (
                <button className="secondary" onClick={() => actions.onBugReport(entry)}>تقرير الأعطال</button>
              )}
              {entry.localId && entry.bugReportEvidence && (
                <button className="secondary" onClick={() => actions.onBugRegenerate(entry)}>إعادة توليد التقرير</button>
              )}
              {entry.localId && entry.bugReportAvailable && (
                <>
                  <button className="secondary" onClick={() => actions.onBugFolder(entry)}>مجلد التقرير</button>
                  <button className="secondary stop-run" onClick={() => actions.onBugDelete(entry)}>حذف تقرير الأعطال</button>
                </>
              )}
              {entry.localId && entry.countsAvailable && ((entry.confirmedBugs ?? 0) > 0 || (entry.suspectedBugs ?? 0) > 0 || (entry.automationIssues ?? 0) > 0) && (
                <small>{[
                  (entry.confirmedBugs ?? 0) > 0 ? "مؤكد " + entry.confirmedBugs : "",
                  (entry.suspectedBugs ?? 0) > 0 ? "مشتبه " + entry.suspectedBugs : "",
                  (entry.automationIssues ?? 0) > 0 ? "أتمتة " + entry.automationIssues : "",
                ].filter(Boolean).join(" · ")}</small>
              )}
              {entry.localId && entry.countsAvailable && entry.bugReportAvailable === false && (
                <small>{entry.bugReportStatus || "التقرير غير مولّد"}</small>
              )}
              {entry.localId && entry.canRetry && (
                <button className="secondary" disabled={actions.busy}
                  onClick={() => actions.onRetry(entry.localId!)}>إعادة التشغيل</button>
              )}
              {entry.localId && (Boolean(entry.issueCount) || (entry.failed ?? 0) > 0) && (
                <>
                  <button className="secondary" disabled={actions.cleanupBusy || !entry.canRetryIssues}
                    onClick={() => actions.onIssues(entry)}>
                    إعادة الفاشل{entry.issueCount ? ` (${entry.issueCount})` : ""}
                  </button>
                  {!entry.issueCount && (
                    <small>التقرير فيه فشل، لكن تفاصيل إعادة الحالات غير متاحة للرن ده.</small>
                  )}
                </>
              )}
              {entry.mode === "github" && !entry.active && <button className="secondary" disabled={actions.busy}
                onClick={() => actions.onIssues(entry)}>تجهيز إعادة المشاكل على جهازي</button>}
              {(entry.canMail || entry.allureRunId || (entry.mode === "github" && !entry.active)) && <button className="secondary"
                disabled={actions.busy || !actions.mailReady || ["pending", "sending"].includes(entry.mailStatus || "")}
                onClick={() => actions.onMail(entry)}>{["pending", "sending"].includes(entry.mailStatus || "") ? "جاري إرسال Gmail…" : "إرسال التقرير على Gmail"}</button>}
              {entry.mailStatus && <small role="status">{mailMessages[entry.mailStatus]}</small>}
              {entry.mode === "local" && (entry.phase === "blocked" || entry.phase === "stopped-only") && (
                <button className="secondary" disabled={actions.cleanupBusy}
                  onClick={actions.onCleanup}>راجع التنضيف</button>
              )}
              {entry.url && (
                <>
                  <button className="secondary" disabled={actions.busy}
                    onClick={() => actions.onWatch(entry.url!)}>متابعة على GitHub</button>
                  {!entry.active && (
                    <a className="secondary" href={entry.url} target="_blank" rel="noreferrer">
                      إعادة التشغيل على GitHub ↗
                    </a>
                  )}
                </>
              )}
              <button className="secondary stop-run" disabled={actions.busy || entry.active}
                aria-label={"حذف من السجل: " + runName(entry)}
                onClick={() => actions.onDelete(entry)}>حذف من السجل</button>
            </div>
          )}
        </li>
      ))}
    </ul>
  );
}

const percent = new Intl.NumberFormat("ar-EG", { style: "percent", maximumFractionDigits: 1 });

function RunTrend({ runs }: { runs: RunState[] }) {
  const rates = runs.filter((entry) => !entry.active).reverse().map(successRate).filter((rate) => rate !== undefined);
  if (rates.length < 2) return <p className="hint">الرسم هيظهر بعد اكتمال تشغيلين فيهم نتائج حالات متاحة.</p>;
  const points = rates.map((rate, i) => ({ x: 12 + 576 * i / (rates.length - 1), y: 175 - 160 * rate, rate }));
  return (
    <svg viewBox="0 0 600 180" role="img" aria-label={"معدل النجاح بالترتيب: " + rates.map((rate) => percent.format(rate)).join("، ")}>
      {[15, 55, 95, 135, 175].map((y) => <line key={y} x1="12" x2="588" y1={y} y2={y} />)}
      <polyline points={points.map(({ x, y }) => x + "," + y).join(" ")} />
      {points.map(({ x, y, rate }) => <circle key={x} cx={x} cy={y} r="4"><title>{percent.format(rate)}</title></circle>)}
    </svg>
  );
}

export function StudioOverview({ run, runs, suiteCount, onSetup, onMonitor }: {
  run: RunState;
  runs: RunState[];
  suiteCount?: number;
  onSetup: () => void;
  onMonitor: () => void;
}) {
  const rate = successRate(run);
  const countsAvailable = run.phase !== "idle" && (run.mode !== "github" || run.countsAvailable);
  const elapsed = run.seconds === undefined ? "—" : Math.floor(run.seconds / 60) + " د " + run.seconds % 60 + " ث";
  const metrics = [
    ["↗", "معدل النجاح", rate === undefined ? "—" : percent.format(rate), "من الحالات المنفّذة"],
    ["☑", "مجموعات الاختبارات", suiteCount ?? "—", "من ملفات المشروع"],
    ["!", "الاختبارات الفاشلة", countsAvailable ? run.failed ?? 0 : "—", "في آخر تشغيل"],
    ["◷", "مدة التشغيل", elapsed, "الوقت المنقضي"],
  ];
  return (
    <div className="content studio-overview">
      <section className="studio-heading">
        <div><h1>منصة جودة الاختبارات</h1><p>شغّل اختبارات الـERP وتابع نتائجها من مكان واحد.</p></div>
        <button className="primary" onClick={onSetup}>▶ تشغيل الاختبارات</button>
      </section>
      <section className="overview-metrics" aria-label="مؤشرات الاختبارات">
        {metrics.map(([symbol, label, value, description], i) => (
          <article className="card overview-metric" key={label}>
            <div><span className={"metric-icon metric-" + i} aria-hidden="true">{symbol}</span>{label}</div>
            <strong><bdi>{value}</bdi></strong>
            <small>{description}</small>
          </article>
        ))}
      </section>
      <div className="overview-panels">
        <section className="card"><h2>آخر عمليات التشغيل</h2><RunList runs={runs.slice(0, 3)} /></section>
        <section className="card trend-card"><h2>تطور معدل نجاح الاختبارات</h2><RunTrend runs={runs} /></section>
      </div>
      <section className="card studio-current">
        <div>
          <h2>{run.phase === "idle" ? "التشغيل الحالي" : <>التشغيل الحالي · <bdi>{runName(run)}</bdi></>}</h2>
          <p className="hint">{run.current || "لسه مفيش تشغيل في الجلسة الحالية."}</p>
        </div>
        <button className="secondary" onClick={onMonitor}>المراقبة المباشرة</button>
      </section>
      <BrowserPreviews run={run} />
    </div>
  );
}
