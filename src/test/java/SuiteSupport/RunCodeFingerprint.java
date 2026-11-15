/* شرح الملف: يسجل نسخة Git وبصمة التعديلات المحلية وبصمات الكلاسات المحملة دون حفظ قيم الإعدادات أو الأسرار. */
package SuiteSupport;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.Function;

public final class RunCodeFingerprint {
    private RunCodeFingerprint() {}

    static JSONObject capture(Path project) {
        try {
            return capture(project, args -> git(project, args));
        } catch (Exception failure) {
            return new JSONObject()
                    .put("available", false)
                    .put("reason", failure.getClass().getSimpleName());
        }
    }

    static JSONObject capture(Path project, Function<List<String>, byte[]> command)
            throws Exception {
        String sha =
                new String(command.apply(List.of("rev-parse", "HEAD")), StandardCharsets.UTF_8)
                        .trim();
        if (!sha.matches("[a-f0-9]{40,64}")) throw new IllegalStateException("Git SHA unavailable");
        byte[] status = command.apply(List.of("status", "--porcelain=v1", "-z"));
        byte[] patch = command.apply(List.of("diff", "--binary", "--no-ext-diff", "HEAD", "--"));
        var hash = MessageDigest.getInstance("SHA-256");
        hash.update("tracked-patch\0".getBytes(StandardCharsets.UTF_8));
        hash.update(patch);
        String untracked =
                new String(
                        command.apply(List.of("ls-files", "--others", "--exclude-standard", "-z")),
                        StandardCharsets.UTF_8);
        var names =
                Arrays.stream(untracked.split("\0")).filter(s -> !s.isBlank()).sorted().toList();
        Path root = project.toRealPath();
        for (String name : names) {
            Path file = root.resolve(name).normalize();
            if (!file.startsWith(root) || !file.toRealPath().startsWith(root))
                throw new IllegalStateException("Untracked file escapes project");
            hash.update(("untracked\0" + name + "\0").getBytes(StandardCharsets.UTF_8));
            if (Files.isRegularFile(file)) hash.update(Files.readAllBytes(file));
        }
        var loaded = new JSONObject();
        for (String resource :
                List.of(
                        "SuiteSupport/BusinessStabilityChild.class",
                        "TestSupport/InvoiceCreationGuard.class",
                        "TestSupport/InvoiceReferenceLookup.class",
                        "Invoice/SalesFixtureCreation.class",
                        "Purches/PurchaseFixtureCreation.class")) {
            try (var bytes =
                    RunCodeFingerprint.class.getClassLoader().getResourceAsStream(resource)) {
                if (bytes != null)
                    loaded.put(
                            resource,
                            HexFormat.of()
                                    .formatHex(
                                            MessageDigest.getInstance("SHA-256")
                                                    .digest(bytes.readAllBytes())));
            }
        }
        return new JSONObject()
                .put("available", true)
                .put("gitSha", sha)
                .put("dirty", status.length > 0)
                .put("localPatchSha256", HexFormat.of().formatHex(hash.digest()))
                .put(
                        "patchScope",
                        "git diff HEAD including staged changes, plus untracked paths and contents;"
                            + " excludes ignored files")
                .put("loadedClassSha256", loaded)
                .put("capturedAt", java.time.Instant.now().toString());
    }

    public static void write(Path project, Path output) {
        try {
            Files.createDirectories(output);
            Path file = output.resolve("code-fingerprint.json");
            if (Files.exists(file)) return;
            var evidence = new JSONObject().put("execution", capture(project));
            Path request = output.resolve("request.json");
            if (Files.isRegularFile(request)) {
                var saved = new JSONObject(Files.readString(request));
                if (saved.has("codeFingerprint"))
                    evidence.put("requested", saved.getJSONObject("codeFingerprint"));
            }
            Files.writeString(file, evidence.toString(2), StandardOpenOption.CREATE_NEW);
        } catch (Exception failure) {
            throw new IllegalStateException("Could not save code fingerprint", failure);
        }
    }

    private static byte[] git(Path project, List<String> args) {
        var command =
                new ArrayList<>(
                        List.of("git", "-c", "core.quotepath=false", "-C", project.toString()));
        command.addAll(args);
        Process process = null;
        try {
            process =
                    new ProcessBuilder(command)
                            .redirectError(ProcessBuilder.Redirect.DISCARD)
                            .start();
            var stdout = process.getInputStream();
            var read = new java.util.concurrent.FutureTask<>(stdout::readAllBytes);
            Thread.ofVirtual().start(read);
            if (!process.waitFor(20, java.util.concurrent.TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("Git fingerprint timed out");
            }
            if (process.exitValue() != 0) throw new IllegalStateException("Git fingerprint failed");
            return read.get(1, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception failure) {
            if (failure instanceof InterruptedException) Thread.currentThread().interrupt();
            throw new IllegalStateException("Git fingerprint unavailable", failure);
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
        }
    }
}
