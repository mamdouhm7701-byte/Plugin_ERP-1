package SuiteSupport;

import Plugin_ERP.Util.Allur.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONObject;

final class StudioRemoteReports {
    private final Path project;
    private final StudioRunHistory history;
    private final java.util.function.Supplier<DesktopGitHubClient> clients;
    private final Set<Long> pending = ConcurrentHashMap.newKeySet();

    StudioRemoteReports(Path project, StudioRunHistory history) {
        this(project, history, DesktopGitHubClient::new);
    }

    StudioRemoteReports(
            Path project,
            StudioRunHistory history,
            java.util.function.Supplier<DesktopGitHubClient> clients) {
        this.project = project;
        this.history = history;
        this.clients = clients;
    }

    private Path download(long id) throws Exception {
        var saved = history.remote(id);
        var receipt = DesktopGitHubClient.reference("", saved.getString("url"));
        Path cache =
                Files.createDirectories(
                        project.resolve("target/studio-remote-reports")
                                .resolve(UUID.randomUUID().toString()));
        String key;
        try (var client = clients.get()) {
            key = client.downloadReport(receipt, cache);
        }
        try (var files = Files.walk(cache)) {
            var matches =
                    files.filter(Files::isDirectory)
                            .filter(
                                    p ->
                                            p.getFileName().toString().equals(key)
                                                    && p.getParent()
                                                            .getFileName()
                                                            .toString()
                                                            .equals("github-run")
                                                    && Files.isDirectory(
                                                            p.resolve("allure-results")))
                            .toList();
            if (matches.size() != 1)
                throw new IllegalStateException(
                        "ملفات نتائج GitHub المحددة غير متاحة داخل الأرشيف");
            return checked(cache, matches.getFirst());
        }
    }

    private static Path checked(Path base, Path file) throws Exception {
        if (!file.toRealPath().equals(file.toAbsolutePath().normalize())
                || !file.toRealPath().startsWith(base.toRealPath()))
            throw new IllegalArgumentException("Invalid remote report path");
        return file;
    }

    void mail(long id) throws Exception {
        history.remote(id);
        StudioReportMail.requireConfigured();
        if (!pending.add(id)) return;
        Path status = history.remoteMail(id);
        try {
            StudioReportMail.status(status, "pending");
        } catch (Exception failure) {
            pending.remove(id);
            throw failure;
        }
        Thread.ofVirtual()
                .start(
                        () -> {
                            try {
                                Path run = download(id);
                                StudioReportMail.status(status, "sending");
                                Path report = run.resolve("report-open-directly/index.html");
                                if (!Files.isRegularFile(report)) {
                                    Path generated = Files.createTempDirectory(run, "mail-report-");
                                    AllureBinaryManger.generateSingleFileReport(
                                            run.resolve("allure-results"), generated);
                                    report = generated.resolve("index.html");
                                }
                                checked(run, report);
                                StudioReportMail.send(
                                        run, Long.toString(id), report, ReportMail::sendPackaged);
                                StudioReportMail.status(status, StudioReportMail.status(run));
                            } catch (Exception failure) {
                                try {
                                    StudioReportMail.status(status, "unconfirmed");
                                } catch (Exception ignored) {
                                }
                            } finally {
                                pending.remove(id);
                            }
                        });
    }

    String importIssues(long id) throws Exception {
        Path original = download(id);
        if (!Files.isRegularFile(original.resolve("request.json"))
                || !Files.isRegularFile(original.resolve("completion.json")))
            throw new IllegalStateException(
                    "التشغيل القديم لا يحتوي إعدادات كافية لإعادة المشاكل بأمان");
        var completion = new JSONObject(Files.readString(original.resolve("completion.json")));
        String importedId = UUID.randomUUID().toString();
        Path imported =
                Files.createDirectories(
                        project.resolve("target/react-studio-runs").resolve(importedId));
        // Import evidence only. Review and explicit Start are still required before any ERP
        // execution.
        try (var paths = Files.walk(original)) {
            for (Path file : paths.toList()) {
                checked(original, file);
                Path destination = imported.resolve(original.relativize(file));
                if (Files.isDirectory(file)) Files.createDirectories(destination);
                else if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                    Files.copy(file, destination);
            }
        }
        Files.writeString(
                imported.resolve("round-completion.json"),
                new JSONObject()
                        .put("cleaned", completion.optBoolean("cleaned"))
                        .put("exitCode", completion.optInt("exitCode", 2))
                        .toString());
        if (Files.isDirectory(imported.resolve("allure-results"))
                && BugReportStore.html(imported) == null)
            try {
                BugReportStore.regenerate(imported.resolve("allure-results"), importedId);
            } catch (Exception unavailable) {
                System.err.println(
                        "Imported bug report could not be generated; raw evidence retained.");
            }
        return importedId;
    }
}
