package SuiteSupport;

import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import org.json.*;

final class StudioRunHistory {
    private static final String LOCAL_ID = "[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}";
    private static final int LIMIT = 40;
    private final Path runs;
    private final Path github;
    private final Path project;
    private final StudioAllureReport allure;
    private String lastRemoteSnapshot = "";

    static Path runs(Path project) {
        return project.resolve(
                Boolean.getBoolean("costv2.localOnly")
                        ? "target/cost-v2-workspace/runs"
                        : "target/react-studio-runs");
    }

    StudioRunHistory(Path project, StudioAllureReport allure) {
        this.project = project;
        this.runs = runs(project);
        this.github =
                project.resolve(
                        Boolean.getBoolean("costv2.localOnly")
                                ? "target/cost-v2-workspace/github-history"
                                : "target/studio-github-history");
        this.allure = allure;
    }

    synchronized JSONArray list(String activeLocalId, boolean workspaceBusy) throws IOException {
        var visible = new ArrayList<JSONObject>();
        for (var entry : entries(activeLocalId, workspaceBusy)) {
            if (entry.optBoolean("hidden") && !entry.optBoolean("active")) continue;
            entry.remove("hidden");
            visible.add(entry);
            if (visible.size() == LIMIT) break;
        }
        return new JSONArray(visible);
    }

    private List<JSONObject> entries(String activeLocalId, boolean workspaceBusy)
            throws IOException {
        var items = new ArrayList<JSONObject>();
        for (var dir : recent(runs)) {
            String id = dir.getFileName().toString();
            if (id.equals(activeLocalId)) continue;
            try {
                if (localFolder(id) == null) continue;
                var request = read(dir.resolve("request.json"));
                if (request.isEmpty()) continue;
                Path completion = dir.resolve("round-completion.json");
                var marker = read(completion);
                if (workspaceBusy && !validCompletion(marker)) continue;
                boolean confirmed = validCompletion(marker) && marker.getBoolean("cleaned");
                int code = marker.optInt("exitCode", 2);
                boolean canRetry = confirmed && code < 2 && !scopedCostRequest(request);
                boolean stoppedOnly =
                        validCompletion(marker) && StudioStopControl.stoppedWithoutCleanup(marker);
                int issueCount = StudioFailedReplay.count(project, dir);
                var entry =
                        new JSONObject()
                                .put("mode", "local")
                                .put("localId", id)
                                .put("hidden", hidden(dir.resolve("history-hidden.json")))
                                .put("suitePath", StudioSelections.savedSuite(request))
                                .put(
                                        "phase",
                                        stoppedOnly
                                                ? "stopped-only"
                                                : confirmed
                                                                && code < 2
                                                                && marker.optBoolean("stopped")
                                                        ? "stopped"
                                                        : confirmed && code == 0
                                                                ? "done"
                                                                : confirmed && code == 1
                                                                        ? "failed"
                                                                        : "blocked")
                                .put("canRetry", canRetry)
                                .put("issueCount", issueCount)
                                .put(
                                        "canRetryIssues",
                                        issueCount > 0 && !scopedCostRequest(request))
                                .put("problem", StudioFailedReplay.preparationProblem(dir))
                                .put("mailStatus", StudioReportMail.status(dir))
                                .put("sendMail", request.optBoolean("sendMail"))
                                .put("recordVideo", request.optBoolean("recordVideo"))
                                .put(
                                        "recordedAt",
                                        timestamp(
                                                Files.isRegularFile(completion)
                                                        ? completion
                                                        : dir.resolve("request.json")));
                entry.put(
                        "branchLifecycle", BranchLifecycleView.read(project.toAbsolutePath(), dir));
                var summary = read(dir.resolve("failure-review/summary.json"));
                var preview = read(dir.resolve("live-preview/state.json"));
                planCounts(entry, preview);
                if (summary.has("passed")
                        && summary.has("failedOrBroken")
                        && summary.has("skipped")) counts(entry, summary, "failedOrBroken");
                else counts(entry, preview, "failed");
                boolean reportAvailable = allure.available(id);
                entry.put("canMail", reportAvailable);
                if (validCompletion(marker) && reportAvailable) entry.put("allureRunId", id);
                items.add(entry);
            } catch (IOException | JSONException | IllegalArgumentException invalid) {
                // A missing or incomplete run must not prevent other entries being shown.
            }
        }
        items.addAll(githubEntries());
        items.sort(
                Comparator.comparing((JSONObject item) -> item.optString("recordedAt")).reversed());
        return items;
    }

    private List<JSONObject> githubEntries() throws IOException {
        var items = new ArrayList<JSONObject>();
        for (var file : recent(github)) {
            if (!file.getFileName().toString().matches("[1-9][0-9]*\\.json")) continue;
            try {
                var entry = read(file);
                if (!entry.isEmpty()
                        && file.getFileName().toString().equals(entry.optLong("runId") + ".json")
                        && canonicalUrl(entry).isPresent()) {
                    entry.put("url", canonicalUrl(entry).orElseThrow());
                    entry.put("savedSnapshot", true);
                    entry.put(
                            "mailStatus",
                            StudioReportMail.status(remoteMail(entry.getLong("runId"))));
                    entry.put(
                            "hidden",
                            hidden(github.resolve(entry.getLong("runId") + ".hidden.json")));
                    items.add(entry);
                }
            } catch (IOException | JSONException invalid) {
                // A damaged history file is not a confirmed GitHub run.
            }
        }
        return items;
    }

    Set<Long> activeGitHubRuns() throws IOException {
        var result = new HashSet<Long>();
        for (var entry : githubEntries()) {
            if ("github".equals(entry.optString("mode")) && entry.optBoolean("active"))
                result.add(entry.getLong("runId"));
        }
        return result;
    }

    private static List<Path> recent(Path folder) throws IOException {
        if (!Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)) return List.of();
        try (var entries = Files.list(folder)) {
            return entries.sorted(Comparator.comparing(StudioRunHistory::timestamp).reversed())
                    .toList();
        }
    }

    synchronized int delete(JSONObject input, String activeLocalId, boolean workspaceBusy)
            throws IOException {
        boolean all = input.optBoolean("all");
        String localId = input.optString("localId");
        long remoteId = input.optLong("runId");
        if (all ? input.has("localId") || input.has("runId") : localId.isEmpty() == (remoteId < 1))
            throw new IllegalArgumentException("اختار سجل واحد أو حذف كل السجلات");
        var candidates = entries(activeLocalId, workspaceBusy);
        var selected =
                candidates.stream()
                        .filter(
                                entry ->
                                        all
                                                || (!localId.isEmpty()
                                                        && localId.equals(
                                                                entry.optString("localId")))
                                                || (remoteId > 0
                                                        && remoteId == entry.optLong("runId")))
                        .toList();
        if (!all && selected.isEmpty())
            throw new IllegalArgumentException("السجل غير موجود أو التشغيل لسه جاري؛ حدّث السجل");
        if (!all && selected.getFirst().optBoolean("active"))
            throw new IllegalStateException("استنى التشغيل الجاري يخلص قبل حذف سجله");
        int deleted = 0;
        for (var entry : selected) {
            if (entry.optBoolean("active") || entry.optBoolean("hidden")) continue;
            Path marker;
            if ("local".equals(entry.getString("mode"))) {
                Path folder = localFolder(entry.getString("localId"));
                if (folder == null) throw new IOException("History directory changed");
                marker = folder.resolve("history-hidden.json");
            } else {
                if (!github.toRealPath().equals(github.toAbsolutePath().normalize()))
                    throw new IOException("Invalid Studio GitHub history directory");
                marker = github.resolve(entry.getLong("runId") + ".hidden.json");
            }
            try {
                Files.writeString(
                        marker,
                        new JSONObject().put("deletedAt", Instant.now().toString()).toString(),
                        StandardOpenOption.CREATE_NEW);
                deleted++;
            } catch (FileAlreadyExistsException alreadyDeleted) {
                if (!hidden(marker)) throw new IOException("Invalid history deletion marker");
            }
        }
        return deleted;
    }

    private static boolean hidden(Path marker) {
        return Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS);
    }

    private static String timestamp(Path path) {
        try {
            return Files.getLastModifiedTime(path, LinkOption.NOFOLLOW_LINKS)
                    .toInstant()
                    .toString();
        } catch (IOException unavailable) {
            return Instant.EPOCH.toString();
        }
    }

    synchronized void rememberGitHub(JSONObject state) throws IOException {
        var url = canonicalUrl(state);
        if (url.isEmpty()) return;
        var entry =
                new JSONObject()
                        .put("mode", "github")
                        .put("url", url.get())
                        .put("runId", state.getLong("runId"))
                        .put("phase", state.getString("phase"))
                        .put("suitePath", state.optString("suitePath"))
                        .put("active", state.optBoolean("active"));
        if (state.optBoolean("countsAvailable")) counts(entry, state, "failed");
        planCounts(entry, state);
        String fingerprint = entry.toString();
        if (fingerprint.equals(lastRemoteSnapshot)) return;
        entry.put("recordedAt", Instant.now().toString());
        Files.createDirectories(github);
        if (!github.toRealPath().equals(github.toAbsolutePath().normalize()))
            throw new IOException("Invalid Studio GitHub history directory");
        Path tmp = Files.createTempFile(github, "history-", ".tmp");
        try {
            Files.writeString(tmp, entry.toString());
            Path file = github.resolve(state.getLong("runId") + ".json");
            try {
                Files.move(
                        tmp,
                        file,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unavailable) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            lastRemoteSnapshot = fingerprint;
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static Optional<String> canonicalUrl(JSONObject state) {
        long id = state.optLong("runId");
        String value = state.optString("url");
        if (id < 1 || value.isBlank()) return Optional.empty();
        try {
            var receipt = DesktopGitHubClient.reference("", value);
            return receipt.id() == id ? Optional.of(receipt.url()) : Optional.empty();
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    boolean completed(String id) throws IOException {
        Path folder = localFolder(id);
        return folder != null && validCompletion(read(folder.resolve("round-completion.json")));
    }

    boolean recorded(String id) throws IOException {
        Path folder = localFolder(id);
        return folder != null && !read(folder.resolve("request.json")).isEmpty();
    }

    JSONObject remote(long id) throws IOException {
        if (id < 1) throw new IllegalArgumentException("اختار تشغيل GitHub محفوظ");
        var entry = read(github.resolve(id + ".json"));
        if (entry.optLong("runId") != id
                || canonicalUrl(entry).isEmpty()
                || entry.optBoolean("active"))
            throw new IllegalStateException(
                    "حدّث متابعة GitHub لحد تأكيد انتهاء التشغيل قبل استخدام تقريره");
        return entry;
    }

    Path remoteMail(long id) {
        return github.resolve(id + "-mail");
    }

    JSONObject retry(String id) throws IOException {
        return retry(id, false);
    }

    static boolean scopedCostRequest(JSONObject request) {
        return RunCodeFingerprint.isCostV2Level(request.optString("level"))
                && List.of(
                                "costV2TestNames",
                                "costV2OpeningPaths",
                                "costV2PurchaseConfigurations",
                                "costV2PurchaseScope",
                                "costV2OpeningRecipes")
                        .stream()
                        .anyMatch(request::has);
    }

    JSONObject retry(String id, boolean issues) throws IOException {
        Path folder = localFolder(id);
        if (folder == null) throw new IllegalArgumentException("التشغيل المحفوظ غير موجود");
        var completion = read(folder.resolve("round-completion.json"));
        var request = read(folder.resolve("request.json"));
        boolean cleanExit =
                completion.optBoolean("cleaned") && completion.optInt("exitCode", 2) < 2;
        if (!issues && (!validCompletion(completion) || !cleanExit))
            throw new IllegalStateException("راجع التنضيف الأول؛ اكتماله غير مؤكد للتشغيل ده");
        if (scopedCostRequest(request))
            throw new IllegalStateException(
                    "إعادة اختيار التكلفة المحدد من السجل لسه غير مؤهلة؛ راجع الحالات والتوليفات في طلب التشغيل المحفوظ قبل الإعادة");
        return new JSONObject()
                .put("mode", "local")
                .put("sendMail", request.optBoolean("sendMail"))
                .put("recordVideo", request.optBoolean("recordVideo"))
                .put("rerunSource", "")
                .put("suite", StudioSelections.savedSuite(request))
                .put(
                        "loginUrl",
                        request.optBoolean("customLoginUrl") ? request.getString("url") : "")
                .put("environment", request.getString("environment"))
                .put("tenant", request.getString("tenant"))
                .put("activity", request.getString("activity"))
                .put("discount", request.getString("discount"))
                .put("tax", request.getString("tax"))
                .put("stocktaking", request.getString("stocktaking"))
                .put("workers", request.getInt("workers"))
                .put("headless", "LocalHeadless".equals(request.getString("execution")))
                .put("additionalTax", request.getBoolean("additionalTax"))
                .put("directSales", request.optBoolean("directSales", true))
                .put("directPurchases", request.optBoolean("directPurchases", true))
                .put("costPolicy", request.optString("costPolicy", "PricesAverage"))
                .put("resourceProtection", request.optBoolean("resourceProtection", true))
                .put("paginationScope", request.optString("paginationScope", "case"))
                .put("masterBrowseScope", request.optString("masterBrowseScope", "class"))
                .put("purchaseFilterScope", request.optString("purchaseFilterScope", "case"))
                .put("parallelActivityMasters", request.optBoolean("parallelActivityMasters"))
                .put("shareSalesBrowseData", request.optBoolean("shareSalesBrowseData"))
                .put("cleanUpTestData", request.optBoolean("cleanUpTestData", true))
                .put("sharingSettingsVersion", request.optInt("sharingSettingsVersion", 1))
                .put("sharingSettings", StudioFailedReplay.sharingSettings(folder))
                .put("originalUrl", request.getString("url"));
    }

    private Path localFolder(String id) throws IOException {
        if (!id.matches(LOCAL_ID)) return null;
        Path folder = runs.resolve(id);
        return Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)
                        && folder.toRealPath().equals(folder.toAbsolutePath().normalize())
                ? folder
                : null;
    }

    private static boolean validCompletion(JSONObject marker) {
        int code = marker.optInt("exitCode", -1);
        return marker.opt("cleaned") instanceof Boolean && code >= 0 && code <= 2;
    }

    private static void planCounts(JSONObject entry, JSONObject source) {
        entry.put("totalCases", source.opt("totalCases"))
                .put("remainingCases", source.opt("remainingCases"));
    }

    private static void counts(JSONObject entry, JSONObject source, String failedKey) {
        if (!source.has("passed") || !source.has(failedKey) || !source.has("skipped")) return;
        entry.put("countsAvailable", true)
                .put("passed", source.optInt("passed"))
                .put("failed", source.optInt(failedKey))
                .put("skipped", source.optInt("skipped"));
    }

    private static JSONObject read(Path file) throws IOException {
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                || Files.size(file) > 8 * 1024 * 1024
                || !file.toRealPath().equals(file.toAbsolutePath().normalize()))
            return new JSONObject();
        return new JSONObject(Files.readString(file));
    }
}
