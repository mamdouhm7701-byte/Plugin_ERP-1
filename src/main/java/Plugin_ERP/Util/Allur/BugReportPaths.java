/* شرح الملف: يحدد مجلد تقارير الأعطال ويمنع الكتابة أو الحذف خارج المسار المخصص. */
package Plugin_ERP.Util.Allur;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

public final class BugReportPaths {
    private BugReportPaths() {}

    public static Path reportsRoot(Path results) {
        Path parent = results.toAbsolutePath().normalize().getParent();
        if (parent.equals(AllureConstants.PROJECT_DIR)) parent = parent.resolve("target");
        return parent.resolve("qa-reports");
    }

    public static Path centralRoot() {
        return AllureConstants.PROJECT_DIR.resolve("target").resolve("qa-reports");
    }

    public static String safeRunId(String run) {
        String value = run == null ? "" : run.strip();
        if (!value.matches("[A-Za-z0-9._-]{1,80}"))
            throw new IllegalArgumentException("معرف التشغيل غير صالح لتقرير الأعطال");
        return value;
    }

    public static Path runDirectory(Path results, String run) {
        Path root = reportsRoot(results);
        Path directory = root.resolve(safeRunId(run)).normalize();
        if (!directory.startsWith(root))
            throw new IllegalArgumentException("مسار تقرير الأعطال خارج المجلد المخصص");
        return directory;
    }

    public static Path checked(Path root, Path file) {
        Path normalizedRoot = root.toAbsolutePath().normalize();
        Path normalized = file.toAbsolutePath().normalize();
        if (!normalized.startsWith(normalizedRoot))
            throw new IllegalArgumentException("المسار خارج مجلد تقارير الأعطال");
        try {
            if (Files.exists(normalized, LinkOption.NOFOLLOW_LINKS)
                    && !normalized.toRealPath().startsWith(normalizedRoot.toRealPath()))
                throw new IllegalArgumentException("المسار الحقيقي خارج مجلد تقارير الأعطال");
        } catch (java.io.IOException failure) {
            throw new IllegalArgumentException("تعذر التحقق من مسار تقرير الأعطال", failure);
        }
        return normalized;
    }

    public static String redact(String value) {
        if (value == null || value.isBlank()) return "";
        return value.replaceAll(
                        "(?i)(password|passwd|token|secret|authorization|cookie|session)(\\s*[=:]\\s*)\\S+",
                        "$1$2[محذوف]")
                .replaceAll("(?i)bearer\\s+[A-Za-z0-9._\\-]+", "Bearer [محذوف]");
    }

    public static String escape(String value) {
        return (value == null ? "" : value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
