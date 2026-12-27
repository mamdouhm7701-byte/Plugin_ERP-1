/* شرح الملف: يعرض الحالة الحالية والنتائج والتقرير وصور متصفحات GitHub، ويوضح إمتى الرن خلص فعلًا. */
import { motion } from "motion/react";
import { type RunState, phases, phaseHelp, mailMessages } from "./studioModel";
import { runName } from "./StudioOverview";
import { BrowserPreviews } from "./BrowserPreviews";

function duration(seconds = 0) {
  return [Math.floor(seconds / 60), seconds % 60]
    .map((value) => String(value).padStart(2, "0"))
    .join(":");
}

export function RunMonitor({
  run,
  offline,
  reportsOnly,
  onReport,
  onAllure,
  openingAllure,
  onBugReport,
  onSetup,
}: {
  run: RunState;
  offline: boolean;
  reportsOnly: boolean;
  onReport: () => void;
  onAllure: () => void;
  openingAllure: boolean;
  onBugReport: () => void;
  onSetup: () => void;
}) {
  const github = run.mode === "github";
  const allureReady = github ? Boolean(run.runId && !run.active) : Boolean(run.allureRunId);
  const retaining = run.cleanupEnabled === false && run.phase !== "stopped-only";
  const hasCounts = run.phase !== "idle" && (run.mode !== "github" || run.countsAvailable);
  const passed = run.passed ?? 0;
  const failed = run.failed ?? 0;
  const skipped = run.skipped ?? 0;
  const stage =
    run.phase === "idle"
      ? -1
      : run.phase === "setup"
        ? 0
        : run.phase === "running" || run.phase === "stopping"
          ? 1
          : run.phase === "cleanup"
            ? 2
            : run.phase === "blocked" || run.phase === "stopped-only"
              ? -1
              : 3;
  return (
    <motion.div
      key="monitor"
      initial={{ opacity: 0, y: 7 }}
      animate={{ opacity: 1, y: 0 }}
      className="content studio-monitor"
    >
      <section className="studio-heading">
        <div>
          <h1>{reportsOnly ? "تقارير التشغيل" : "المراقبة المباشرة"}</h1>
          <p>{run.mode === "github" ? "متابعة GitHub Actions" : "متابعة التشغيل على جهازك"}</p>
        </div>
        <span className="badge">{retaining && run.phase === "cleanup" ? "حفظ البيانات" : phases[run.phase]}</span>
      </section>
      {run.branchLifecycle?.label && (
        <div className="phase-help" role="status">
          <p>{run.branchLifecycle.label}
            {run.branchLifecycle.hold ? " — الفرع محجوز لحين حل البيانات المعلقة." : ""}
          </p>
        </div>
      )}
      {run.cleanupEnabled !== undefined && (
        <div className="phase-help" role="status">
          <p>
            تنضيف بيانات التجربة: {run.cleanupEnabled ? "مفعّل" : "مقفول"}
            {run.retainedByUser ? " — البيانات محفوظة عمدًا وليست فشل اختبار" : ""}
            {run.cleanupMillis !== undefined && run.cleanupMillis >= 0
              ? ` — مدة خطوة ${retaining ? "الاحتفاظ" : "التنضيف"} ${run.cleanupMillis} مللي ثانية`
              : ""}
            {run.branchLifecycle?.status === "RECOVERY_REQUIRED"
              ? " — فيه فشل تنضيف حقيقي يحتاج مراجعة"
              : ""}
          </p>
        </div>
      )}
      {!reportsOnly && (
        <>
          <section className="card studio-current">
            <div>
              <h2>{run.phase === "idle" ? "التشغيل الحالي" : <bdi>{runName(run)}</bdi>}</h2>
              <p className="hint" role="status">{run.current || phaseHelp.idle}</p>
            </div>
            {run.seconds !== undefined && <bdi className="timer">{duration(run.seconds)}</bdi>}
          </section>
          <div className="phase-help" role="status">
            <span aria-hidden="true">ⓘ</span>
            <p>
              {run.mode === "github"
                ? run.uncertain
                  ? "خد رابط الرن من GitHub واستخدم متابعة رن موجود. إرسال تشغيل جديد متوقف لحد ما يتأكد مصير الطلب."
                  : run.active
                    ? "المتابعة بتتحدث تلقائيًا. افتح تشغيل GitHub لمراجعة اللوج الكامل والتقارير والملفات."
                    : "GitHub أنهى التشغيل. افتح رابط الرن لمراجعة النتيجة والملفات."
                : run.problem || (retaining && run.phase === "cleanup" ? "جاري تسجيل الاحتفاظ بالفرع والبيانات من غير حذف." : run.retainedByUser ? "تم الاحتفاظ بالفرع والبيانات." : phaseHelp[run.phase])}
            </p>
            {run.phase === "idle" && (
              <button className="secondary" onClick={onSetup}>
                جهّز أول تجربة
              </button>
            )}
          </div>
          {run.mode !== "github" && (
            <ol className="timeline" aria-label="مراحل التشغيل">
              {["التجهيز", "الاختبارات", retaining ? "حفظ البيانات" : "التنضيف", "النهاية"].map((name, i) => (
                <li
                  key={name}
                  className={i === stage ? "current" : i < stage ? "done" : ""}
                  aria-current={i === stage ? "step" : undefined}
                >
                  <span>{i < stage ? "✓" : i + 1}</span>
                  {name}
                </li>
              ))}
            </ol>
          )}
          <section className="stats studio-case-counts" aria-label="عداد الحالات" aria-live="polite">
            {[
              [run.totalCases, "الاختبارات المخططة", "neutral"],
              [run.remainingCases, "بلا نتيجة حتى الآن", "neutral"],
              [passed + failed + skipped, "إجمالي النتائج", "neutral"],
              [passed, "نجحت", "success"],
              [failed, "فشلت", "failure"],
              [skipped, "لم تنفّذ", "neutral"],
            ].map(([count, label, style]) => (
              <div className={"card " + style} key={label}>
                <strong>{hasCounts ? count ?? "—" : "—"}</strong>
                <span>{label}</span>
              </div>
            ))}
          </section>
          {run.totalCases !== undefined && <p className="hint">لكل صف بيانات نتيجة مستقلة. يخرج الاختبار من عدّاد «بلا نتيجة» عند تسجيل أول نتيجة له.</p>}
        </>
      )}
      {run.mailStatus && <p className="inline-note" role="status">{mailMessages[run.mailStatus]}</p>}
      <section className="card report">
        <div>
          <h2>تقرير الحالات</h2>
          <p>
            {run.mode === "github"
              ? "التقرير وملفات التشغيل موجودين داخل صفحة الرن بعد رفعهم. تقدر تفتح الصفحة أثناء التنفيذ."
              : run.reportReady
                ? run.phase === "cleanup"
                  ? retaining ? "التقرير جاهز، وجاري تسجيل الاحتفاظ بالبيانات." : "التقرير جاهز، والتنضيف لسه شغال."
                  : run.active
                    ? "التقرير جاهز بالنتائج المسجلة لحد دلوقتي؛ التشغيل لسه ما انتهيش."
                    : "ملخص الحالات والفروقات المسجلة جاهز."
                : run.active
                  ? "التقرير هيظهر هنا لما يجهز."
                  : run.phase === "idle"
                    ? "ابدأ تجربة عشان يتكوّن تقريرها هنا."
                    : "ملف التقرير مش متاح. راجع آخر خطوات التشغيل لمعرفة مكان التوقف."}
          </p>
        </div>
        <button
          className="primary"
          disabled={!run.reportReady || offline}
          onClick={onReport}
        >
          {run.mode === "github" ? "افتح تشغيل GitHub" : "افتح التقرير المبسّط"}
        </button>
      </section>
      <section className="card report">
        <div>
          <h2>تقرير Allure</h2>
          <p>
            {github
              ? "بعد انتهاء الرن، نزّل ملف النتائج من GitHub وفك الضغط، وافتح report-open-directly/index.html."
              : run.allureRunId && run.phase === "idle"
                ? "تقرير آخر تشغيل محلي مكتمل ومحفوظ على جهازك."
                : run.active
                  ? run.allureRunId
                    ? "تقدر تفتحه دلوقتي. دي نسخة من النتائج المسجلة وقت الفتح؛ افتحه تاني بعد انتهاء التشغيل لمراجعة التقرير النهائي."
                    : "تقرير Allure هيتاح مع أول نتيجة مسجلة، من غير انتظار انتهاء التشغيل."
                  : "افتح تقرير Allure بتفاصيل الاختبارات والمرفقات."}
          </p>
        </div>
        <button
          className="primary"
          disabled={!allureReady || offline || openingAllure}
          onClick={onAllure}
        >
          {openingAllure ? "بيجهّز التقرير…" : github ? "نزّل تقرير Allure" : "افتح تقرير Allure"}
        </button>
      </section>
      <section className="card report">
        <div>
          <h2>تقرير الأعطال</h2>
          <p>
            {run.bugReportAvailable
              ? "تقرير الأعطال جاهز. التصنيف يعتمد على الأدلة ولا يؤكد عيب تطبيق تلقائيًا."
              : run.bugReportEvidence
                ? "التقرير غير موجود ويمكن إعادة توليده من نتائج التشغيل المحفوظة."
                : "تقرير الأعطال هيظهر بعد تسجيل نتائج التشغيل."}
          </p>
          {run.bugReportGeneratedAt && <p className="hint">آخر توليد: {new Date(run.bugReportGeneratedAt).toLocaleString("ar-EG")}</p>}
        </div>
        <button className="primary" disabled={offline || (!run.bugReportAvailable && !run.bugReportEvidence && !run.allureRunId && !run.localId)} onClick={onBugReport}>
          فتح تقرير الأعطال
        </button>
      </section>
      {!reportsOnly && <BrowserPreviews run={run} />}
      {!!run.cases?.length && (
        <section className="card results">
          <h2>حالات محتاجة مراجعة</h2>
          <p className="hint">
            افتح التقرير عشان تعرف سبب كل حالة والدليل المسجل ليها.
          </p>
          {run.cases.map((item, i) => (
            <article key={i}>
              <strong>{item.title}</strong>
              <p>{item.reason}</p>
            </article>
          ))}
        </section>
      )}
      {!reportsOnly && !!run.events?.length && (
        <details className="card">
          <summary>سجل التشغيل · آخر الخطوات</summary>
          <ul className="events">
            {run.events.map((event, i) => (
              <li key={i}>{event}</li>
            ))}
          </ul>
        </details>
      )}
    </motion.div>
  );
}
