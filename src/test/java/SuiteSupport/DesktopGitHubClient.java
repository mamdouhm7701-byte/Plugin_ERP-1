/* شرح الملف: يتحقق من اتصال GitHub والفرع، ويرسل تشغيلًا واحدًا ويراقب رقمه الحقيقي، من غير رفع بيانات دخول ERP أو تخمين آخر رن. */
package SuiteSupport;

import java.util.*;
import org.json.*;

final class DesktopGitHubClient implements AutoCloseable {
    static final String WORKFLOW = "erp-live.yml";

    record Connection(String user, String defaultBranch, String commit) {}

    record Receipt(String repository, long id, String url) {}

    record Progress(String status, String conclusion, String step, String url) {
        boolean completed() {
            return status.equals("completed");
        }
    }

    private final DesktopCommands.Executor executor;
    private final Map<String, String> authentication = new HashMap<>();
    private boolean authenticated;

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
                    "GitHub CLI مش متاح على الجهاز. ثبّته وسجّل الدخول مرة واحدة، وبعدها اضغط تحقق.");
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
                        "GitHub مش متصل. سجّل الدخول مرة واحدة باستخدام gh auth login، أو حساب Git المحفوظ");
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
                            ? "تعذر تأكيد إرسال التشغيل. راجع GitHub قبل إعادة الإرسال لتجنب تشغيل مكرر"
                            : "تعذر قراءة GitHub؛ راجع الاتصال وصلاحية الحساب واسم المستودع والفرع");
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
                content.optString("sha"));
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
