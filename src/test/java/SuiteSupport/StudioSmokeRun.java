/* شرح الملف: يتابع تقدم رن الاستوديو ويميز جاهزية التقرير من اكتمال التنضيف. */
package SuiteSupport;

import org.json.*;

import java.nio.file.*;
import java.util.ArrayDeque;
import java.util.ArrayList;

final class StudioSmokeRun {
    private final Path output;
    private final String suitePath;
    private final StudioRunOptions options;
    private final long started = System.nanoTime();
    private final ArrayDeque<String> events = new ArrayDeque<>();
    private final ArrayList<String> running = new ArrayList<>();
    private long ended;
    private String phase = "setup";
    private String current = "تجهيز فرع التجربة";
    private boolean active = true;
    private boolean stopRequested;
    private boolean pauseRequested;
    private boolean hrStage;
    private int passed, failed, skipped;
    private JSONObject preview = new JSONObject();
    private JSONArray frames = new JSONArray();

    StudioSmokeRun(Path output) {
        this(output, "");
    }

    StudioSmokeRun(Path output, String suitePath) {
        this(output, suitePath, StudioRunOptions.DEFAULT);
    }

    StudioSmokeRun(Path output, String suitePath, StudioRunOptions options) {
        this.output = output;
        this.suitePath = suitePath;
        this.options = options;
        hrStage = StudioHrRun.isHr(suitePath);
        if (hrStage) current = "تجهيز الدخول لشؤون الموظفين";
    }

    static Path previewDirectory(Path output) {
        return output.resolve("live-preview");
    }

    String id() {
        return output.getFileName().toString();
    }

    Path report() {
        return output.resolve("failure-review/summary.html");
    }

    synchronized boolean active() {
        return active;
    }

    synchronized void requestStop() throws java.io.IOException {
        requestStop(false);
    }

    synchronized void requestStop(boolean stopOnly) throws java.io.IOException {
        if (!active || stopRequested) return;
        if (stopOnly && hrStage)
            throw new IllegalArgumentException("شؤون الموظفين بتوقف بعد تنضيف بيانات الحالة");
        if (stopOnly && phase.equals("cleanup"))
            throw new IllegalStateException(
                    "التنضيف بدأ بالفعل. تقدر توقف الجولات التالية بخيار إيقاف وتنضيف");
        StudioStopControl.request(output, stopOnly);
        stopRequested = true;
        pauseRequested = false;
        if (phase.equals("cleanup")) {
            current = "تم طلب الإيقاف؛ بنكمّل التنضيف ومش هنبدأ جولات جديدة";
        } else {
            phase = "stopping";
            current =
                    stopOnly
                            ? "تم طلب الإيقاف فقط. بنستنى الخطوات الجارية تخلص"
                            : "تم طلب الإيقاف؛ بنستنى الحالة الجارية وبعدها ننضف بيانات التجربة";
        }
    }

    synchronized void setPaused(boolean paused) throws java.io.IOException {
        if (!active || stopRequested)
            throw new IllegalStateException("التشغيل مش متاح للإيقاف المؤقت أو الاستئناف");
        StudioStopControl.setPaused(output, paused);
        pauseRequested = paused;
    }

    void execute(BusinessRunDialog.Selection choice) {
        int code = 2;
        try {
            code = DesktopRunProcess.run(choice, output, this::progress, true, options);
        } catch (Exception | AssertionError failure) {
            System.err.println("React Studio runner failed: " + failure.getClass().getSimpleName());
        } finally {
            complete(code);
        }
    }

    synchronized void complete(int code) {
        refreshPreview();
        active = false;
        ended = System.nanoTime();
        phase =
                switch (code) {
                    case 0 -> "done";
                    case 1 -> "failed";
                    default -> "blocked";
                };
        current =
                switch (code) {
                    case 0 -> "الاختبارات والتنضيف خلصوا";
                    case 1 -> "التنضيف خلص وفيه حالات محتاجة مراجعة";
                    default -> "التشغيل توقف قبل تأكيد اكتمال التنضيف";
                };
        if (stopRequested && code < 2) {
            phase = "stopped";
            current = "تم إيقاف التشغيل وتنضيف بيانات التجربة";
        }
        if (stopRequested) {
            try {
                var marker =
                        new JSONObject(Files.readString(output.resolve("round-completion.json")));
                if (StudioStopControl.stoppedWithoutCleanup(marker)) {
                    phase = "stopped-only";
                    current = "تم إيقاف التشغيل. تقدر تراجع بقايا التجربة من شاشة التنضيف";
                }
            } catch (java.io.IOException | JSONException unavailable) {
                // Keep the unconfirmed outcome if the child never saved its completion.
            }
        }
    }

    synchronized void progress(String line) {
        if (stopRequested && !line.equals("[Studio] cleanup")) {
            if (line.startsWith("[نجحت]")) passed++;
            else if (line.startsWith("[فشلت")) failed++;
            else if (line.startsWith("[لم تنفذ]")) skipped++;
            return;
        }
        if (line.startsWith("[بدأت جولة البيزنس]") || line.equals("[Studio] setup")) {
            phase = "setup";
            current = line.equals("[Studio] setup") ? "تجهيز تركيبة الضريبة والخصم التالية" : line;
            return;
        }
        if (line.equals("[Studio] cleanup")) {
            phase = "cleanup";
            current = "تنضيف فرع وبيانات التجربة";
            return;
        }
        if (line.equals("[Studio] hr")) {
            hrStage = true;
            phase = "setup";
            current = "تجهيز الدخول لشؤون الموظفين";
            running.clear();
            return;
        }
        if (line.startsWith("[بدأت الحالة")) {
            phase = "running";
            current = line.substring(line.indexOf(']') + 1).strip();
            running.add(current);
        } else {
            if (line.startsWith("[نجحت]")) passed++;
            else if (line.startsWith("[فشلت")) failed++;
            else if (line.startsWith("[لم تنفذ]")) skipped++;
            else return;
            int duration = line.lastIndexOf(" | ");
            if (duration > line.indexOf(']'))
                running.remove(line.substring(line.indexOf(']') + 1, duration).strip());
            if (phase.equals("running"))
                current = running.isEmpty() ? "في انتظار الحالة التالية" : running.getLast();
        }
        events.addFirst(line);
        while (events.size() > 12) events.removeLast();
    }

    private void refreshPreview() {
        Path folder = previewDirectory(output);
        if (!Files.isRegularFile(folder.resolve("state.json"))) return;
        try {
            var snapshot = DesktopLiveSnapshot.read(folder);
            frames = StudioGitHubRun.encode(snapshot);
            preview = snapshot.state();
        } catch (Exception unavailable) {
            // A browser or the listener may still be writing the next snapshot.
        }
    }

    synchronized JSONObject snapshot() {
        if (active) refreshPreview();
        var activeCases = active ? preview.optJSONArray("active") : null;
        var cases = new JSONArray();
        Path summary = report().resolveSibling("summary.json");
        if (Files.isRegularFile(summary))
            try {
                var rows = new JSONObject(Files.readString(summary)).getJSONArray("cases");
                for (int i = 0; i < Math.min(rows.length(), 10); i++) {
                    var row = rows.getJSONObject(i);
                    cases.put(
                            new JSONObject()
                                    .put("title", row.optString("title"))
                                    .put("reason", row.optString("reason"))
                                    .put("status", row.optString("status")));
                }
            } catch (java.io.IOException | JSONException unavailable) {
                // The next refresh can read a report that is still being written.
            }
        return new JSONObject()
                .put("localId", id())
                .put("suitePath", suitePath)
                .put("hrStage", hrStage)
                .put(
                        "branchLifecycle",
                        BranchLifecycleView.read(Path.of("").toAbsolutePath(), output))
                .put("phase", phase)
                .put("active", active)
                .put("stopRequested", stopRequested)
                .put("pauseRequested", active && pauseRequested)
                .put("mailStatus", StudioReportMail.status(output))
                .put("current", current)
                .put("problem", active ? "" : StudioFailedReplay.preparationProblem(output))
                .put("passed", Math.max(passed, preview.optInt("passed")))
                .put("failed", Math.max(failed, preview.optInt("failed")))
                .put("skipped", Math.max(skipped, preview.optInt("skipped")))
                .put("totalCases", preview.opt("totalCases"))
                .put("remainingCases", preview.opt("remainingCases"))
                .put("previewUpdatedAt", preview.optString("updatedAt"))
                .put("activeCases", activeCases == null ? new JSONArray() : activeCases)
                .put("frames", frames)
                .put("reportReady", Files.isRegularFile(report()))
                .put(
                        "seconds",
                        ((ended == 0 ? System.nanoTime() : ended) - started) / 1_000_000_000L)
                .put("events", events)
                .put("cases", cases);
    }
}
