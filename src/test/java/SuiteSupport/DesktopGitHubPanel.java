/* شرح الملف: يعرض مستودع GitHub والفرع والجهاز المطلوب، ويتحقق من الاتصال بدون بدء أي اختبار. */
package SuiteSupport;

import java.awt.*;
import javax.swing.*;
import javax.swing.event.*;

final class DesktopGitHubPanel extends DesktopTheme.Card {
    private final JTextField repository = new JTextField(), branch = new JTextField("main");
    private final JComboBox<String> runner =
            new JComboBox<>(new String[] {"جهاز GitHub العادي", "جهاز خاص متصل بـGitHub"});
    private final JButton check = DesktopTheme.button("تحقق من الاتصال", false);
    final JButton watch = DesktopTheme.button("تابع رن موجود", false);
    private final JLabel state =
            DesktopTheme.label("الاتصال لم يتم التحقق منه", 13, DesktopTheme.MUTED, false);
    private final DesktopGitHubClient client;
    private String checked = "";
    private Runnable changed = () -> {};

    DesktopGitHubPanel(DesktopGitHubClient client) {
        super(new BorderLayout(0, 14), Color.WHITE);
        this.client = client;
        add(DesktopTheme.label("اتصال GitHub", 16, DesktopTheme.INK, true), BorderLayout.NORTH);
        var grid = DesktopTheme.transparent(new GridLayout(1, 3, 14, 0));
        grid.add(DesktopTheme.field("المستودع  owner/repo", repository));
        grid.add(DesktopTheme.field("الفرع المرفوع", branch));
        grid.add(DesktopTheme.field("جهاز التشغيل", runner));
        var body = DesktopTheme.transparent(new BorderLayout(0, 12));
        body.add(grid, BorderLayout.NORTH);
        body.add(
                DesktopTheme.copy(
                        "GitHub بيشغّل النسخة المرفوعة على الفرع المختار. بيانات دخول ERP بتتاخد من أسرار Cloud أو Test على GitHub، مش من جهازك."),
                BorderLayout.CENTER);
        var footer = DesktopTheme.transparent(new BorderLayout(12, 0));
        var buttons = DesktopTheme.transparent(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(check);
        buttons.add(watch);
        footer.add(buttons, BorderLayout.LINE_END);
        footer.add(state, BorderLayout.CENTER);
        body.add(footer, BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);
        var listener =
                new DocumentListener() {
                    public void insertUpdate(DocumentEvent e) {
                        invalidateCheck();
                    }

                    public void removeUpdate(DocumentEvent e) {
                        invalidateCheck();
                    }

                    public void changedUpdate(DocumentEvent e) {
                        invalidateCheck();
                    }
                };
        repository.getDocument().addDocumentListener(listener);
        branch.getDocument().addDocumentListener(listener);
        check.addActionListener(event -> verify());
        runner.addActionListener(event -> changed.run());
    }

    void loadRepository() {
        new SwingWorker<String, Void>() {
            protected String doInBackground() {
                return DesktopCommands.repository();
            }

            protected void done() {
                try {
                    if (repository.getText().isBlank()) repository.setText(get());
                } catch (Exception ignored) {
                    state.setText("اكتب اسم المستودع للاتصال");
                }
            }
        }.execute();
    }

    private String identity() {
        return repository.getText().strip() + "\n" + branch.getText().strip();
    }

    private void invalidateCheck() {
        checked = "";
        state.setText("اضغط تحقق بعد اختيار المستودع والفرع");
        changed.run();
    }

    private void verify() {
        String repo = repository.getText().strip(), ref = branch.getText().strip();
        check.setEnabled(false);
        state.setText("جاري التحقق من الحساب والفرع وملف التشغيل…");
        new SwingWorker<DesktopGitHubClient.Connection, Void>() {
            protected DesktopGitHubClient.Connection doInBackground() throws Exception {
                return client.check(repo, ref);
            }

            protected void done() {
                check.setEnabled(true);
                try {
                    var result = get();
                    if (identity().equals(repo + "\n" + ref)) {
                        checked = identity();
                        state.setText("متصل بالحساب " + result.user() + " · الفرع وملف ERP جاهزين");
                        state.setForeground(DesktopTheme.GREEN);
                    }
                } catch (Exception failure) {
                    state.setText("تعذر الاتصال — راجع البيانات");
                    state.setForeground(new Color(177, 61, 83));
                    JOptionPane.showMessageDialog(
                            DesktopGitHubPanel.this,
                            message(failure),
                            "اتصال GitHub",
                            JOptionPane.WARNING_MESSAGE);
                }
                changed.run();
            }
        }.execute();
    }

    static String message(Throwable failure) {
        return failure.getCause() == null ? failure.getMessage() : failure.getCause().getMessage();
    }

    DesktopGitHubRequest request(String path, DesktopRunDraft draft) {
        if (!checked.equals(identity()))
            throw new IllegalArgumentException("تحقق من اتصال GitHub بالفرع المختار قبل التشغيل");
        return new DesktopGitHubRequest(
                repository.getText(),
                branch.getText(),
                runner.getSelectedIndex() == 0 ? "hosted" : "self-hosted",
                path,
                draft);
    }

    boolean ready() {
        return checked.equals(identity()) && !checked.isBlank();
    }

    String repository() {
        return repository.getText().strip();
    }

    void onChange(Runnable callback) {
        changed = callback;
    }

    void orientValues() {
        repository.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
        branch.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
    }

    void preview() {
        repository.setText("example/erp-tests");
        branch.setText("main");
    }
}
