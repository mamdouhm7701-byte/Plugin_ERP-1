import { supportsRetention } from "./studioModel";
/* شرح الملف: شاشة الاستوديو لتشغيل حزم المشروع محليًا أو على GitHub ومتابعة نتائجها. */
import { useEffect, useRef, useState, type FormEvent, type ReactNode } from "react";
import { createRoot } from "react-dom/client";
import { motion, MotionConfig } from "motion/react";
import "./studio.css";
import { GuidedSetup } from "./GuidedSetup";
import { initial, type Options, type RunState, type Selection, phases } from "./studioModel";
import { RunMonitor } from "./RunMonitor";
import { RunList, StudioOverview } from "./StudioOverview";
import { BugReportHistory } from "./BugReportHistory";
import { SuitePicker } from "./SuitePicker";

const tabs = [
  ["overview", "الرئيسية", "◈"],
  ["suites", "مستكشف الاختبارات", "☑"],
  ["setup", "إعداد التشغيل", "⚙"],
  ["monitor", "المراقبة المباشرة", "▶"],
  ["history", "سجل التشغيل", "◷"],
  ["reports", "التقارير", "▥"],
  ["github", "GitHub Actions", "◇"],
] as const;

function runIdentity(run: RunState) {
  if (run.localId) return "local:" + run.localId;
  if (run.runId) return "github:" + run.runId;
  return undefined;
}

const key =
  location.hash.slice(1) || sessionStorage.getItem("studio-key") || "";
if (location.hash) {
  sessionStorage.setItem("studio-key", key);
  history.replaceState(null, "", location.pathname);
}
async function api<T>(path: string, body?: object): Promise<T> {
  const response = await fetch("/api/" + path, {
    method: body === undefined ? "GET" : "POST",
    headers: { "X-Studio-Key": key, "Content-Type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const result = await response.json();
  if (!response.ok) throw new Error(result.error || "تعذر الاتصال بالاستوديو");
  return result;
}

function Icon({ children }: { children: ReactNode }) {
  return (
    <span className="icon" aria-hidden="true">
      {children}
    </span>
  );
}
function App() {
  const [checked, setChecked] = useState("");
  const [reference, setReference] = useState("");
  const [watching, setWatching] = useState(false);
  const [options, setOptions] = useState<Options>();
  const [form, setForm] = useState(initial);
  const [run, setRun] = useState<RunState>({ phase: "idle" });
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  const [offline, setOffline] = useState(false);
  const [openingAllure, setOpeningAllure] = useState(false);
  const [runAction, setRunAction] = useState<"stop" | "stop-only" | "pause" | "resume" | null>(null);
  const [tab, setTab] = useState<(typeof tabs)[number][0]>("overview");
  const [runs, setRuns] = useState<RunState[]>([]);
  const [historyError, setHistoryError] = useState("");
  const [historyAction, setHistoryAction] = useState(false);
  const [historyRevision, setHistoryRevision] = useState(0);
  const [historyNotice, setHistoryNotice] = useState("");
  const historyEpoch = useRef(0);
  const deletingHistory = useRef(false);
  const revision = useRef(0);
  const actionInFlight = useRef(false);
  const suiteLabel = (entry: RunState) =>
    options?.suites.find((suite) => suite.path === entry.suitePath)?.label;
  const suiteName = suiteLabel(run);
  const labeledRuns = runs.map((entry) => ({ ...entry, suiteName: suiteLabel(entry) }));
  const currentRunId = runIdentity(run);
  useEffect(() => {
    let alive = true;
    const epoch = ++historyEpoch.current;
    api<{ runs: RunState[] }>("history")
      .then((data) => {
        if (!alive || epoch !== historyEpoch.current) return;
        setRuns(data.runs);
        setHistoryError("");
      })
      .catch(() => {
        if (alive && epoch === historyEpoch.current) setHistoryError("تعذر تحديث سجل التشغيل المحفوظ.");
      });
    return () => { alive = false; };
  }, [currentRunId, run.phase, run.active, run.cleanupOpen, run.mailStatus, historyRevision, tab]);
  useEffect(() => {
    if (!runs.some((entry) => ["pending", "sending"].includes(entry.mailStatus || ""))) return;
    const timer = window.setTimeout(() => setHistoryRevision((value) => value + 1), 3000);
    return () => window.clearTimeout(timer);
  }, [runs]);
  useEffect(() => {
    let alive = true;
    let timer: number;
    api<Options>("options")
      .then((data) => {
        if (!alive) return;
        setOptions(data);
        const environment = data.environment === "Test" ? "Test" : "Cloud";
        setForm((old) => ({
          ...old,
          suite: data.suites.some((suite) => suite.path === old.suite)
            ? old.suite : data.suites[0]?.path || "",
          repository: data.repository || "",
          environment,
          tenant: data[environment].includes(data.tenant)
            ? data.tenant
            : data[environment][0] || "",
        }));
      })
      .catch((e) => {
        if (alive) setError(e.message);
      });
    async function refresh() {
      const requestedAt = revision.current;
      const current = () => alive && !actionInFlight.current && requestedAt === revision.current;
      if (!actionInFlight.current) {
        try {
          const next = await api<RunState>("state");
          if (current()) {
            setRun(next);
            setOffline(false);
          }
        } catch {
          if (current()) setOffline(true);
        }
      }
      if (alive) timer = window.setTimeout(refresh, 3000);
    }
    void refresh();
    return () => {
      alive = false;
      window.clearTimeout(timer);
    };
  }, []);
  async function start(event: FormEvent) {
    event.preventDefault();
    if (actionInFlight.current) return;
    actionInFlight.current = true;
    revision.current++;
    setPending(true);
    setError("");
    try {
      setRun(await api<RunState>("run", {
        ...form,
        shareSalesBrowseData: form.mode === "local" && form.shareSalesBrowseData,
        masterBrowseScope: form.mode === "local" ? form.masterBrowseScope : undefined,
        purchaseFilterScope: form.mode === "local" ? form.purchaseFilterScope : undefined,
        parallelActivityMasters: form.mode === "local" ? form.parallelActivityMasters : undefined,
        cleanUpTestData:
          supportsRetention(form.suite)
            ? form.cleanUpTestData
            : true,
      }));
      setTab("monitor");
    } catch (e) {
      setError((e as Error).message);
    } finally {
      actionInFlight.current = false;
      setPending(false);
    }
  }
  async function watch(selectedReference = reference) {
    if (actionInFlight.current) return;
    actionInFlight.current = true;
    revision.current++;
    setWatching(true);
    setError("");
    try {
      setRun(
        await api<RunState>("github/watch", {
          repository: form.repository,
          reference: selectedReference,
        }),
      );
      setTab("monitor");
    } catch (error) {
      setError((error as Error).message);
    } finally {
      actionInFlight.current = false;
      setWatching(false);
    }
  }
  async function openReport() {
    try {
      await api("report", {});
    } catch (e) {
      setError((e as Error).message);
    }
  }
  async function controlRun(action: "stop" | "stop-only" | "pause" | "resume") {
    if (actionInFlight.current || !run.localId || !run.active || run.stopRequested) return;
    actionInFlight.current = true;
    revision.current++;
    setRunAction(action);
    setError("");
    try {
      const endpoint = action === "stop-only" ? "stop" : action;
      setRun(await api<RunState>(endpoint, { localId: run.localId, stopOnly: action === "stop-only" }));
      setTab("monitor");
    } catch (e) {
      setError((e as Error).message);
    } finally {
      actionInFlight.current = false;
      setRunAction(null);
    }
  }
  async function bugAction(path: string, entry: RunState, extra: object = {}) {
    if (!entry.localId) {
      setError("تقرير الأعطال متاح للتشغيل المحلي أو بعد استيراد نتائج GitHub.");
      return;
    }
    setHistoryAction(true);
    setError("");
    try {
      await api(path, { localId: entry.localId, ...extra });
      setHistoryRevision((value) => value + 1);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setHistoryAction(false);
    }
  }
  async function openBugReport(entry = run) {
    await bugAction("bug-report/open", entry.localId ? entry : { ...entry, localId: entry.allureRunId });
  }
  async function deleteBugReport(entry: RunState) {
    if (!window.confirm("حذف تقرير الأعطال فقط؟ نتائج Allure والأدلة الأصلية وسجلات التنظيف هتفضل محفوظة.")) return;
    await bugAction("bug-report/delete", entry);
  }
  async function rerunBugCases(entry: RunState, extra: object = {}) {
    if (!entry.localId) return;
    setHistoryAction(true);
    setError("");
    try {
      const saved = await api<Partial<Selection> & { limitation?: string }>("bug-report/rerun", { localId: entry.localId, ...extra });
      if (saved.limitation) window.alert(saved.limitation);
      setChecked("");
      setForm((old) => ({ ...old, ...saved }));
      setTab("setup");
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setHistoryAction(false);
    }
  }
  async function compareBugReports(current: string, previous: string) {
    setHistoryAction(true);
    try {
      const result = await api<{ resolved: string[]; stillFailing: string[]; newFailures: string[]; notRetested?: string[]; note: string }>("bug-report/compare", { localId: current, previousId: previous });
      window.alert(`اتحلت: ${result.resolved.length}\nلسه فاشلة: ${result.stillFailing.length}\nفشل جديد: ${result.newFailures.length}\nلم تُعد: ${result.notRetested?.length ?? 0}\n${result.note}`);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setHistoryAction(false);
    }
  }
  async function openAllure(entry = run) {
    const input = entry.mode === "github" ? { runId: entry.runId } : { localId: entry.allureRunId };
    setOpeningAllure(true);
    setError("");
    try {
      await api("allure", input);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setOpeningAllure(false);
    }
  }
  async function prepareRetry(localId: string, issues = false, runId?: number) {
    setHistoryAction(true);
    setError("");
    try {
      const saved = await api<Partial<Selection>>(issues ? "history/issues" : "history/retry", runId ? { runId } : { localId });
      setChecked("");
      setForm((old) => ({ ...old, ...saved }));
      setTab("setup");
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setHistoryAction(false);
    }
  }
  async function reviewCleanup() {
    setHistoryAction(true);
    setError("");
    try {
      await api("history/cleanup", {});
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setHistoryAction(false);
    }
  }
  async function mailReport(entry: RunState) {
    if (historyAction || !options?.mail?.ready) return;
    if (!window.confirm("إرسال التقرير المحفوظ على Gmail إلى:\n" + options.mail.recipients + "؟")) return;
    setHistoryAction(true);
    setError("");
    try {
      const result = await api<{ runs: RunState[] }>("history/mail", entry.localId ? { localId: entry.localId } : { runId: entry.runId });
      setRuns(result.runs);
      setHistoryNotice("طلب إرسال التقرير اتسجل. حالة الإرسال هتتحدث في السجل.");
    } catch (error) { setError((error as Error).message); }
    finally { setHistoryAction(false); }
  }
  async function deleteHistory(entry?: RunState) {
    if (deletingHistory.current || historyAction || offline) return;
    const message = entry
      ? "تحذف التشغيل ده من السجل؟ ملفات النتائج والتقارير وسجلات التنضيف هتفضل محفوظة."
      : "تحذف كل سجلات التشغيل المحفوظة؟ التشغيلات الجارية هتفضل، وملفات النتائج والتقارير وسجلات التنضيف مش هتتمسح.";
    if (!window.confirm(message)) return;
    deletingHistory.current = true;
    historyEpoch.current++;
    setHistoryAction(true);
    setHistoryNotice("");
    setError("");
    try {
      const input = entry ? entry.localId ? { localId: entry.localId } : { runId: entry.runId } : { all: true };
      const result = await api<{ runs: RunState[]; deleted: number }>("history/delete", input);
      setRuns(result.runs);
      setHistoryError("");
      setHistoryNotice(result.deleted ? "تم الحذف من السجل. ملفات التشغيل محفوظة." : "مفيش سجلات متاحة للحذف.");
    } catch (e) {
      setError((e as Error).message);
    } finally {
      deletingHistory.current = false;
      setHistoryAction(false);
      setHistoryRevision((value) => value + 1);
    }
  }
  const lock = Boolean(run.active || pending || watching);
  const startLocked = lock || Boolean(run.cleanupOpen || run.savedGitHubActive);
  function navigate(next: (typeof tabs)[number][0]) {
    if (next === "github") {
      setForm((old) => ({ ...old, mode: "github", rerunSource: "", workers: Math.max(3, old.workers), headless: true }));
    }
    setTab(next);
  }
  return (
    <MotionConfig reducedMotion="user">
      <div className="shell">
        <aside className="rail">
          <div className="brand">
            <span className="mark" aria-hidden="true">
              ◈
            </span>
            <div>
              <strong dir="ltr">Mamdouh QA Studio</strong>
              <small>منصة جودة الاختبارات</small>
            </div>
          </div>
          <div className="nav-label">مساحة العمل</div>
          <nav aria-label="أقسام الاستوديو">
            {tabs.map(([id, label, icon]) => (
              <button key={id} aria-current={tab === id ? "page" : undefined}
                className={tab === id ? "selected" : ""} onClick={() => navigate(id)}>
                <span>{label}</span>
                {id === "monitor" && run.active && <i className="live-dot" />}
                <Icon>{icon}</Icon>
              </button>
            ))}
          </nav>
          <div className="rail-foot">
            <i className="live-dot" />
            <div>
              {(tab === "setup" ? form.mode : run.mode) === "github"
                ? "تشغيل GitHub"
                : "تشغيل محلي"}
              <small>
                {(tab === "setup" ? form.mode : run.mode) === "github"
                  ? "متابعة من جهازك"
                  : "على الجهاز الحالي"}
              </small>
            </div>
          </div>
        </aside>
        <main>
          <header className="top">
            <span>
              مساحة العمل <span className="slash">/</span>{" "}
              {tabs.find(([id]) => id === tab)?.[1]}
            </span>
            <div className="run-history-actions studio-run-controls">
              {run.mode !== "github" && run.active && (
                <>
                  <button className="secondary" disabled={offline || Boolean(runAction) || run.stopRequested}
                    onClick={() => controlRun(run.pauseRequested ? "resume" : "pause")}>
                    {run.pauseRequested ? "▶ استئناف" : "⏸ إيقاف مؤقت"}
                  </button>
                  <button className="secondary stop-run"
                    disabled={offline || Boolean(runAction) || run.stopRequested || run.phase === "cleanup"}
                    onClick={() => controlRun("stop-only")}>
                    {runAction === "stop-only" ? "جاري طلب الإيقاف…" : "■ إيقاف فقط"}
                  </button>
                  <button className="secondary stop-run" disabled={offline || Boolean(runAction) || run.stopRequested}
                    onClick={() => controlRun("stop")}>
                    {run.cleanupEnabled === false
                      ? runAction === "stop" ? "جاري طلب الإيقاف…" : "■ إيقاف واحتفاظ بالبيانات"
                      : runAction === "stop" ? "جاري طلب الإيقاف والتنضيف…" : "■ إيقاف وتنضيف"}
                  </button>
                </>
              )}
              <button className="secondary" disabled={startLocked || run.workspaceBusy || offline || historyAction}
                onClick={reviewCleanup}>تنضيف بقايا التشغيل</button>
            <span className="badge">
              <i className="live-dot" />
              {offline ? "المتابعة متوقفة مؤقتًا" : phases[run.phase]}
            </span>
            </div>
          </header>
          {run.pauseRequested && (
            <div className="notice connection" role="status">
              <span>الإيقاف المؤقت مفعّل. الخطوات الجارية والتنضيف بيكملوا، وباقي الاختبارات هتستنى الاستئناف في نفس الرن. خليك سايب مشغّل الاستوديو مفتوح.</span>
            </div>
          )}
          {run.savedGitHubActive && (
            <div className="notice connection" role="status">
              <span>آخر حالة محفوظة فيها تشغيل GitHub جاري. تابع نفس التشغيل من السجل لتحديث نتيجته.</span>
              <button className="secondary" onClick={() => setTab("history")}>افتح السجل</button>
            </div>
          )}
          {run.cleanupOpen && (
            <div className="notice connection" role="status">
              <span>نافذة مراجعة التنضيف مفتوحة. اختار التشغيل وراجع السجلات هناك، وبعد الانتهاء اقفل النافذة.</span>
            </div>
          )}
          {offline && (
            <div className="notice connection" role="status">
              <span>
                الاتصال بالاستوديو اتقطع. آخر نتيجة ظاهرة ممكن تكون قديمة.
                بنحاول نتصل تاني تلقائيًا.
              </span>
              <button className="secondary" onClick={() => location.reload()}>
                إعادة الاتصال
              </button>
            </div>
          )}
          {error && (
            <div className="notice danger" role="alert">
              <span>{error}</span>
              <button onClick={() => setError("")} aria-label="إغلاق الرسالة">
                ×
              </button>
            </div>
          )}
          {tab === "overview" ? (
            <StudioOverview run={{ ...run, suiteName }} runs={labeledRuns}
              suiteCount={options?.suites.length} onSetup={() => setTab("setup")}
              onMonitor={() => setTab("monitor")} />
          ) : tab === "suites" ? (
            <div className="content">
              <section className="studio-heading">
                <div><h1>مستكشف الاختبارات</h1><p>اختار حزمة من كتالوج مشروع الأتمتة.</p></div>
                <button className="primary" onClick={() => setTab("setup")} disabled={!options}>
                  إعداد التشغيل
                </button>
              </section>
              <section className="card">
                {options ? (
                  <SuitePicker suites={options.suites} value={form.suite} remote={false}
                    onChange={(suite) => setForm({ ...form, suite, mode: "local", rerunSource: "" })} />
                ) : <p className="hint">كتالوج الاختبارات غير متاح حاليًا.</p>}
              </section>
            </div>
          ) : tab === "history" ? (
            <div className="content">
              <section className="studio-heading">
                <div><h1>سجل التشغيل</h1><p>آخر النتائج المحفوظة من التشغيل المحلي وGitHub.</p></div>
                <div className="run-history-actions history-toolbar">
                  <button className="secondary stop-run" disabled={lock || run.savedGitHubActive || offline || historyAction || !runs.some((entry) => !entry.active)}
                    onClick={() => deleteHistory()}>حذف كل السجلات</button>
                  <button className="secondary" disabled={offline || historyAction}
                    onClick={() => setHistoryRevision((value) => value + 1)}>تحديث السجل</button>
                  <button className="secondary" disabled={startLocked || run.workspaceBusy || offline || historyAction}
                    onClick={reviewCleanup}>إعادة التنضيف المحلي</button>
                </div>
              </section>
              {(historyError || run.historyWarning) && (
                <p className="inline-note" role="status">{historyError || run.historyWarning}</p>
              )}
              {historyNotice && <p className="inline-note" role="status">{historyNotice}</p>}
              {!options?.mail?.ready && <p className="inline-note">إعدادات Gmail المحلية مطلوبة للإرسال من السجل. جهّز حساب الإرسال والمستلمين باستخدام Set-ReportMail.ps1.</p>}
              <BugReportHistory
                runs={labeledRuns}
                busy={lock || offline || historyAction}
                onOpen={openBugReport}
                onRegenerate={(entry) => void bugAction("bug-report/regenerate", entry)}
                onDelete={deleteBugReport}
                onRerun={rerunBugCases}
                onCompare={compareBugReports}
                onAllure={openAllure}
                api={api}
              />
              <section className="card">
                <RunList runs={labeledRuns} actions={{
                  busy: lock || Boolean(run.savedGitHubActive) || offline || historyAction,
                  openingAllure,
                  onRetry: prepareRetry,
                  onAllure: openAllure,
                  onBugReport: openBugReport,
                  onBugDelete: deleteBugReport,
                  onBugRegenerate: (entry) => void bugAction("bug-report/regenerate", entry),
                  onBugFolder: (entry) => void bugAction("bug-report/folder", entry),
                  onWatch: watch,
                  onDelete: deleteHistory,
                  onIssues: (entry) => prepareRetry(entry.localId || "", true, entry.runId),
                  onCleanup: reviewCleanup,
                  cleanupBusy: startLocked || Boolean(run.workspaceBusy) || offline || historyAction,
                  onMail: mailReport,
                  mailReady: Boolean(options?.mail?.ready),
                }} />
              </section>
            </div>
          ) : tab === "setup" || tab === "github" ? (
            <motion.div
              key={tab}
              initial={{ opacity: 0, y: 7 }}
              animate={{ opacity: 1, y: 0 }}
              className="content"
            >
              <details className="card existing-watch">
                <summary>عندك رن GitHub شغال بالفعل؟ تابعه من هنا</summary>
                <p>
                  حط رابط التشغيل كاملًا أو رقمه. المتابعة بتقرأ نتيجته؛
                  الاختيارات تحت تخص تشغيل جديد.
                </p>
                <label className="field">
                  <span>رابط أو رقم تشغيل GitHub</span>
                  <input
                    dir="ltr"
                    value={reference}
                    placeholder="https://github.com/owner/repository/actions/runs/123"
                    onChange={(event) => setReference(event.target.value)}
                  />
                </label>
                <button
                  className="secondary"
                  disabled={
                    watching ||
                    pending ||
                    offline ||
                    !reference.trim() ||
                    (run.active && run.mode !== "github")
                  }
                  onClick={() => void watch()}
                >
                  {watching ? "بنتصل بالتشغيل…" : "تابع الرن الموجود"}
                </button>
              </details>
              <GuidedSetup
                options={options}
                form={form}
                onChange={(next) => setForm((old) => old.rerunSource && next.rerunSource ? { ...old, sendMail: next.sendMail, recordVideo: next.recordVideo } : next)}
                locked={startLocked}
                offline={offline}
                workspaceBusy={Boolean(run.workspaceBusy)}
                pending={pending}
                onStart={start}
                api={api}
                checked={checked}
                onChecked={setChecked}
              />
            </motion.div>
          ) : (
            <>
              <RunMonitor
                run={{ ...run, suiteName }}
                reportsOnly={tab === "reports"}
                offline={offline}
                onReport={openReport}
                onAllure={() => void openAllure()}
                openingAllure={openingAllure}
                onBugReport={() => void openBugReport()}
                onSetup={() => setTab("setup")}
              />
              {tab === "reports" && (
                <div className="content">
                  <BugReportHistory
                    runs={labeledRuns}
                    busy={lock || offline || historyAction}
                    onOpen={openBugReport}
                    onRegenerate={(entry) => void bugAction("bug-report/regenerate", entry)}
                    onDelete={deleteBugReport}
                    onRerun={rerunBugCases}
                    onCompare={compareBugReports}
                    onAllure={openAllure}
                    api={api}
                  />
                </div>
              )}
            </>
          )}
        </main>
      </div>
    </MotionConfig>
  );
}

createRoot(document.getElementById("root")!).render(<App />);
