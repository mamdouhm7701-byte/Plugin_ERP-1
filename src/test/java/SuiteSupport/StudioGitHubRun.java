/* شرح الملف: يرسل تشغيل GitHub بعد التحقق، ويتابع رقمه وصور المتصفحات، ويمنع تكرار الطلب لو الإرسال غير مؤكد. */
package SuiteSupport;

import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import org.json.*;

final class StudioGitHubRun {
    private final DesktopGitHubClient client;
    private final java.util.function.Consumer<JSONObject> recordHistory;
    private final ScheduledExecutorService worker =
            Executors.newSingleThreadScheduledExecutor(
                    task -> {
                        var thread = new Thread(task, "studio-github");
                        thread.setDaemon(true);
                        return thread;
                    });
    private String checkedRepository = "", checkedBranch = "";
    private String phase = "idle", current = "", error = "", url = "", updatedAt = "";
    private boolean active, uncertain;
    private boolean supportsRunOptions, supportsRetention, supportsProduct;
    private String suitePath = "";
    private Boolean cleanupEnabled;
    private DesktopGitHubClient.Receipt receipt;
    private JSONObject preview = new JSONObject();
    private JSONArray frames = new JSONArray();

    StudioGitHubRun(DesktopGitHubClient client) {
        this(client, state -> {});
    }

    StudioGitHubRun(
            DesktopGitHubClient client, java.util.function.Consumer<JSONObject> recordHistory) {
        this.client = client;
        this.recordHistory = recordHistory;
        worker.scheduleWithFixedDelay(this::refresh, 15, 15, TimeUnit.SECONDS);
    }

    JSONObject check(JSONObject input) throws Exception {
        String repository = input.getString("repository").strip();
        String branch = input.getString("branch").strip();
        synchronized (this) {
            checkedRepository = "";
            checkedBranch = "";
        }
        DesktopGitHubClient.Connection connection;
        synchronized (client) {
            connection = client.check(repository, branch);
        }
        synchronized (this) {
            checkedRepository = repository;
            checkedBranch = branch;
            supportsRunOptions = connection.runOptions();
            supportsRetention = connection.retention();
            supportsProduct = connection.product();
        }
        return new JSONObject()
                .put("user", connection.user())
                .put("repository", repository)
                .put("branch", branch)
                .put("message", "الاتصال جاهز. هيتشغّل الكود المرفوع على الفرع ده.");
    }

    synchronized boolean active() {
        return active;
    }

    synchronized JSONObject start(JSONObject input) {
        if (input.optBoolean("shareSalesBrowseData")
                || !"case".equals(input.optString("paginationScope", "case"))
                || input.has("masterBrowseScope")
                || input.has("purchaseFilterScope")
                || input.has("parallelActivityMasters"))
            throw new IllegalArgumentException(
                    "مشاركة بيانات الاستعراض وPagination متاحة محليًا فقط؛ اقفلها قبل تشغيل"
                            + " GitHub");
        if (!input.optString("rerunSource").isEmpty())
            throw new IllegalArgumentException(
                    "إعادة المشاكل المحفوظة بتتجهّز محليًا؛ جهّز تشغيل GitHub عادي لو عايز تعيد"
                            + " الحزمة كلها");
        if (active) throw new IllegalStateException("فيه تشغيل GitHub جاري أو طلب إرساله غير مؤكد");
        String suite = StudioSelections.suite(input);
        var request =
                new DesktopGitHubRequest(
                        input.getString("repository"),
                        input.getString("branch"),
                        input.getString("runner"),
                        suite,
                        StudioSelections.draft(input),
                        input.optBoolean("sendMail"),
                        input.optBoolean("recordVideo"),
                        !input.optBoolean("cleanUpTestData", true));
        if (request.retainTestData() && !supportsRetention)
            throw new IllegalArgumentException(
                    "الفرع أو الحزمة لا يدعم عدم التنضيف. راجع إعدادات GitHub.");
        if (!request.repository().equals(checkedRepository)
                || !request.branch().equals(checkedBranch))
            throw new IllegalArgumentException("تحقق من المستودع والفرع قبل البداية");
        if (request.hesba() && !supportsProduct)
            throw new IllegalArgumentException(
                    "الفرع ده مش بيدعم حسبة. اختار فرع فيه اختيار النظام في erp-live.yml واتحقق تاني.");
        if ((request.sendMail() || request.recordVideo()) && !supportsRunOptions)
            throw new IllegalArgumentException(
                    "الفرع محتاج نسخة erp-live.yml الجديدة عشان البريد والفيديو. ارفع التعديل"
                            + " واتحقق من الاتصال تاني");
        active = true;
        uncertain = false;
        receipt = null;
        suitePath = suite;
        cleanupEnabled = !request.retainTestData();
        phase = "setup";
        current = "بنرسل الطلب إلى GitHub. استنى تأكيد رقم التشغيل.";
        error = "";
        preview = new JSONObject();
        frames = new JSONArray();
        url =
                "https://github.com/"
                        + request.repository()
                        + "/actions/workflows/"
                        + DesktopGitHubClient.WORKFLOW;
        worker.execute(() -> dispatch(request));
        return snapshot();
    }

    void dispatch(DesktopGitHubRequest request) {
        try {
            DesktopGitHubClient.Receipt sent;
            synchronized (client) {
                sent = client.dispatch(request);
            }
            synchronized (this) {
                receipt = sent;
                url = sent.url();
                uncertain = sent.id() == 0;
                current =
                        uncertain
                                ? "الطلب اتبعت لكن رقمه مش مؤكد. افتح GitHub وخد رابط الرن، ثم"
                                        + " استخدم متابعة رن موجود."
                                : "التشغيل اتسجل. بننتظر حالة جهاز GitHub.";
                recordHistory.accept(snapshot());
            }
            if (sent.id() > 0) refresh();
        } catch (Exception failure) {
            synchronized (this) {
                uncertain = true;
                phase = "blocked";
                current = "إرسال الطلب غير مؤكد. افتح GitHub وراجع Actions قبل أي محاولة جديدة.";
                error = "استخدم متابعة رن موجود بعد معرفة رقمه، عشان مايتبعتش تشغيل مكرر.";
            }
        }
    }

    JSONObject watch(JSONObject input) throws Exception {
        var selected =
                DesktopGitHubClient.reference(
                        input.optString("repository"), input.getString("reference"));
        synchronized (this) {
            if (active
                    && !uncertain
                    && (receipt == null
                            || receipt.id() != selected.id()
                            || !receipt.repository().equals(selected.repository())))
                throw new IllegalStateException("تابع التشغيل الحالي لحد ما يخلص قبل تغيير الرن");
        }
        DesktopGitHubClient.Progress progress;
        synchronized (client) {
            progress = client.progress(selected);
        }
        synchronized (this) {
            if (!selected.equals(receipt)) {
                suitePath = "";
                cleanupEnabled = null;
            }
            receipt = selected;
            url = selected.url();
            uncertain = false;
            preview = new JSONObject();
            frames = new JSONArray();
            apply(progress);
            recordHistory.accept(snapshot());
        }
        worker.execute(() -> refresh(true));
        return snapshot();
    }

    private void apply(DesktopGitHubClient.Progress progress) {
        active = !progress.completed();
        phase =
                progress.completed()
                        ? progress.conclusion().equals("success")
                                ? "done"
                                : progress.conclusion().equals("failure") ? "failed" : "blocked"
                        : progress.status().equals("in_progress") ? "running" : "setup";
        current =
                progress.completed()
                        ? "GitHub أنهى التشغيل. النتيجة: "
                                + DesktopGitHubClient.resultLabel(progress.conclusion())
                        : progress.step();
        error = "";
        updatedAt = java.time.Instant.now().toString();
    }

    void refresh() {
        refresh(false);
    }

    private void refresh(boolean includeCompleted) {
        DesktopGitHubClient.Receipt selected;
        synchronized (this) {
            if ((!active && !includeCompleted) || uncertain || receipt == null || receipt.id() < 1)
                return;
            selected = receipt;
        }
        try {
            DesktopGitHubClient.Progress progress;
            Optional<DesktopLiveSnapshot> snapshot;
            synchronized (client) {
                progress = client.progress(selected);
                try {
                    snapshot = client.preview(selected);
                } catch (Exception unavailable) {
                    snapshot = Optional.empty();
                }
            }
            synchronized (this) {
                if (!selected.equals(receipt)) return;
                apply(progress);
                if (snapshot.isPresent()) {
                    preview = snapshot.get().state();
                    frames = encode(snapshot.get());
                }
                recordHistory.accept(snapshot());
            }
        } catch (Exception unavailable) {
            synchronized (this) {
                error = "تعذر تحديث GitHub. آخر حالة ممكن تكون قديمة؛ بنحاول تاني تلقائيًا.";
            }
        }
    }

    static JSONArray encode(DesktopLiveSnapshot snapshot) throws Exception {
        var result = new JSONArray();
        for (var frame : snapshot.frames()) {
            var bytes = new ByteArrayOutputStream();
            ImageIO.write(frame.image(), "jpg", bytes);
            result.put(
                    new JSONObject()
                            .put("worker", frame.worker())
                            .put("capturedAt", frame.capturedAt())
                            .put(
                                    "image",
                                    "data:image/jpeg;base64,"
                                            + Base64.getEncoder()
                                                    .encodeToString(bytes.toByteArray())));
        }
        return result;
    }

    String reportArtifact(long runId) throws Exception {
        DesktopGitHubClient.Receipt selected;
        synchronized (this) {
            if (active || receipt == null || receipt.id() != runId)
                throw new IllegalStateException("حدّث صفحة التقارير بعد اكتمال تشغيل GitHub");
            selected = receipt;
        }
        synchronized (client) {
            return client.reportArtifact(selected);
        }
    }

    synchronized String url() {
        if (url.isBlank()) throw new IllegalStateException("لسه مفيش رابط تشغيل");
        return url;
    }

    synchronized JSONObject snapshot() {
        var result =
                new JSONObject()
                        .put("mode", "github")
                        .put("suitePath", suitePath)
                        .put("cleanupEnabled", cleanupEnabled)
                        .put("phase", phase)
                        .put("active", active)
                        .put("uncertain", uncertain)
                        .put("current", current)
                        .put("remoteError", error)
                        .put("url", url)
                        .put("updatedAt", updatedAt)
                        .put("previewUpdatedAt", preview.optString("updatedAt"))
                        .put("frames", frames)
                        .put("reportReady", !url.isBlank())
                        .put("countsAvailable", preview.has("passed"))
                        .put("passed", preview.optInt("passed"))
                        .put("failed", preview.optInt("failed"))
                        .put("skipped", preview.optInt("skipped"))
                        .put("totalCases", preview.opt("totalCases"))
                        .put("remainingCases", preview.opt("remainingCases"));
        if (receipt != null && receipt.id() > 0) result.put("runId", receipt.id());
        result.put("previewPhase", preview.optString("phase"));
        result.put("problem", preview.optString("problem"));
        result.put(
                "activeCases",
                preview.optJSONArray("active") == null
                        ? new JSONArray()
                        : preview.getJSONArray("active"));
        return result;
    }

    void close() {
        worker.shutdownNow();
        client.close();
    }
}
