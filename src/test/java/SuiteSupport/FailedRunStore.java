/* شرح الملف: يحفظ إعدادات تجربة البيزنس وأسماء الحالات المتعثرة لإعادتها بنفس الاختيارات، دون حفظ كلمات السر أو بيانات الفرع المؤقت. */
package SuiteSupport;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;
import org.testng.annotations.Test;

final class FailedRunStore {
    private FailedRunStore() {}

    static boolean isCase(String type, String name) {
        try {
            return Arrays.stream(Class.forName(type).getMethods())
                    .anyMatch(
                            method ->
                                    method.getName().equals(name)
                                            && method.isAnnotationPresent(Test.class));
        } catch (ClassNotFoundException failure) {
            throw new IllegalStateException("Recorded test class is unavailable: " + type, failure);
        }
    }

    static String userHash(String user) throws Exception {
        return HexFormat.of()
                .formatHex(
                        MessageDigest.getInstance("SHA-256")
                                .digest(user.getBytes(StandardCharsets.UTF_8)));
    }

    static Path root() {
        return Path.of(System.getProperty("erp.rerun.store", "target/rerun-context"))
                .toAbsolutePath()
                .normalize();
    }

    static void capture(BusinessRunDialog.Selection choice, Path output) throws Exception {
        Path verification = output.resolve("preparation/verified.json");
        if (!Files.isRegularFile(verification)
                || !new JSONObject(Files.readString(verification)).optBoolean("verified")) return;
        save(choice, output.getFileName().toString());
    }

    static void save(BusinessRunDialog.Selection choice, String contextName) throws Exception {
        if (!contextName.matches("[A-Za-z0-9-]+"))
            throw new IllegalArgumentException("Invalid context identity");
        String session = System.getProperty("erp.rerun.session");
        if (session == null) {
            session = "session-" + UUID.randomUUID();
            System.setProperty("erp.rerun.session", session);
        }
        Path folder = root().resolve(session);
        var request = DesktopRunProcess.request(choice);
        var credentials = choice.target().settings();
        String prefix =
                request.getString("environment").equals("Test")
                        ? "Test"
                        : request.getString("tenant");
        request.put("userHash", userHash(credentials.get(prefix + ".Username")));
        credentials.clear();
        Files.createDirectories(folder);
        Path context = folder.resolve(contextName + ".json");
        Files.writeString(
                context,
                new JSONObject()
                        .put("selection", request)
                        .put("failedMethods", new JSONArray())
                        .toString(2));
        System.setProperty("erp.rerun.context", context.toString());
        Files.writeString(
                root().resolve("latest.json"), new JSONObject().put("session", session).toString());
    }

    static synchronized void failed(String type, String method) {
        String active = System.getProperty("erp.rerun.context", "");
        if (active.isBlank() || !isCase(type, method)) return;
        try {
            Path file = checked(Path.of(active));
            var record = new JSONObject(Files.readString(file));
            var methods = new TreeSet<String>();
            for (Object value : record.getJSONArray("failedMethods")) methods.add(value.toString());
            methods.add(type + "#" + method);
            record.put("failedMethods", methods);
            Files.writeString(file, record.toString(2));
        } catch (Exception failure) {
            throw new IllegalStateException("Unable to preserve failed-run context", failure);
        }
    }

    static Path checked(Path path) {
        Path value = path.toAbsolutePath().normalize();
        if (!value.startsWith(root()) || !value.toString().endsWith(".json"))
            throw new IllegalArgumentException(
                    "Rerun context must be inside its dedicated directory");
        return value;
    }

    static List<JSONObject> latest() throws Exception {
        var pointer = new JSONObject(Files.readString(root().resolve("latest.json")));
        String name = pointer.getString("session");
        if (!name.matches("session-[a-f0-9-]{36}"))
            throw new IllegalStateException("Invalid rerun session identity");
        try (var files = Files.list(root().resolve(name))) {
            var contexts = new ArrayList<JSONObject>();
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                var context = new JSONObject(Files.readString(file));
                if (!context.getJSONArray("failedMethods").isEmpty()) contexts.add(context);
            }
            return contexts;
        }
    }
}
