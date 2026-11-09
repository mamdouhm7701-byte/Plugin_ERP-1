package SuiteSupport;

import Plugin_ERP.Util.Allur.*;

import org.json.*;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;

final class StudioReportMail {
    @FunctionalInterface
    interface Sender {
        void send(Path bundle) throws Exception;
    }

    private StudioReportMail() {}

    static JSONObject configuration() {
        try {
            ReportMail.validateConfiguration();
            return new JSONObject()
                    .put("ready", true)
                    .put("recipients", ReportMail.configuration().getProperty("to", ""));
        } catch (Exception unavailable) {
            return new JSONObject().put("ready", false).put("recipients", "");
        }
    }

    static void requireConfigured() {
        if (!configuration().optBoolean("ready"))
            throw new IllegalStateException(
                    "إعدادات Gmail ناقصة. جهّز حساب الإرسال والمستلمين من Set-ReportMail.ps1 على"
                            + " الجهاز");
    }

    static String status(Path run) {
        try {
            var saved = new JSONObject(Files.readString(run.resolve("mail-status.json")));
            String state = saved.optString("status");
            if (Set.of("waiting", "pending", "sending").contains(state)) {
                long pid = saved.optLong("ownerPid", -1);
                if (pid < 1) return "unconfirmed";
                var owner = ProcessHandle.of(pid);
                if (owner.isEmpty() || !owner.get().isAlive()) return "unconfirmed";
            }
            return state;
        } catch (Exception unavailable) {
            return "";
        }
    }

    static void status(Path run, String status) throws Exception {
        Files.createDirectories(run);
        if (Files.isSymbolicLink(run.resolve("mail-status.json")))
            throw new IllegalStateException("Invalid mail status file");
        Files.writeString(
                run.resolve("mail-status.json"),
                new JSONObject()
                        .put("status", status)
                        .put("ownerPid", ProcessHandle.current().pid())
                        .put("updatedAt", Instant.now().toString())
                        .toString());
    }

    static Path packageReport(Path run, String id, Path portable) throws Exception {
        var request =
                Files.isRegularFile(run.resolve("request.json"))
                        ? new JSONObject(Files.readString(run.resolve("request.json")))
                        : new JSONObject();
        var failures = new ArrayList<ReportMailTemplate.Failure>();
        int passed = 0, failed = 0, broken = 0, skipped = 0;
        long first = Long.MAX_VALUE, last = 0;
        Path results = run.resolve("allure-results");
        Path captured = portable.getParent().getParent().resolve("results");
        if (Files.isDirectory(captured)
                && captured.getParent().getFileName().toString().startsWith("allure-preview-"))
            results = captured;
        try (var files = Files.newDirectoryStream(results, "*-result.json")) {
            for (Path file : files) {
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) continue;
                var result = new JSONObject(Files.readString(file));
                String status = result.optString("status");
                switch (status) {
                    case "passed" -> passed++;
                    case "failed" -> failed++;
                    case "broken" -> broken++;
                    case "skipped" -> skipped++;
                    default -> {
                        continue;
                    }
                }
                if (result.optLong("start") > 0) first = Math.min(first, result.getLong("start"));
                last = Math.max(last, result.optLong("stop"));
                if (Set.of("failed", "broken").contains(status)) {
                    var detail = result.optJSONObject("statusDetails");
                    failures.add(
                            new ReportMailTemplate.Failure(
                                    result.optString("fullName", result.optString("name")),
                                    detail == null ? "" : detail.optString("message")));
                }
            }
        }
        if (passed + failed + broken + skipped == 0)
            throw new IllegalStateException("مفيش نتائج محفوظة للإرسال");
        if (first == Long.MAX_VALUE) first = 0;
        Path marker = run.resolve("round-completion.json");
        if (!Files.isRegularFile(marker)) marker = run.resolve("completion.json");
        var completion =
                Files.isRegularFile(marker)
                        ? new JSONObject(Files.readString(marker))
                        : new JSONObject();
        boolean cleaned = completion.optBoolean("cleaned");
        var summary =
                new ReportMailTemplate.Run(
                        request.optString("level", "ERP"),
                        request.optString("tenant"),
                        id,
                        passed + failed + broken + skipped,
                        passed,
                        failed,
                        broken,
                        skipped,
                        first,
                        Math.max(0, last - first),
                        failures,
                        cleaned,
                        !completion.optBoolean("stopped") && completion.optInt("exitCode", 2) < 2);
        Path deliveries = run.resolve("mail-deliveries").toAbsolutePath().normalize();
        Files.createDirectories(deliveries);
        if (!deliveries.toRealPath().equals(deliveries))
            throw new IllegalStateException("Invalid mail archive path");
        Path bundle = Files.createDirectory(deliveries.resolve(UUID.randomUUID().toString()));
        if (!portable.toRealPath().equals(portable.toAbsolutePath().normalize())
                || !portable.toRealPath().startsWith(run.toRealPath()))
            throw new IllegalStateException("Invalid saved report path");
        String cleanup = cleaned ? "التنضيف مؤكد" : "اكتمال التنضيف غير مؤكد؛ راجع سجلات الاسترجاع";
        Files.writeString(bundle.resolve("subject.txt"), ReportMailTemplate.subject(summary));
        Files.writeString(
                bundle.resolve("summary.txt"),
                ReportMailTemplate.plain(summary) + "\nحالة التنضيف: " + cleanup);
        Files.writeString(
                bundle.resolve("summary.html"),
                ReportMailTemplate.html(summary)
                        .replace(
                                "</body>",
                                "<p dir=\"rtl\">حالة التنضيف: " + cleanup + "</p></body>"));
        ReportMail.archive(portable.getParent(), bundle.resolve("allure-report.zip"));
        Path testng = run.resolve("testng");
        if (!Files.isDirectory(testng)) {
            testng = Files.createDirectory(bundle.resolve("saved-summary"));
            Files.writeString(
                    testng.resolve("README.txt"),
                    "Original TestNG files are unavailable. This archive contains the saved run"
                            + " summary.");
            Files.copy(bundle.resolve("summary.html"), testng.resolve("summary.html"));
        }
        ReportMail.archive(testng, bundle.resolve("testng-report.zip"));
        return bundle;
    }

    static void send(Path run, String id, Path portable, Sender sender) throws Exception {
        status(run, "sending");
        try {
            Path bundle = packageReport(run, id, portable);
            sender.send(bundle);
            String receipt =
                    Files.isRegularFile(bundle.resolve("delivery-status.txt"))
                            ? Files.readString(bundle.resolve("delivery-status.txt"))
                            : "";
            status(run, receipt.contains("reports=partial") ? "partial" : "sent");
        } catch (Exception failure) {
            status(run, "unconfirmed");
            throw failure;
        }
    }
}
