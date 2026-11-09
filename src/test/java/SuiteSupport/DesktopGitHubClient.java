/* شرح الملف: يتحقق من اتصال GitHub والفرع، ويرسل تشغيلًا واحدًا ويراقب رقمه الحقيقي، من غير رفع بيانات دخول ERP أو تخمين آخر رن. */
package SuiteSupport;

import org.json.*;

import java.util.*;

class DesktopGitHubClient implements AutoCloseable {
    static final String WORKFLOW = "erp-live.yml";

    record Connection(String user, String defaultBranch, String commit, boolean runOptions) {
        Connection(String user, String defaultBranch, String commit) {
            this(user, defaultBranch, commit, false);
        }
    }

    record Receipt(String repository, long id, String url) {}

    static Receipt reference(String repository, String entered) {
        String value = entered.strip();
        if (value.matches("[0-9]+")) {
            if (!DesktopGitHubRequest.validRepository(repository))
                throw new IllegalArgumentException("اكتب اسم المستودع أو استخدم رابط الرن كاملًا");
        } else {
            var match =
                    java.util.regex.Pattern.compile(
                                    "https://github\\.com/([^/]+/[^/]+)/actions/runs/([0-9]+)(?:\\?[^#]*)?")
                            .matcher(value);
            if (!match.matches())
                throw new IllegalArgumentException("استخدم رابط رن GitHub أو رقمه");
            repository = match.group(1);
            value = match.group(2);
            if (!DesktopGitHubRequest.validRepository(repository))
                throw new IllegalArgumentException("رابط المستودع غير صحيح");
        }
        long id = Long.parseLong(value);
        if (id < 1) throw new IllegalArgumentException("رقم الرن غير صحيح");
        return new Receipt(
                repository, id, "https://github.com/" + repository + "/actions/runs/" + id);
    }

    record Progress(String status, String conclusion, String step, String url) {
        boolean completed() {
            return status.equals("completed");
        }
    }

    private final DesktopCommands.Executor executor;
    private final Map<String, String> authentication = new HashMap<>();
    private boolean authenticated;
    private long previewArtifact;
    private DesktopLiveSnapshot previewSnapshot;

    String reportArtifact(Receipt receipt) throws Exception {
        String runPath = "repos/" + receipt.repository() + "/actions/runs/" + receipt.id();
        var run = new JSONObject(api(runPath, "GET", null));
        if (run.getLong("id") != receipt.id() || !"completed".equals(run.optString("status")))
            throw new IllegalStateException("تقرير Allure هيظهر بعد اكتمال تشغيل GitHub");
        String name = "erp-" + receipt.id() + "-" + run.getInt("run_attempt");
        var artifacts =
                new JSONObject(api(runPath + "/artifacts?name=" + name, "GET", null))
                        .getJSONArray("artifacts");
        for (Object item : artifacts) {
            var artifact = (JSONObject) item;
            long id = artifact.optLong("id");
            if (name.equals(artifact.optString("name"))
                    && !artifact.optBoolean("expired")
                    && id > 0) return receipt.url() + "/artifacts/" + id;
        }
        throw new IllegalStateException("ملف نتائج التشغيل غير متاح أو انتهت مدة الاحتفاظ بيه");
    }

    Optional<DesktopLiveSnapshot> preview(Receipt receipt) throws Exception {
        var run =
                new JSONObject(
                        api(
                                "repos/" + receipt.repository() + "/actions/runs/" + receipt.id(),
                                "GET",
                                null));
        if (run.getLong("id") != receipt.id())
            throw new IllegalStateException("Different preview run");
        String name = "erp-live-preview-" + receipt.id() + "-" + run.getInt("run_attempt");
        var artifacts =
                new JSONObject(
                        api(
                                "repos/"
                                        + receipt.repository()
                                        + "/actions/runs/"
                                        + receipt.id()
                                        + "/artifacts?per_page=100",
                                "GET",
                                null));
        JSONObject selected = null;
        for (Object item : artifacts.getJSONArray("artifacts")) {
            var artifact = (JSONObject) item;
            if (name.equals(artifact.optString("name"))
                    && !artifact.optBoolean("expired")
                    && artifact.optLong("size_in_bytes") <= 8_000_000
                    && (selected == null || artifact.getLong("id") > selected.getLong("id")))
                selected = artifact;
        }
        if (selected == null) return Optional.empty();
        long id = selected.getLong("id");
        if (id == previewArtifact && previewSnapshot != null) return Optional.of(previewSnapshot);
        var folder =
                java.nio.file.Path.of(
                                "target/github-preview-cache",
                                Long.toString(receipt.id()),
                                Long.toString(id))
                        .toAbsolutePath();
        java.nio.file.Files.createDirectories(folder);
        var result =
                executor.run(
                        List.of(
                                DesktopCommands.gh(),
                                "run",
                                "download",
                                Long.toString(receipt.id()),
                                "--repo",
                                receipt.repository(),
                                "--name",
                                name,
                                "--dir",
                                folder.toString()),
                        authentication,
                        "");
        if (result.exit() != 0) return Optional.empty();
        previewSnapshot = DesktopLiveSnapshot.read(folder);
        previewArtifact = id;
        try (var files = java.nio.file.Files.list(folder)) {
            for (var file : files.toList())
                if (java.nio.file.Files.isRegularFile(file)
                        && (file.getFileName().toString().equals("state.json")
                                || file.getFileName()
                                        .toString()
                                        .matches("browser-[0-9]+\\.(jpg|json)")))
                    java.nio.file.Files.deleteIfExists(file);
        }
        return Optional.of(previewSnapshot);
    }

    String downloadReport(Receipt receipt, java.nio.file.Path folder) throws Exception {
        var selected =
                new JSONObject(
                        api(
                                "repos/" + receipt.repository() + "/actions/runs/" + receipt.id(),
                                "GET",
                                null));
        if (selected.optLong("id") != receipt.id()
                || !".github/workflows/erp-live.yml".equals(selected.optString("path")))
            throw new IllegalStateException("اختار تشغيل ERP من ملف erp-live.yml");
        String link = reportArtifact(receipt);
        String artifactId = link.substring(link.lastIndexOf('/') + 1);
        var artifact =
                new JSONObject(
                        api(
                                "repos/"
                                        + receipt.repository()
                                        + "/actions/artifacts/"
                                        + artifactId,
                                "GET",
                                null));
        String name = artifact.getString("name");
        if (!name.matches("erp-" + receipt.id() + "-[1-9][0-9]*") || artifact.optBoolean("expired"))
            throw new IllegalStateException("ملف التقرير مش مطابق للتشغيل المحدد");
        var result =
                executor.run(
                        List.of(
                                DesktopCommands.gh(),
                                "run",
                                "download",
                                Long.toString(receipt.id()),
                                "--repo",
                                receipt.repository(),
                                "--name",
                                name,
                                "--dir",
                                folder.toString()),
                        authentication,
                        "");
        if (result.exit() != 0) throw new IllegalStateException("تعذر تنزيل تقرير GitHub المحدد");
        return name.substring(4);
    }

    DesktopGitHubClient() {
        this(DesktopCommands::run);
    }

    DesktopGitHubClient(DesktopCommands.Executor executor) {
        this.executor = executor;
    }

    private void authenticate() throws Exception {
        if (authenticated) return;
        DesktopCommands.Result probe;
        try {
            probe =
                    executor.run(
                            List.of(
                                    DesktopCommands.gh(),
                                    "api",
                                    "user",
                                    "--hostname",
                                    "github.com"),
                            authentication,
                            "");
        } catch (java.io.IOException unavailable) {
            throw new IllegalStateException(
                    "GitHub CLI مش متاح على الجهاز. ثبّته وسجّل الدخول مرة واحدة، وبعدها اضغط"
                            + " تحقق.");
        }
        if (probe.exit() != 0) {
            var stored =
                    executor.run(
                            List.of("git", "credential", "fill"),
                            Map.of(),
                            "protocol=https\nhost=github.com\n\n");
            String token =
                    stored.output()
                            .lines()
                            .filter(line -> line.startsWith("password="))
                            .map(line -> line.substring(9))
                            .findFirst()
                            .orElse("");
            if (stored.exit() != 0 || token.isBlank())
                throw new IllegalStateException(
                        "GitHub مش متصل. سجّل الدخول مرة واحدة باستخدام gh auth login، أو حساب Git"
                                + " المحفوظ");
            authentication.put("GH_TOKEN", token);
            probe =
                    executor.run(
                            List.of(
                                    DesktopCommands.gh(),
                                    "api",
                                    "user",
                                    "--hostname",
                                    "github.com"),
                            authentication,
                            "");
            if (probe.exit() != 0) {
                authentication.clear();
                throw new IllegalStateException("تعذر تسجيل الدخول إلى GitHub بالحساب المحفوظ");
            }
        }
        authenticated = true;
    }

    private String api(String path, String method, JSONObject input) throws Exception {
        authenticate();
        var command =
                new ArrayList<>(
                        List.of(
                                DesktopCommands.gh(),
                                "api",
                                path,
                                "--hostname",
                                "github.com",
                                "--method",
                                method,
                                "-H",
                                "Accept: application/vnd.github+json",
                                "-H",
                                "X-GitHub-Api-Version: 2026-03-10"));
        if (input != null) command.addAll(List.of("--input", "-"));
        var result = executor.run(command, authentication, input == null ? "" : input.toString());
        if (result.exit() != 0)
            throw new IllegalStateException(
                    method.equals("POST")
                            ? "تعذر تأكيد إرسال التشغيل. راجع GitHub قبل إعادة الإرسال لتجنب تشغيل"
                                    + " مكرر"
                            : "تعذر قراءة GitHub؛ راجع الاتصال وصلاحية الحساب واسم المستودع"
                                    + " والفرع");
        return result.output().strip();
    }

    Connection check(String repository, String branch) throws Exception {
        validate(repository, branch);
        var user = new JSONObject(api("user", "GET", null));
        var repo = new JSONObject(api("repos/" + repository, "GET", null));
        var workflow =
                new JSONObject(
                        api("repos/" + repository + "/actions/workflows/" + WORKFLOW, "GET", null));
        if (!"active".equals(workflow.optString("state")))
            throw new IllegalStateException("ملف تشغيل ERP متوقف على GitHub");
        var content =
                new JSONObject(
                        api(
                                "repos/"
                                        + repository
                                        + "/contents/.github/workflows/"
                                        + WORKFLOW
                                        + "?ref="
                                        + DesktopGitHubRequest.encode(branch),
                                "GET",
                                null));
        String yaml =
                new String(
                        Base64.getMimeDecoder().decode(content.getString("content")),
                        java.nio.charset.StandardCharsets.UTF_8);
        if (!yaml.contains("workflow_dispatch"))
            throw new IllegalStateException("الفرع المختار لا يدعم التشغيل اليدوي لملف ERP");
        return new Connection(
                user.getString("login"),
                repo.getString("default_branch"),
                content.optString("sha"),
                yaml.contains("send_mail:") && yaml.contains("record_video:"));
    }

    Receipt dispatch(DesktopGitHubRequest request) throws Exception {
        String response =
                api(
                        "repos/"
                                + request.repository()
                                + "/actions/workflows/"
                                + WORKFLOW
                                + "/dispatches",
                        "POST",
                        request.payload());
        if (response.isBlank())
            return new Receipt(
                    request.repository(),
                    0,
                    "https://github.com/"
                            + request.repository()
                            + "/actions/workflows/"
                            + WORKFLOW);
        var receipt = new JSONObject(response);
        long id = receipt.getLong("workflow_run_id");
        if (id < 1)
            throw new IllegalStateException(
                    "تم إرسال الطلب لكن رقم التشغيل غير مؤكد؛ راجع GitHub قبل إعادة الإرسال");
        return new Receipt(
                request.repository(),
                id,
                "https://github.com/" + request.repository() + "/actions/runs/" + id);
    }

    Progress progress(Receipt receipt) throws Exception {
        if (receipt.id() < 1) throw new IllegalArgumentException("No exact run identity available");
        var run =
                new JSONObject(
                        api(
                                "repos/" + receipt.repository() + "/actions/runs/" + receipt.id(),
                                "GET",
                                null));
        if (run.getLong("id") != receipt.id())
            throw new IllegalStateException("GitHub returned a different run identity");
        var jobs =
                new JSONObject(
                        api(
                                "repos/"
                                        + receipt.repository()
                                        + "/actions/runs/"
                                        + receipt.id()
                                        + "/jobs?per_page=100",
                                "GET",
                                null));
        String step = "في انتظار جهاز التشغيل";
        for (Object jobValue : jobs.getJSONArray("jobs")) {
            var job = (JSONObject) jobValue;
            if (!job.optString("status").equals("in_progress")) continue;
            step = job.optString("name");
            for (Object value :
                    Optional.ofNullable(job.optJSONArray("steps")).orElseGet(JSONArray::new)) {
                var item = (JSONObject) value;
                if ("in_progress".equals(item.optString("status"))) step = item.optString("name");
            }
        }
        if ("waiting".equals(run.getString("status")))
            step = "افتح الرن في GitHub لو محتاج موافقة على التشغيل";
        return new Progress(
                run.getString("status"), run.optString("conclusion"), step, receipt.url());
    }

    static String resultLabel(String conclusion) {
        return switch (conclusion) {
            case "success" -> "ناجح";
            case "failure" -> "فشل";
            case "cancelled" -> "اتوقف";
            case "timed_out" -> "انتهت المدة المسموحة";
            case "skipped" -> "لم ينفّذ";
            case "action_required" -> "محتاج إجراء على GitHub";
            default -> "النتيجة غير مؤكدة";
        };
    }

    private static void validate(String repository, String branch) {
        if (!DesktopGitHubRequest.validRepository(repository)
                || branch.isBlank()
                || branch.contains("\n"))
            throw new IllegalArgumentException("راجع اسم المستودع والفرع");
    }

    @Override
    public void close() {
        authentication.clear();
        authenticated = false;
    }
}
