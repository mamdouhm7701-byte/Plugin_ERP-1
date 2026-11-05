/* شرح الملف: يبدأ التشغيل بعد الضغط فقط، ويحدّث متابعة المحلي أو GitHub، ويحافظ على هوية الرن لو انقطع الاتصال. */
package SuiteSupport;

import java.awt.*;
import java.net.URI;
import java.nio.file.*;
import java.util.List;
import javax.swing.*;

final class DesktopRunController {
    private final DesktopRunForm form;
    private final DesktopSuitePicker suites;
    private final DesktopGitHubPanel github;
    private final DesktopGitHubClient client;
    private final DesktopRunSummary summary;
    private final DesktopRunMonitor monitor;
    private final Runnable showMonitor, changed;
    private final Component parent;
    private boolean busy, remoteActive, polling;
    private Path localFolder;
    private DesktopGitHubClient.Receipt receipt;
    private Timer poll;

    private record RemoteUpdate(
            DesktopGitHubClient.Progress progress, DesktopLiveSnapshot preview) {}

    void watch() {
        if (busy) return;
        String entered =
                JOptionPane.showInputDialog(
                        parent,
                        "حط رابط رن GitHub أو رقمه",
                        "متابعة تشغيل موجود",
                        JOptionPane.PLAIN_MESSAGE);
        if (entered == null || entered.isBlank()) return;
        final DesktopGitHubClient.Receipt selected;
        try {
            selected = DesktopGitHubClient.reference(github.repository(), entered);
        } catch (IllegalArgumentException invalid) {
            JOptionPane.showMessageDialog(parent, invalid.getMessage());
            return;
        }
        busy = true;
        remoteActive = true;
        monitor.start(true, "جاري الاتصال بالتشغيل المختار على GitHub");
        showMonitor.run();
        changed.run();
        new SwingWorker<DesktopGitHubClient.Progress, Void>() {
            protected DesktopGitHubClient.Progress doInBackground() throws Exception {
                return client.progress(selected);
            }

            protected void done() {
                try {
                    var state = get();
                    receipt = selected;
                    monitor.remote(state);
                    summary.status("متابعة الرن المختار. إعدادات الاختيار تخص التشغيل القادم.");
                    openState(true, "افتح الرن على GitHub");
                    poll = new Timer(15000, event -> refreshRemote());
                    poll.start();
                    refreshRemote();
                } catch (Exception failure) {
                    busy = false;
                    monitor.error(DesktopGitHubPanel.message(failure));
                }
                changed.run();
            }
        }.execute();
    }

    DesktopRunController(
            Component parent,
            DesktopRunForm form,
            DesktopSuitePicker suites,
            DesktopGitHubPanel github,
            DesktopGitHubClient client,
            DesktopRunSummary summary,
            DesktopRunMonitor monitor,
            Runnable showMonitor,
            Runnable changed) {
        this.parent = parent;
        this.form = form;
        this.suites = suites;
        this.github = github;
        this.client = client;
        this.summary = summary;
        this.monitor = monitor;
        this.showMonitor = showMonitor;
        this.changed = changed;
        summary.open.addActionListener(event -> open());
        monitor.open.addActionListener(event -> open());
    }

    boolean busy() {
        return busy;
    }

    boolean localRunning() {
        return busy && !remoteActive;
    }

    void launch(boolean remote) {
        if (busy) return;
        try {
            if (!remote && DesktopWorkspaceStatus.active(Path.of("")))
                throw new IllegalArgumentException(
                        "فيه تشغيل محلي جاري على المشروع. تقدر تجهز اختياراتك وتبدأ بعد ما يخلص.");
            var draft = form.draft();
            if (remote) {
                var request = github.request(suites.path(), draft);
                begin(true);
                remote(request);
            } else {
                var choice = form.selection(suites.path());
                begin(false);
                local(choice);
            }
        } catch (IllegalArgumentException invalid) {
            JOptionPane.showMessageDialog(
                    parent, invalid.getMessage(), "راجع الاختيارات", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void begin(boolean remote) {
        busy = true;
        remoteActive = remote;
        receipt = null;
        localFolder = null;
        openState(false, remote ? "افتح تشغيل GitHub  ↗" : "افتح ملفات التشغيل");
        form.clearPassword();
        monitor.start(
                remote,
                suites.label()
                        + " · "
                        + form.businessSummary()
                        + " · "
                        + form.draft().workers()
                        + " متصفحات");
        summary.status(
                remote
                        ? "جاري إرسال طلب GitHub؛ لا تعيد الضغط أثناء الانتظار."
                        : "التجهيز وتجربة الحالات والتنظيف هيظهروا في المتابعة.");
        showMonitor.run();
        changed.run();
    }

    private void local(BusinessRunDialog.Selection choice) {
        localFolder =
                Path.of("target/desktop-runs/" + java.util.UUID.randomUUID()).toAbsolutePath();
        new SwingWorker<Integer, String>() {
            protected Integer doInBackground() throws Exception {
                return DesktopRunProcess.run(choice, localFolder, this::publish);
            }

            protected void process(List<String> lines) {
                lines.forEach(monitor::line);
            }

            protected void done() {
                busy = false;
                openState(Files.isDirectory(localFolder), "افتح ملفات التشغيل");
                try {
                    int code = get();
                    monitor.finish(code);
                    summary.status(
                            code == 0
                                    ? "اكتمل التشغيل والتنظيف. تقدر تراجع الملفات."
                                    : "التشغيل انتهى؛ راجع النتيجة وملفات الاسترجاع.");
                } catch (Exception failure) {
                    monitor.error(DesktopGitHubPanel.message(failure));
                    summary.status("تعذر إكمال التشغيل؛ الملفات المحفوظة متاحة للمراجعة.");
                } finally {
                    choice.target().clearSecrets();
                    changed.run();
                }
            }
        }.execute();
    }

    private void remote(DesktopGitHubRequest request) {
        receipt =
                new DesktopGitHubClient.Receipt(
                        request.repository(),
                        0,
                        "https://github.com/"
                                + request.repository()
                                + "/actions/workflows/"
                                + DesktopGitHubClient.WORKFLOW);
        new SwingWorker<DesktopGitHubClient.Receipt, Void>() {
            protected DesktopGitHubClient.Receipt doInBackground() throws Exception {
                return client.dispatch(request);
            }

            protected void done() {
                try {
                    receipt = get();
                    openState(true, "افتح تشغيل GitHub  ↗");
                    if (receipt.id() == 0) {
                        monitor.acceptedWithoutIdentity();
                        summary.status(
                                "تم إرسال الطلب، لكن رقم الرن لم يتأكد. تابع من GitHub قبل أي إعادة إرسال.");
                        return;
                    }
                    summary.status("التشغيل اتسجل على GitHub. الحالة هتتحدث تلقائيًا.");
                    poll = new Timer(15000, event -> refreshRemote());
                    poll.start();
                    refreshRemote();
                } catch (Exception failure) {
                    openState(true, "افتح صفحة Actions  ↗");
                    monitor.error(DesktopGitHubPanel.message(failure));
                    summary.status(
                            "إرسال GitHub غير مؤكد؛ راجع صفحة Actions قبل إعادة المحاولة. أغلق الشاشة وافتحها لو عايز إعداد طلب جديد.");
                }
                changed.run();
            }
        }.execute();
    }

    private void refreshRemote() {
        if (polling || receipt == null || receipt.id() == 0) return;
        polling = true;
        new SwingWorker<RemoteUpdate, Void>() {
            protected RemoteUpdate doInBackground() throws Exception {
                var progress = client.progress(receipt);
                DesktopLiveSnapshot snapshot = null;
                try {
                    snapshot = client.preview(receipt).orElse(null);
                } catch (Exception unavailable) {
                    Plugin_ERP.Bots.LogUtils.debug(
                            "GitHub visual update unavailable: "
                                    + unavailable.getClass().getSimpleName());
                }
                return new RemoteUpdate(progress, snapshot);
            }

            protected void done() {
                polling = false;
                try {
                    var update = get();
                    var progress = update.progress();
                    monitor.remote(progress);
                    if (update.preview() != null) monitor.preview(update.preview());
                    if (progress.completed()) {
                        poll.stop();
                        busy = false;
                        summary.status(
                                progress.conclusion().equals("success")
                                        ? "GitHub أنهى التشغيل بنجاح. افتح الرن للتقرير والملفات."
                                        : "GitHub أنهى التشغيل بنتيجة "
                                                + DesktopGitHubClient.resultLabel(
                                                        progress.conclusion())
                                                + "؛ افتح الرن لمراجعة السبب.");
                        changed.run();
                    }
                } catch (Exception failure) {
                    monitor.updateError(DesktopGitHubPanel.message(failure));
                }
            }
        }.execute();
    }

    private void open() {
        try {
            if (receipt != null) Desktop.getDesktop().browse(URI.create(receipt.url()));
            else if (localFolder != null) Desktop.getDesktop().open(localFolder.toFile());
        } catch (Exception failure) {
            JOptionPane.showMessageDialog(
                    parent,
                    "تعذر فتح الملفات أو الرابط. راجع السجل.",
                    "فتح النتائج",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void openState(boolean enabled, String title) {
        summary.open.setText(title);
        monitor.open.setText(title);
        summary.open.setEnabled(enabled);
        monitor.open.setEnabled(enabled);
    }

    void close() {
        if (poll != null) poll.stop();
        monitor.stop();
        client.close();
    }
}
