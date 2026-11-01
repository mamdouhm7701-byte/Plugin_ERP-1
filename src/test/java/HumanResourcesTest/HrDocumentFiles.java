/* شرح الملف: يصنع ملفات تجريبية صغيرة للمرفقات والصورة، وملف صيغة غير مدعومة وآخر يتجاوز حد الحجم. لا يقرأ مستندات المستخدم؛ كل حالة تحذف ملفها بعد التجربة. */
package HumanResourcesTest;

import java.nio.file.*;
import java.util.Base64;

final class HrDocumentFiles {
    private HrDocumentFiles() {}

    private static Path file(String label, String extension) throws Exception {
        Path root = Path.of("target", "hr-test-documents");
        Files.createDirectories(root);
        return Files.createTempFile(root, label, extension);
    }

    static Path image() throws Exception {
        Path file = file("owned-", ".png");
        Files.write(
                file,
                Base64.getDecoder()
                        .decode(
                                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII="));
        return file;
    }

    static Path unsupported() throws Exception {
        Path file = file("invalid-", ".txt");
        Files.writeString(file, "owned invalid attachment");
        return file;
    }

    static Path oversized() throws Exception {
        Path file = file("oversized-", ".png");
        try (var contents = new java.io.RandomAccessFile(file.toFile(), "rw")) {
            contents.setLength(5L * 1024 * 1024 + 1);
        }
        return file;
    }
}
