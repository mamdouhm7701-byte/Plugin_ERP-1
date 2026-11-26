package SuiteSupport;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;

public final class RunCodeFingerprintTest {
    private Function<List<String>, byte[]> git(String patch, boolean dirty, String untracked) {
        return args -> {
            String output =
                    switch (args.getFirst()) {
                        case "rev-parse" -> "a".repeat(40);
                        case "status" -> dirty ? " M source.java" : "";
                        case "diff" -> patch;
                        case "ls-files" -> untracked;
                        default -> throw new AssertionError("Unexpected Git command");
                    };
            return output.getBytes(StandardCharsets.UTF_8);
        };
    }

    @Test
    public void recordsShaDirtyAndDeterministicPatchHashWithoutExposingValues() throws Exception {
        Path project = Files.createTempDirectory("fingerprint-contract-");
        var first = RunCodeFingerprint.capture(project, git("+password=private-value", true, ""));
        var second = RunCodeFingerprint.capture(project, git("+password=private-value", true, ""));
        Assert.assertEquals(first.getString("gitSha"), "a".repeat(40));
        Assert.assertTrue(first.getBoolean("dirty"));
        Assert.assertEquals(
                first.getString("localPatchSha256"), second.getString("localPatchSha256"));
        Assert.assertFalse(first.toString().contains("private-value"));
        Assert.assertNotEquals(
                first.getString("localPatchSha256"),
                RunCodeFingerprint.capture(project, git("+different", true, ""))
                        .getString("localPatchSha256"));
        Assert.assertFalse(
                RunCodeFingerprint.capture(project, git("", false, "")).getBoolean("dirty"));
    }

    @Test
    public void untrackedFileContentsAffectHashAndIgnoredFilesDoNotEnterCommands()
            throws Exception {
        Path project = Files.createTempDirectory("fingerprint-untracked-");
        Files.writeString(project.resolve("new.java"), "one");
        var first = RunCodeFingerprint.capture(project, git("", true, "new.java\0"));
        Files.writeString(project.resolve("new.java"), "two");
        var second = RunCodeFingerprint.capture(project, git("", true, "new.java\0"));
        Assert.assertNotEquals(
                first.getString("localPatchSha256"), second.getString("localPatchSha256"));
        Assert.assertTrue(
                second.getJSONObject("loadedClassSha256")
                        .has("TestSupport/InvoiceCreationGuard.class"));
    }

    @Test
    public void rejectsStaleMissingOrDifferentSourceBeforeRun() throws Exception {
        Path project = Files.createTempDirectory("fingerprint-verification-");
        var reference = RunCodeFingerprint.capture(project, git("+patch", true, ""));
        var actual = RunCodeFingerprint.capture(project, git("+patch", true, ""));
        Assert.assertTrue(RunCodeFingerprint.differences(reference, actual).isEmpty());

        var classes = actual.getJSONObject("loadedClassSha256");
        String stale = "Invoice/OwnedReportPosting.class";
        String missing = "TestSupport/InvoiceCreationGuard.class";
        classes.put(stale, "0".repeat(64));
        classes.remove(missing);
        actual.put("localPatchSha256", "f".repeat(64));
        Assert.assertEquals(
                Set.copyOf(RunCodeFingerprint.differences(reference, actual)),
                Set.of(stale, missing, "localPatchSha256"));
    }
}
