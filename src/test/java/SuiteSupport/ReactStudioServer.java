/* شرح الملف: يخدم واجهة الاستوديو على نفس الجهاز ويربط اختيارات التشغيل بمشغّل المشروع أو GitHub ونتائجهما. */
package SuiteSupport;

import Plugin_ERP.Util.PropertyReader;
import com.sun.net.httpserver.*;
import java.awt.Desktop;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public final class ReactStudioServer {
    private final Path assets = Path.of("studio/dist").toAbsolutePath();
    private final Path project = Path.of("").toAbsolutePath();
    private final String key =
            Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(new SecureRandom().generateSeed(32));
    private final Path runs = StudioRunHistory.runs(project);
    private final StudioAllureReport allure = new StudioAllureReport(runs);
    private final StudioRunHistory history = new StudioRunHistory(project, allure);
    private final StudioLocalRunner local = new StudioLocalRunner(project, runs, history, allure);
    private final StudioBugReport bugs = new StudioBugReport(project, runs);
    private Process cleanupWindow;
    private final Set<Long> previousActiveGitHub =
            java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final String previousAllureId = allure.latestCompleted();
    private volatile StudioSmokeRun run;
    private volatile String remoteHistoryWarning = "";
    private final StudioGitHubRun github =
            new StudioGitHubRun(new DesktopGitHubClient(), this::recordGitHubHistory);
    private volatile boolean remote;

    public static void main(String[] args) throws Exception {
        new ReactStudioServer().open(Arrays.asList(args).contains("--no-open"));
    }

    private void open(boolean noOpen) throws IOException {
        previousActiveGitHub.addAll(history.activeGitHubRuns());
        if (!Files.isRegularFile(assets.resolve("index.html")))
            throw new IOException("Build ERP Studio before opening it.");
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String authority = "127.0.0.1:" + server.getAddress().getPort();
        server.createContext("/", exchange -> handle(exchange, authority));
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        String url = "http://" + authority + "/#" + key;
        System.out.println("ERP Studio: " + url);
        if (!noOpen) {
            Path edge = Path.of("C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe");
            if (Files.isRegularFile(edge))
                new ProcessBuilder(edge.toString(), "--app=" + url).start();
            else Desktop.getDesktop().browse(URI.create(url));
        }
    }

    private void handle(HttpExchange exchange, String authority) throws IOException {
        try (exchange) {
            if (!authority.equals(exchange.getRequestHeaders().getFirst("Host"))) {
                json(exchange, 403, new JSONObject().put("error", "العنوان غير مسموح"));
                return;
            }
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            if (!path.startsWith("/api/") && method.equals("GET")) {
                asset(exchange, path);
                return;
            }
            String origin = exchange.getRequestHeaders().getFirst("Origin");
            if (!key.equals(exchange.getRequestHeaders().getFirst("X-Studio-Key"))
                    || (origin != null && !origin.equals("http://" + authority))) {
                json(exchange, 403, new JSONObject().put("error", "افتح الاستوديو من الاختصار"));
                return;
            }
            try {
                switch (method + " " + path) {
                    case "GET /api/options" -> json(exchange, 200, options());
                    case "GET /api/state" -> json(exchange, 200, state());
                    case "GET /api/history" -> json(exchange, 200, history());
                    case "POST /api/history/retry" ->
                            json(exchange, 200, retry(body(exchange).getString("localId"), false));
                    case "POST /api/history/issues" -> {
                        var input = body(exchange);
                        String source = local.issueSource(input);
                        json(exchange, 200, local.issues(retry(source, true), source));
                    }
                    case "POST /api/history/mail" -> {
                        local.sendMail(body(exchange));
                        json(exchange, 202, history());
                    }
                    case "POST /api/history/cleanup" -> json(exchange, 200, openCleanup());
                    case "POST /api/history/delete" ->
                            json(exchange, 200, deleteHistory(body(exchange)));
                    case "POST /api/stop", "POST /api/pause", "POST /api/resume" ->
                            json(exchange, 202, controlRun(path, body(exchange)));
                    case "POST /api/github/check" ->
                            json(exchange, 200, github.check(body(exchange)));
                    case "POST /api/github/watch" -> json(exchange, 200, watch(body(exchange)));
                    case "POST /api/run" -> {
                        json(exchange, 202, start(body(exchange)));
                    }
                    case "POST /api/allure" -> json(exchange, 200, openAllure(body(exchange)));
                    case "GET /api/bug-report/history" -> json(exchange, 200, bugs.history());
                    case "POST /api/bug-report/open" ->
                            json(exchange, 200, bugs.open(body(exchange)));
                    case "POST /api/bug-report/folder" ->
                            json(exchange, 200, bugs.folder(body(exchange)));
                    case "POST /api/bug-report/delete" ->
                            json(exchange, 200, bugs.delete(body(exchange)));
                    case "POST /api/bug-report/regenerate" ->
                            json(exchange, 200, bugs.regenerate(body(exchange)));
                    case "POST /api/bug-report/details" ->
                            json(exchange, 200, bugs.details(body(exchange)));
                    case "POST /api/bug-report/classify" ->
                            json(exchange, 200, bugs.classify(body(exchange)));
                    case "POST /api/bug-report/compare" ->
                            json(exchange, 200, bugs.compare(body(exchange)));
                    case "POST /api/bug-report/rerun" ->
                            json(exchange, 200, bugs.rerun(body(exchange)));
                    case "POST /api/report" -> {
                        if (remote) Desktop.getDesktop().browse(URI.create(github.url()));
                        else Desktop.getDesktop().open(report().toFile());
                        json(exchange, 200, new JSONObject());
                    }
                    default ->
                            json(exchange, 404, new JSONObject().put("error", "الطلب غير موجود"));
                }
            } catch (org.json.JSONException invalid) {
                json(exchange, 400, new JSONObject().put("error", "راجع اختيارات التشغيل"));
            } catch (IllegalArgumentException | IllegalStateException invalid) {
                json(exchange, 400, new JSONObject().put("error", invalid.getMessage()));
            } catch (Exception failure) {
                json(
                        exchange,
                        500,
                        new JSONObject()
                                .put("error", "تعذر إكمال الطلب. راجع الاتصال وسجل التشغيل."));
            }
        }
    }

    private static JSONObject body(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readNBytes(65537);
        if (bytes.length > 65536) throw new IllegalArgumentException("طلب التشغيل أكبر من المسموح");
        return new JSONObject(new String(bytes, StandardCharsets.UTF_8));
    }

    private static JSONObject options() {
        var properties = PropertyReader.loadProperties();
        return new JSONObject()
                .put("suites", StudioSelections.catalog(Path.of("")))
                .put("repository", DesktopCommands.repository())
                .put("mail", StudioReportMail.configuration())
                .put("Cloud", BusinessRunTarget.tenants(properties, "Cloud"))
                .put("Test", BusinessRunTarget.tenants(properties, "Test"))
                .put("hesba", StudioSelections.hesba(properties))
                .put(
                        "environment",
                        Objects.toString(PropertyReader.getProperty("Environment"), "Cloud"))
                .put("tenant", Objects.toString(PropertyReader.getProperty("Tenant"), ""));
    }

    static BusinessRunDialog.Selection selection(JSONObject input) {
        return StudioSelections.selection(input);
    }

    private synchronized JSONObject watch(JSONObject input) throws Exception {
        if (run != null && run.active())
            throw new IllegalStateException("استنى التشغيل المحلي يخلص قبل تغيير المتابعة");
        var watched = github.watch(input);
        remote = true;
        return watched;
    }

    private synchronized JSONObject start(JSONObject input) throws IOException {
        if (Boolean.getBoolean("costv2.localOnly")
                && (!RunCodeFingerprint.isCostV2Path(input.optString("suite"))
                        || "github".equals(input.optString("mode"))
                                && !DesktopGitHubRequest.costSuite(input.optString("suite"))))
            throw new IllegalArgumentException(
                    "استوديو التكلفة يسمح بحزم التكلفة فقط؛ GitHub متاح لملفي المشتريات والبيع والمرتجعات");
        if (!Set.of("local", "github").contains(input.optString("mode", "local")))
            throw new IllegalArgumentException("اختار تشغيل محلي أو GitHub");
        if (cleanupOpen()) throw new IllegalStateException("اقفل نافذة التنضيف قبل بدء تشغيل جديد");
        if (!previousActiveGitHub.isEmpty())
            throw new IllegalStateException(
                    "تابع تشغيل GitHub المحفوظ من السجل للتأكد من نهايته قبل بدء تشغيل جديد");
        if (github.active())
            throw new IllegalStateException(
                    "فيه تشغيل GitHub جاري أو إرساله غير مؤكد. تابع رقمه قبل إرسال تشغيل جديد.");
        if (run != null && run.active())
            throw new IllegalStateException("استنى التشغيل المحلي والتنضيف يخلصوا");
        if ("github".equals(input.optString("mode"))) {
            var started = github.start(input);
            remote = true;
            return started;
        }
        if ((run != null && run.active()) || DesktopWorkspaceStatus.active(project))
            throw new IllegalStateException("فيه تشغيل محلي شغال. استنى لما يخلص التنضيف.");
        var preferences = StudioRunOptions.from(input);
        if (!preferences.rerunSource().isEmpty()) {
            StudioFailedReplay.validateSelection(input, retry(preferences.rerunSource(), true));
            local.issues(new JSONObject(), preferences.rerunSource());
        }
        var choice = selection(input);
        remote = false;
        run = local.start(input, choice);
        var started = run;
        return started.snapshot();
    }

    private synchronized JSONObject state() {
        var result =
                (remote
                                ? github.snapshot()
                                : run == null
                                        ? new JSONObject().put("phase", "idle")
                                        : run.snapshot())
                        .put("mode", remote ? "github" : "local")
                        .put(
                                "workspaceBusy",
                                DesktopWorkspaceStatus.active(project) || cleanupOpen())
                        .put("cleanupOpen", cleanupOpen())
                        .put("savedGitHubActive", !previousActiveGitHub.isEmpty());
        if (!remoteHistoryWarning.isEmpty()) result.put("historyWarning", remoteHistoryWarning);
        String id = localAllureId();
        if (!id.isEmpty() && allure.available(id)) result.put("allureRunId", id);
        return result;
    }

    private synchronized JSONObject controlRun(String path, JSONObject input) throws IOException {
        if (remote || run == null || !run.id().equals(input.getString("localId")))
            throw new IllegalStateException("التشغيل اتغير. حدّث المتابعة وحاول تاني");
        if (path.equals("/api/stop")) run.requestStop(input.optBoolean("stopOnly"));
        else run.setPaused(path.equals("/api/pause"));
        return state();
    }

    private void recordGitHubHistory(JSONObject snapshot) {
        try {
            history.rememberGitHub(snapshot);
            if (!snapshot.optBoolean("active"))
                previousActiveGitHub.remove(snapshot.optLong("runId"));
            remoteHistoryWarning = "";
        } catch (IOException unavailable) {
            remoteHistoryWarning = "تعذر حفظ حالة GitHub على الجهاز.";
        }
    }

    private JSONObject history() throws IOException {
        var current = run;
        String activeId = current != null && current.active() ? current.id() : "";
        var runs = history.list(activeId, DesktopWorkspaceStatus.active(project));
        for (int i = 0; i < runs.length(); i++) bugs.enrich(runs.getJSONObject(i));
        return new JSONObject().put("runs", runs);
    }

    private synchronized JSONObject retry(String id, boolean issues) throws IOException {
        var settings = history.retry(id, issues);
        var selection = selection(settings);
        try {
            String original = BusinessRunTarget.normalizeUrl(settings.getString("originalUrl"));
            String configured =
                    BusinessRunTarget.normalizeUrl(selection.target().description().get("url"));
            if (!original.equals(configured))
                throw new IllegalStateException(
                        "رابط البيئة اتغير من وقت التشغيل. راجع إعدادات تشغيل جديد.");
        } finally {
            selection.target().clearSecrets();
        }
        settings.remove("originalUrl");
        return settings;
    }

    private synchronized JSONObject deleteHistory(JSONObject input) throws IOException {
        if ((run != null && run.active()) || github.active() || !previousActiveGitHub.isEmpty())
            throw new IllegalStateException("استنى تأكيد انتهاء التشغيل الجاري قبل حذف السجلات");
        String activeId = run != null && run.active() ? run.id() : "";
        int deleted = history.delete(input, activeId, DesktopWorkspaceStatus.active(project));
        return history().put("deleted", deleted);
    }

    private synchronized boolean cleanupOpen() {
        return cleanupWindow != null && cleanupWindow.isAlive();
    }

    private synchronized JSONObject openCleanup() throws IOException {
        if ((run != null && run.active())
                || github.active()
                || !previousActiveGitHub.isEmpty()
                || DesktopWorkspaceStatus.active(project))
            throw new IllegalStateException("استنى التشغيل الحالي يخلص قبل مراجعة التنضيف");
        if (cleanupWindow != null && cleanupWindow.isAlive())
            throw new IllegalStateException("نافذة مراجعة التنضيف مفتوحة بالفعل");
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        cleanupWindow =
                new ProcessBuilder(
                                java,
                                "-Dfile.encoding=UTF-8",
                                "-cp",
                                System.getProperty("java.class.path"),
                                CleanupRunDialog.class.getName())
                        .directory(project.toFile())
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
        return new JSONObject();
    }

    private synchronized String localAllureId() {
        if (remote) return "";
        return run == null ? previousAllureId : run.id();
    }

    private JSONObject openAllure(JSONObject input) throws Exception {
        if (input.has("runId") && remote) {
            Desktop.getDesktop().browse(URI.create(github.reportArtifact(input.getLong("runId"))));
            return new JSONObject();
        }
        String id = input.getString("localId");
        if (id.isEmpty() || (!id.equals(localAllureId()) && !history.completed(id)))
            throw new IllegalStateException("حدّث صفحة التقارير واختار تشغيل له نتائج متاحة");
        var current = run;
        boolean preview = current != null && current.id().equals(id) && current.active();
        Path report;
        try {
            report = allure.prepare(id, preview);
        } catch (IllegalStateException notReady) {
            throw notReady;
        } catch (IOException unavailable) {
            throw new IllegalStateException(
                    "تعذر قراءة النتائج أو كتابة تقرير Allure", unavailable);
        } catch (Exception unavailable) {
            throw new IllegalStateException(
                    "تعذر توليد تقرير Allure. راجع تثبيت الأداة وحاول تاني", unavailable);
        }
        Desktop.getDesktop().browse(report.toUri());
        return new JSONObject();
    }

    private synchronized Path report() {
        if (run == null || !Files.isRegularFile(run.report()))
            throw new IllegalStateException("التقرير لسه بيتجهز");
        return run.report();
    }

    private void asset(HttpExchange exchange, String path) throws IOException {
        Path file = assets.resolve(path.equals("/") ? "index.html" : path.substring(1)).normalize();
        if (!file.startsWith(assets) || !Files.isRegularFile(file)) {
            json(exchange, 404, new JSONObject().put("error", "الصفحة غير موجودة"));
            return;
        }
        String type =
                file.toString().endsWith(".js")
                        ? "text/javascript"
                        : file.toString().endsWith(".css") ? "text/css" : "text/html";
        exchange.getResponseHeaders()
                .set(
                        "Content-Security-Policy",
                        "default-src 'self'; img-src 'self' data:; style-src 'self'"
                                + " 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'");
        send(exchange, 200, type, Files.readAllBytes(file));
    }

    private static void json(HttpExchange exchange, int status, JSONObject value)
            throws IOException {
        send(
                exchange,
                status,
                "application/json",
                value.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String type, byte[] bytes)
            throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
