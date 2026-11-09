package SuiteSupport;

import org.json.JSONObject;

import java.nio.file.*;
import java.util.UUID;

final class StudioLocalRunner {
    private final Path project, runs;
    private final StudioMailDelivery mail;
    private final StudioRemoteReports remote;

    StudioLocalRunner(
            Path project, Path runs, StudioRunHistory history, StudioAllureReport reports) {
        this.project = project;
        this.runs = runs;
        mail = new StudioMailDelivery(runs, history, reports);
        remote = new StudioRemoteReports(project, history);
    }

    StudioSmokeRun start(JSONObject input, BusinessRunDialog.Selection choice) {
        var options = StudioRunOptions.from(input);
        if (options.sendMail()) StudioReportMail.requireConfigured();
        var started =
                new StudioSmokeRun(
                        runs.resolve(UUID.randomUUID().toString()),
                        StudioSelections.suite(input),
                        options);
        Thread.ofPlatform()
                .start(
                        () -> {
                            started.execute(choice);
                            if (options.sendMail())
                                try {
                                    mail.send(started.id());
                                } catch (Exception unavailable) {
                                    try {
                                        StudioReportMail.status(
                                                runs.resolve(started.id()), "unconfirmed");
                                    } catch (Exception ignored) {
                                    }
                                }
                        });
        return started;
    }

    JSONObject issues(JSONObject settings, String id) {
        int count = StudioFailedReplay.count(project, runs.resolve(id));
        if (count == 0)
            throw new IllegalStateException("مفيش مشاكل محفوظة قابلة للإعادة للتشغيل ده");
        return settings.put("rerunSource", id).put("issueCount", count);
    }

    void sendMail(JSONObject input) throws Exception {
        if (input.has("localId")) mail.send(input.getString("localId"));
        else remote.mail(input.getLong("runId"));
    }

    String issueSource(JSONObject input) throws Exception {
        return input.has("localId")
                ? input.getString("localId")
                : remote.importIssues(input.getLong("runId"));
    }
}
