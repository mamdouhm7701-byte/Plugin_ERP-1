/* شرح الملف: ينفذ أوامر Git وGitHub بمهلة محددة ومن غير أوامر شِل، ويحتفظ بمخرجاتها داخل الذاكرة. */
package SuiteSupport;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

final class DesktopCommands {
    record Result(int exit, String output, String error) {}

    interface Executor {
        Result run(List<String> command, Map<String, String> environment, String input)
                throws Exception;
    }

    private DesktopCommands() {}

    static String gh() {
        Path installed = Path.of("C:/Program Files/GitHub CLI/gh.exe");
        return Files.isRegularFile(installed) ? installed.toString() : "gh";
    }

    static Result run(List<String> command, Map<String, String> environment, String input)
            throws Exception {
        var builder = new ProcessBuilder(command);
        builder.environment().putAll(environment);
        builder.environment().put("GH_HOST", "github.com");
        builder.environment().put("GH_PROMPT_DISABLED", "1");
        builder.environment().put("GIT_TERMINAL_PROMPT", "0");
        builder.environment().put("GCM_INTERACTIVE", "Never");
        var process = builder.start();
        try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
            var output =
                    threads.submit(
                            () ->
                                    new String(
                                            process.getInputStream().readNBytes(4 * 1024 * 1024),
                                            StandardCharsets.UTF_8));
            var error =
                    threads.submit(
                            () ->
                                    new String(
                                            process.getErrorStream().readNBytes(1024 * 1024),
                                            StandardCharsets.UTF_8));
            try (var stdin = process.getOutputStream()) {
                stdin.write(input.getBytes(StandardCharsets.UTF_8));
            }
            if (!process.waitFor(Duration.ofSeconds(35).toMillis(), TimeUnit.MILLISECONDS)) {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
                throw new IllegalStateException(
                        "الاتصال أخد وقت أطول من المتوقع؛ راجع الإنترنت وحاول التحقق مرة تانية");
            }
            return new Result(
                    process.exitValue(),
                    output.get(5, TimeUnit.SECONDS),
                    error.get(5, TimeUnit.SECONDS));
        }
    }

    static String repository() {
        try {
            var result = run(List.of("git", "remote", "get-url", "origin"), Map.of(), "");
            String remote = result.output().strip().replaceFirst("\\.git$", "");
            if (remote.startsWith("https://github.com/"))
                return remote.substring("https://github.com/".length());
            if (remote.startsWith("git@github.com:"))
                return remote.substring("git@github.com:".length());
        } catch (Exception unavailable) {
            return "";
        }
        return "";
    }
}
