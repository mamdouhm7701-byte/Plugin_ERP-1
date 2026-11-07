/* شرح الملف: مساحة تشغيل مستقلة بتصميم عربي منظم، لاختيار المحلي أو GitHub ومراجعة الإعدادات ومتابعة النتائج. */
package SuiteSupport;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;

public final class ErpDesktopLauncher {
    private final JFrame window = new JFrame("ERP Studio — مساحة تشغيل الاختبارات");
    private final DesktopRunForm form = new DesktopRunForm();
    private final DesktopSuitePicker suites = new DesktopSuitePicker();
    private final DesktopGitHubClient client = new DesktopGitHubClient();
    private final DesktopGitHubPanel github = new DesktopGitHubPanel(client);
    private final DesktopRunSummary summary = new DesktopRunSummary();
    private final DesktopRunMonitor monitor = new DesktopRunMonitor();
    private final CardLayout pages = new CardLayout();
    private final JPanel page = new JPanel(pages);
    private final JButton local = DesktopTheme.button("على جهازي", false),
            remoteButton = DesktopTheme.button("GitHub Actions", false);
    private final JLabel workspace =
            DesktopTheme.label("جاهز للإعداد", 12, DesktopTheme.GREEN, true);
    private final JLabel pageTitle =
            DesktopTheme.label("جهّز تجربة الاختبار", 28, DesktopTheme.INK, true);
    private final JPanel setup = DesktopTheme.transparent(new BorderLayout(20, 0));
    private DesktopRunController controller;
    private boolean remote, preview;
    private Timer statusTimer;
    private JButton configureNav, followNav;
    private final Component githubGap = Box.createVerticalStrut(14);

    private ErpDesktopLauncher(boolean preview) {
        this.preview = preview;
        window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        var root = new JPanel(new BorderLayout());
        root.setBackground(DesktopTheme.BACKGROUND);
        root.add(sidebar(), BorderLayout.LINE_START);
        var content = DesktopTheme.transparent(new BorderLayout(0, 22));
        content.setBorder(BorderFactory.createEmptyBorder(28, 30, 26, 30));
        content.add(header(), BorderLayout.NORTH);
        var body = new DesktopColumnPanel();
        body.add(github);
        body.add(githubGap);
        githubGap.setVisible(false);
        body.add(suites);
        body.add(Box.createVerticalStrut(16));
        body.add(form);
        body.add(Box.createVerticalStrut(16));
        github.setVisible(false);
        setup.add(DesktopTheme.scroll(body), BorderLayout.CENTER);
        var rail = DesktopTheme.transparent(new BorderLayout());
        rail.add(summary, BorderLayout.NORTH);
        setup.add(rail, BorderLayout.LINE_END);
        page.setOpaque(false);
        page.add(setup, "setup");
        var tracking = DesktopTheme.transparent(new BorderLayout(20, 0));
        tracking.add(monitor, BorderLayout.CENTER);
        var trackingRail = DesktopTheme.transparent(new BorderLayout());
        trackingRail.add(
                DesktopTheme.copy(
                        "التجهيز وتجربة الحالات والتنظيف جزء من التشغيل المحلي.\n\nفي GitHub هتلاقي حالة الرن وخطوته الحالية، والتقرير والملفات داخل صفحة التشغيل."),
                BorderLayout.NORTH);
        trackingRail.setPreferredSize(new Dimension(250, 100));
        tracking.add(trackingRail, BorderLayout.LINE_END);
        page.add(tracking, "monitor");
        content.add(page, BorderLayout.CENTER);
        root.add(content, BorderLayout.CENTER);
        window.setContentPane(root);
        window.setMinimumSize(new Dimension(1160, 800));
        window.setSize(1460, 940);
        window.setLocationRelativeTo(null);
        controller =
                new DesktopRunController(
                        window,
                        form,
                        suites,
                        github,
                        client,
                        summary,
                        monitor,
                        () -> showPage("monitor"),
                        this::update);
        form.onChange(this::update);
        suites.onChange(this::update);
        github.onChange(this::update);
        summary.start.addActionListener(event -> controller.launch(remote));
        github.watch.addActionListener(event -> controller.watch());
        local.addActionListener(event -> mode(false));
        remoteButton.addActionListener(event -> mode(true));
        window.addWindowListener(
                new WindowAdapter() {
                    @Override
                    public void windowClosing(WindowEvent event) {
                        if (controller.localRunning()) {
                            JOptionPane.showMessageDialog(
                                    window,
                                    "التشغيل المحلي لسه جاري. سيب الشاشة مفتوحة لحد انتهاء التنظيف.",
                                    "تشغيل جاري",
                                    JOptionPane.INFORMATION_MESSAGE);
                            return;
                        }
                        if (statusTimer != null) statusTimer.stop();
                        controller.close();
                        window.dispose();
                    }
                });
        window.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        form.orientValues();
        github.orientValues();
        if (preview) {
            form.preview();
            github.preview();
        } else {
            github.loadRepository();
            statusTimer = new Timer(4000, event -> update());
            statusTimer.start();
        }
        update();
        showPage("setup");
    }

    private JPanel sidebar() {
        var bar = new JPanel(new BorderLayout(0, 35));
        bar.setBackground(DesktopTheme.NAVY);
        bar.setBorder(BorderFactory.createEmptyBorder(35, 22, 26, 22));
        bar.setPreferredSize(new Dimension(210, 300));
        var brand = DesktopTheme.transparent(new BorderLayout(0, 9));
        var mark = DesktopTheme.label("ERP STUDIO", 19, Color.WHITE, true);
        mark.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        brand.add(mark, BorderLayout.NORTH);
        brand.add(
                DesktopTheme.label("مساحة الاختبارات", 13, new Color(161, 172, 202), false),
                BorderLayout.SOUTH);
        bar.add(brand, BorderLayout.NORTH);
        var navigation = DesktopTheme.transparent(new BorderLayout());
        var items = DesktopTheme.transparent(new GridLayout(0, 1, 0, 10));
        var configure = nav("تشغيل جديد  /  01");
        var follow = nav("متابعة التشغيل  /  02");
        configureNav = configure;
        followNav = follow;
        var help = nav("دليل التشغيل");
        configure.addActionListener(
                event -> {
                    if (controller == null || !controller.busy()) showPage("setup");
                });
        follow.addActionListener(event -> showPage("monitor"));
        help.addActionListener(
                event ->
                        JOptionPane.showMessageDialog(
                                window,
                                "اختار الحزمة، وبعدها البيئة والتننت وقواعد البيزنس.\nحدد عدد المتصفحات وراجع الملخص قبل البدء.\n\nللتشغيل على GitHub: اختار المستودع والفرع واضغط تحقق.\nبيانات دخول ERP لازم تكون موجودة في أسرار GitHub.\nالتعديلات المحلية لا تدخل رن GitHub قبل رفعها.\n\nفتح الشاشة وتغيير الاختيارات لا يبدأ أي اختبار.",
                                "دليل التشغيل",
                                JOptionPane.INFORMATION_MESSAGE));
        items.add(configure);
        items.add(follow);
        items.add(help);
        navigation.add(items, BorderLayout.NORTH);
        bar.add(navigation, BorderLayout.CENTER);
        var note =
                DesktopTheme.copy(
                        "محلي أو GitHub\nبنفس اختيارات البيزنس\n\nراجع اختيارك، وبعدين ابدأ.");
        note.setForeground(new Color(158, 171, 204));
        note.setRows(5);
        bar.add(note, BorderLayout.SOUTH);
        return bar;
    }

    private JButton nav(String title) {
        var button = DesktopTheme.button(title, false);
        button.putClientProperty("nav", true);
        button.setForeground(new Color(226, 230, 244));
        button.setHorizontalAlignment(SwingConstants.RIGHT);
        button.setBorder(BorderFactory.createEmptyBorder(13, 10, 13, 10));
        return button;
    }

    private JPanel header() {
        var header = DesktopTheme.transparent(new BorderLayout(15, 16));
        var title = DesktopTheme.transparent(new BorderLayout(0, 7));
        title.add(
                DesktopTheme.label(
                        "مساحة العمل  /  تشغيل الاختبارات", 12, DesktopTheme.MUTED, false),
                BorderLayout.NORTH);
        title.add(pageTitle, BorderLayout.CENTER);
        title.add(
                DesktopTheme.label(
                        "اختيارات واضحة، ملخص قبل البدء، ومتابعة من مكان واحد.",
                        14,
                        DesktopTheme.MUTED,
                        false),
                BorderLayout.SOUTH);
        header.add(title, BorderLayout.CENTER);
        var destination = DesktopTheme.transparent(new BorderLayout(0, 10));
        var modes = DesktopTheme.transparent(new GridLayout(1, 2, 8, 0));
        modes.add(local);
        modes.add(remoteButton);
        destination.add(modes, BorderLayout.CENTER);
        destination.add(workspace, BorderLayout.SOUTH);
        header.add(destination, BorderLayout.LINE_END);
        return header;
    }

    private void mode(boolean value) {
        if (controller.busy()) return;
        remote = value;
        github.setVisible(remote);
        githubGap.setVisible(remote);
        form.remote(remote);
        suites.remote(remote);
        showPage("setup");
        window.revalidate();
        update();
    }

    private void update() {
        if (controller == null) return;
        boolean active = !preview && DesktopWorkspaceStatus.active(Path.of(""));
        boolean busy = controller.busy();
        if (configureNav != null) configureNav.setEnabled(!busy);
        if (!busy) {
            form.invoiceMatrix(
                    !remote && suites.path().equals(XmlSuiteCatalog.SALES_POLICY_REVIEW));
            summary.update(suites, form, remote);
        }
        local.setEnabled(!busy);
        remoteButton.setEnabled(!busy);
        local.setForeground(!remote ? DesktopTheme.PURPLE : DesktopTheme.MUTED);
        remoteButton.setForeground(remote ? DesktopTheme.PURPLE : DesktopTheme.MUTED);
        local.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                !remote ? DesktopTheme.PURPLE : DesktopTheme.LINE, 1, true),
                        BorderFactory.createEmptyBorder(11, 18, 11, 18)));
        remoteButton.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                remote ? DesktopTheme.PURPLE : DesktopTheme.LINE, 1, true),
                        BorderFactory.createEmptyBorder(11, 18, 11, 18)));
        workspace.setText(
                busy
                        ? "●  التشغيل جاري"
                        : active ? "●  فيه تشغيل محلي جاري" : "●  جاهز لإعداد تجربة");
        workspace.setForeground(active ? new Color(169, 117, 32) : DesktopTheme.GREEN);
        boolean valid;
        try {
            form.draft();
            valid = true;
        } catch (IllegalArgumentException invalid) {
            valid = false;
        }
        github.watch.setEnabled(!busy);
        summary.start.setEnabled(
                !busy
                        && valid
                        && (remote
                                ? github.ready() && DesktopGitHubRequest.supported(suites.path())
                                : !active));
        if (!busy && remote && !DesktopGitHubRequest.supported(suites.path()))
            summary.status("الحزمة المختارة محلية فقط. اختار حزمة رئيسية أو شاشة من قائمة GitHub.");
        if (!busy && active && !remote)
            summary.status("فيه رن محلي شغال. تقدر تجهز اختياراتك، وتبدأ لما يخلص.");
    }

    static boolean matches(XmlSuiteCatalog.Entry entry, String query) {
        return DesktopSuitePicker.matches(entry, query);
    }

    private void showPage(String name) {
        pages.show(page, name);
        pageTitle.setText(
                name.equals("monitor") ? "متابعة التشغيل والنتائج" : "جهّز تجربة الاختبار");
        if (configureNav != null) {
            configureNav.putClientProperty("navSelected", name.equals("setup"));
            followNav.putClientProperty("navSelected", name.equals("monitor"));
            configureNav.repaint();
            followNav.repaint();
        }
    }

    public static void main(String[] args) throws Exception {
        DesktopTheme.install();
        boolean preview =
                args.length == 2
                        && (args[0].equals("--preview") || args[0].equals("--preview-github"));
        SwingUtilities.invokeAndWait(
                () -> {
                    var app = new ErpDesktopLauncher(preview);
                    if (preview && args[0].equals("--preview-github")) app.mode(true);
                    app.window.setVisible(true);
                    if (preview) {
                        app.window.validate();
                        var image =
                                new BufferedImage(
                                        app.window.getContentPane().getWidth(),
                                        app.window.getContentPane().getHeight(),
                                        BufferedImage.TYPE_INT_RGB);
                        var graphics = image.createGraphics();
                        app.window.getContentPane().printAll(graphics);
                        graphics.dispose();
                        try {
                            ImageIO.write(image, "png", Path.of(args[1]).toFile());
                        } catch (java.io.IOException failure) {
                            throw new java.io.UncheckedIOException(failure);
                        }
                        app.controller.close();
                        app.window.dispose();
                    }
                });
    }
}
