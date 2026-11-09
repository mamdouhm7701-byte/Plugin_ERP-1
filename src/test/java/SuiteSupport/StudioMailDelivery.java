package SuiteSupport;

import Plugin_ERP.Util.Allur.ReportMail;

import java.nio.file.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class StudioMailDelivery {
    private final Path runs;
    private final StudioRunHistory history;
    private final StudioAllureReport reports;
    private final Set<String> pending = ConcurrentHashMap.newKeySet();

    StudioMailDelivery(Path runs, StudioRunHistory history, StudioAllureReport reports) {
        this.runs = runs;
        this.history = history;
        this.reports = reports;
    }

    void send(String id) throws Exception {
        if (!history.completed(id)
                && (!history.recorded(id)
                        || DesktopWorkspaceStatus.active(runs.getParent().getParent())))
            throw new IllegalStateException("اختار تشغيل محفوظ انتهى قبل إرسال تقريره");
        StudioReportMail.requireConfigured();
        if (!reports.available(id))
            throw new IllegalStateException("مفيش نتائج Allure محفوظة للإرسال");
        if (!pending.add(id)) return;
        Path run = runs.resolve(id);
        try {
            StudioReportMail.status(run, "pending");
        } catch (Exception failure) {
            pending.remove(id);
            throw failure;
        }
        Thread.ofVirtual()
                .start(
                        () -> {
                            try {
                                StudioReportMail.send(
                                        run,
                                        id,
                                        reports.prepare(id, !history.completed(id)),
                                        ReportMail::sendPackaged);
                            } catch (Exception failure) {
                                try {
                                    StudioReportMail.status(run, "unconfirmed");
                                } catch (Exception ignored) {
                                }
                            } finally {
                                pending.remove(id);
                            }
                        });
    }
}
