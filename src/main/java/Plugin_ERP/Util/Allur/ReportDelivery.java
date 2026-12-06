/* شرح الملف: متابعة نتيجة تسليم التقرير والملفات المرفقة.
 */
package Plugin_ERP.Util.Allur;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

final class ReportDelivery {
    private static final String TESTNG_EMAIL_REPORT = "emailable-report.html";

    interface Publisher {
        String publish(Path file) throws Exception;
    }

    record Plan(List<Path> attachments, String html, String plain, boolean complete) {}

    static Plan plan(List<Path> files, long budget, Publisher publisher) throws Exception {
        List<Path> attachments = new ArrayList<>();
        StringBuilder html = new StringBuilder(), plain = new StringBuilder();
        long remaining = budget;
        boolean complete = true;
        for (Path file : files) {
            String name = file.getFileName().toString();
            String safe = name.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;");
            String instruction = name.startsWith("allure") ? "index.html" : TESTNG_EMAIL_REPORT;
            long size = Files.size(file);
            if (size <= remaining && !containsBlockedReportScripts(file)) {
                attachments.add(file);
                remaining -= size;
                html.append("<p><b dir=\"ltr\">").append(safe).append("</b> · مرفق بالرسالة</p>");
                plain.append("\nAttached: ").append(name);
            } else {
                try {
                    String link = publisher.publish(file);
                    if (!link.matches("https://drive\\.google\\.com/file/d/[A-Za-z0-9_-]+/view"))
                        throw new IllegalArgumentException("Invalid Drive link");
                    html.append(
                                    "<p><a"
                                            + " style=\"display:inline-block;background:#101e38;color:#ffffff;padding:12px"
                                            + " 20px;border-radius:8px;text-decoration:none\" href=\"")
                            .append(link)
                            .append("\">تحميل ")
                            .append(safe)
                            .append(" من Google Drive</a></p>");
                    plain.append("\nDownload ").append(name).append(": ").append(link);
                } catch (Exception failure) {
                    complete = false;
                    Plugin_ERP.Bots.LogUtils.error(
                            "Drive delivery unavailable for "
                                    + name
                                    + " ("
                                    + failure.getClass().getSimpleName()
                                    + "); packaged report retained locally.");
                    html.append("<p style=\"color:#b42318\">تعذر رفع أو مشاركة ")
                            .append(safe)
                            .append(". النسخة الكاملة محفوظة على جهاز التشغيل لإعادة الإرسال.</p>");
                    plain.append("\nUnavailable: ")
                            .append(name)
                            .append(". Full report retained on runner for retry.");
                    if (name.equals("testng-report.zip")) {
                        Path fallback = testngEmailAttachment(file, remaining);
                        if (fallback != null) {
                            attachments.add(fallback);
                            remaining -= Files.size(fallback);
                            html.append("<p>نسخة TestNG المخصصة للبريد مرفقة. فك ضغط ")
                                    .append("<b dir=\"ltr\">testng-email-report.zip</b> وافتح ")
                                    .append("<span dir=\"ltr\">emailable-report.html</span>.</p>");
                            plain.append("\nAttached: testng-email-report.zip. Extract and open ")
                                    .append(TESTNG_EMAIL_REPORT)
                                    .append('.');
                        }
                    }
                    continue;
                }
            }
            html.append(
                            "<p style=\"color:#64748b;font-size:12px\">فك الضغط وافتح <span"
                                    + " dir=\"ltr\">")
                    .append(instruction)
                    .append("</span> في المتصفح.</p>");
            plain.append(". Extract ZIP and open ").append(instruction).append('.');
        }
        return new Plan(List.copyOf(attachments), html.toString(), plain.toString(), complete);
    }

    private static boolean containsBlockedReportScripts(Path file) throws IOException {
        // Gmail blocks these JavaScript file types inside ZIPs, including TestNG's report assets.
        try (ZipFile archive = new ZipFile(file.toFile())) {
            return archive.stream()
                    .filter(entry -> !entry.isDirectory())
                    .map(ZipEntry::getName)
                    .map(name -> name.toLowerCase(Locale.ROOT))
                    .anyMatch(
                            name ->
                                    name.endsWith(".js")
                                            || name.endsWith(".jse")
                                            || name.endsWith(".mjs"));
        }
    }

    private static Path testngEmailAttachment(Path file, long budget) {
        Path staged = null;
        try (ZipFile archive = new ZipFile(file.toFile())) {
            ZipEntry entry = archive.getEntry(TESTNG_EMAIL_REPORT);
            if (entry == null || entry.getSize() < 0 || entry.getSize() > budget) return null;
            byte[] html;
            try (var input = archive.getInputStream(entry)) {
                html = input.readNBytes(Math.toIntExact(entry.getSize()));
            }
            if (html.length != entry.getSize()) return null;
            staged = Files.createTempFile(file.getParent(), "testng-email-report-", ".tmp");
            try (var output = new ZipOutputStream(Files.newOutputStream(staged))) {
                output.putNextEntry(new ZipEntry(TESTNG_EMAIL_REPORT));
                output.write(html);
                output.closeEntry();
            }
            if (Files.size(staged) > budget) return null;
            return Files.move(
                    staged,
                    file.resolveSibling("testng-email-report.zip"),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException failure) {
            Plugin_ERP.Bots.LogUtils.error("Could not prepare the TestNG email report.");
            return null;
        } finally {
            if (staged != null) {
                try {
                    Files.deleteIfExists(staged);
                } catch (IOException failure) {
                    Plugin_ERP.Bots.LogUtils.error(
                            "Could not remove temporary TestNG email report.");
                }
            }
        }
    }
}
