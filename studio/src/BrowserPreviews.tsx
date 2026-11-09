import type { RunState } from "./studioModel";

function displayTime(value?: string) {
  if (!value || !Number.isFinite(Date.parse(value))) return "غير متاح";
  return new Date(value).toLocaleString("ar-EG");
}

export function BrowserPreviews({ run }: { run: RunState }) {
  const frames = run.frames ?? [];
  const activeCases = run.active ? run.activeCases ?? [] : [];
  return (
    <section className="card remote-preview" aria-label="المتصفحات">
      <h2>المتصفحات</h2>
      {run.mode === "github" && run.runId && (
        <p className="hint">
          رقم تشغيل GitHub <bdi>{run.runId}</bdi> · آخر متابعة{" "}
          <bdi>{displayTime(run.updatedAt)}</bdi>
        </p>
      )}
      {run.remoteError && <p className="inline-note" role="status">{run.remoteError}</p>}
      {run.problem && <p className="inline-note">{run.problem}</p>}
      {!frames.length && (
        <p className="hint">
          {run.phase === "idle"
            ? "اللقطات بتظهر هنا بعد بدء التشغيل وفتح المتصفحات."
            : run.active
              ? "مستنيين أول لقطة متاحة بعد الدخول للبرنامج."
              : "مفيش لقطات متاحة للتشغيل ده."}
        </p>
      )}
      {!frames.length && activeCases.length > 0 && (
        <ul className="events">
          {activeCases.map((item) => <li key={item.thread + ":" + item.label}>{item.label}</li>)}
        </ul>
      )}
      {frames.length > 0 && (
        <div className="preview-grid studio-browser-grid">
          {frames.map((frame, i) => {
            const current = activeCases.find((item) => String(item.thread) === frame.worker);
            return (
              <figure key={frame.worker}>
                <figcaption>
                  <strong>المتصفح {i + 1}</strong>
                  {current && <span>{current.label}</span>}
                </figcaption>
                <img src={frame.image} alt={"آخر لقطة للمتصفح " + (i + 1)} />
                <small>وقت اللقطة <bdi>{displayTime(frame.capturedAt)}</bdi></small>
              </figure>
            );
          })}
        </div>
      )}
    </section>
  );
}
