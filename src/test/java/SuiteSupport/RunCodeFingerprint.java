/* شرح الملف: يسجل نسخة Git وبصمة التعديلات المحلية وبصمات الكلاسات المحملة دون حفظ قيم الإعدادات أو الأسرار. */
package SuiteSupport;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.Function;

public final class RunCodeFingerprint {
    static final String REFERENCE_PROPERTY = "erp.run.codeFingerprintReference";
    static final String COST_V2_LEVEL = "XML:suites/features/cost-stock-v2-testng.xml";

    private static final List<String> VERIFIED_CLASSES =
            List.of(
                    "SuiteSupport/BusinessStabilityChild.class",
                    "SuiteSupport/RunCodeFingerprint.class",
                    "TestSupport/InvoiceCreationGuard.class",
                    "TestSupport/InvoiceReferenceLookup.class",
                    "Invoice/SalesFixtureCreation.class",
                    "Purches/PurchaseFixtureCreation.class",
                    "Invoice/OwnedReportPosting.class",
                    "Invoice/PostingFailureState.class");

    private RunCodeFingerprint() {}

    // Run from the project root with the fresh Maven output first on the classpath.
    public static void main(String[] args) throws Exception {
        var reference = capture(Path.of("").toAbsolutePath());
        var differences = differences(reference, reference);
        if (!differences.isEmpty())
            throw new IllegalStateException("Incomplete code fingerprint: " + differences);
        Files.writeString(Path.of(args[0]), reference.toString(2), StandardOpenOption.CREATE_NEW);
    }

    static JSONObject capture(Path project) {
        if (Boolean.getBoolean("costv2.localOnly")) return captureLocalCost(project);
        try {
            return capture(project, args -> git(project, args));
        } catch (Exception failure) {
            return new JSONObject()
                    .put("available", false)
                    .put("reason", failure.getClass().getSimpleName());
        }
    }

    static JSONObject captureLocalCost(Path project) {
        try {
            var sources = new JSONObject();
            var loaded = new JSONObject();
            for (String name : List.of("CostCalculationV2/CostOracle", "CostCalculationV2/CostV2Session",
                    "Purches/CostV2PurchaseSmoke", "Purches/CostV2PurchaseLifecycle",
                    "Purches/CostV2OpeningBalanceLifecycle",
                    "Purches/CostV2SupplyChainTest", "Purches/CostV2PurchaseTransferSale",
                    "StoreTest/CostV2TransferAcceptance", "StoreTest/TransferWorkflow",
                    "StoreTest/CostV2AuditPages", "StoreTest/CostV2MultiComponentManufacturing",
                    "Purches/CostV2OwnedCase", "Purches/CostV2SourceDocument", "Purches/CostV2ConfirmedRulesTest", "Purches/CostV2ConfirmedDeletionTest", "Purches/CostV2PurchaseExpensesTest", "Purches/CostV2StocktakingChainTest", "Purches/CostV2MasterHistoryStudyTest", "Purches/CostV2BranchPolicyStudyTest", "Purches/CostV2ManufacturingIntegrationTest",
                    "Purches/CostV2NegativeCasesTest", "Purches/CostV2NegativeCoverStudyTest", "Purches/CostV2DateBehaviorStudyTest", "Purches/CostV2LinkedSourceGuardTest", "Purches/CostV2PendingTransferTest", "Purches/CostV2BranchIsolationTest", "Purches/CostV2ReceiptTransferChainTest", "Purches/CostV2IndirectSalesTest", "Purches/CostV2TaxPolicyStudyTest", "Purches/CostV2ClosedPeriodTest", "Purches/CostV2ManufacturingViewTest", "Purches/CostV2RemainingCasesTest", "Invoice/CostV2SalesEdits",
                    "Purches/CostV2LatestPurchase", "Purches/CostV2ChainedTransfers",
                    "Purches/CostV2PurchaseBoundaries", "Purches/CostV2PurchaseNumericControl",
                    "Purches/CostV2ExecutionIndex", "Purches/CostV2GapCasesTest",
                    "Purches/CostV2PurchaseDiscountTest", "Purches/CostV2PurchaseUnitsTest", "Purches/CostV2IndirectChainGapsTest", "Purches/CostV2DuplicatePurchaseLinesTest", "Purches/CostV2NativeReopenTest", "Purches/CostV2NativeItemCost", "Purches/CostV2CountReplacementTest", "Purches/CostV2HistoryReportGapsTest", "Purches/CostV2HistoricalCostReadTest", "Purches/CostV2QuantityLimitsTest", "Purches/CostV2ReportGapsTest", "Purches/CostV2ReceivingGapsTest", "Purches/CostV2TaxPurchaseTest", "Purches/CostV2PurchaseReturnGapsTest", "Purches/CostV2PurchaseGaps", "Purches/CostV2ItemMetadata", "Invoice/CostV2ReturnLimits",
                    "Purches/CostV2OutwardCasesTest", "StoreTest/CostV2WarehouseFlow", "Purches/CostV2ManufacturingGapsTest",
                    "SuiteSupport/CostV2Target", "SuiteSupport/CostV2PreparationRuntime",
                    "Purches/PurchaseBranchStores", "StoreTest/CostV2OpeningVoucherWorkflow", "StoreTest/StoreFixtureCreation",
                    "Purches/CostV2OpeningVoucherHistory",
                    "Purches/CostV2OpeningMasterGuard",
                    "Purches/CostV2OpeningCombination",
                    "Purches/CostV2NativeMasterOpening",
                    "Purches/CostV2OpeningCheckpoints",
                    "Purches/CostV2OpeningPaired",
                    "Purches/CostV2OpeningBackdated",
                    "Purches/CostV2OpeningWarehouses", "Purches/CostV2OpeningUnits", "Purches/CostV2OpeningBoundaries",
                    "SuiteSupport/CostV2OpeningSelection",
                    "SuiteSupport/DesktopRunProcess", "SuiteSupport/BusinessStabilityChild",
                    "main:Plugin_ERP/BranchProfiles/BranchSettingsPage", "main:Plugin_ERP/Drivers/Chrome", "main:Plugin_ERP/System_Modules/Login/StoreModel/AdditionOrderPage",
                    "main:Plugin_ERP/System_Modules/Login/StoreModel/StoreRecordList",
                    "StoreTest/CostV2InventoryLifecycle", "StoreTest/CostV2Stocktaking",
                    "main:Plugin_ERP/System_Modules/Login/StoreModel/StocktakingDraftPage",
                    "Purches/PurchaseTestData",
                    "Invoice/SalesWorkflow", "StoreTest/StoreTestData", "StoreTest/CostOwnedReferences",
                    "SuiteSupport/BusinessBranchPreparation", "SuiteSupport/BusinessBranchCleanup")) {
                String resource = name.startsWith("main:") ? name.substring(5) : name;
                Path sourcePath = project.resolve((name.startsWith("main:") ? "src/main/java/" : "src/test/java/") + resource + ".java");
                Path isolated = project.resolve("CostCalculationV2/java/" + resource + ".java");
                if (!name.startsWith("main:") && Files.isRegularFile(isolated)) sourcePath = isolated;
                byte[] source = Files.readAllBytes(sourcePath);
                sources.put(name, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(source)));
                try (var bytes = RunCodeFingerprint.class.getClassLoader().getResourceAsStream(resource + ".class")) {
                    if (bytes == null) throw new IllegalStateException("Missing Cost V2 compiled class");
                    loaded.put(name, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.readAllBytes())));
                }
            }
            return new JSONObject().put("available", true).put("mode", "LOCAL_COST_V2_NO_GIT")
                    .put("targetConfiguration",CostV2Target.configuration())
                    .put("sourceSha256", sources).put("loadedClassSha256", loaded);
        } catch (Exception failure) {
            return new JSONObject().put("available", false).put("mode", "LOCAL_COST_V2_NO_GIT")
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
        for (String resource : VERIFIED_CLASSES) {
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

    static List<String> differences(JSONObject reference, JSONObject actual) {
        if ("LOCAL_COST_V2_NO_GIT".equals(reference.optString("mode"))
                || "LOCAL_COST_V2_NO_GIT".equals(actual.optString("mode"))) {
            return reference.optBoolean("available") && actual.optBoolean("available")
                    && reference.similar(actual) ? List.of() : List.of("Local Cost V2 fingerprint mismatch");
        }
        if (!reference.optBoolean("available") || !actual.optBoolean("available"))
            return List.of("Git fingerprint unavailable");

        var mismatches = new ArrayList<String>();
        for (String field : List.of("gitSha", "dirty", "localPatchSha256")) {
            if (!reference.has(field) || !Objects.equals(reference.opt(field), actual.opt(field)))
                mismatches.add(field);
        }
        var expectedClasses = reference.optJSONObject("loadedClassSha256");
        var actualClasses = actual.optJSONObject("loadedClassSha256");
        for (String name : VERIFIED_CLASSES) {
            String expected = expectedClasses == null ? "" : expectedClasses.optString(name);
            String observed = actualClasses == null ? "" : actualClasses.optString(name);
            if (!expected.matches("[a-f0-9]{64}") || !expected.equals(observed))
                mismatches.add(name);
        }
        return mismatches;
    }

    static void verifyLaunch(Path project, Path output) throws Exception {
        String referencePath = System.getProperty(REFERENCE_PROPERTY, "");
        if (referencePath.isBlank()) {
            write(project, output);
            return;
        }

        var actual = capture(project);
        var reference = new JSONObject(Files.readString(Path.of(referencePath)));
        var mismatches = differences(reference, actual);
        var verification =
                new JSONObject()
                        .put("matched", mismatches.isEmpty())
                        .put("differences", mismatches)
                        .put("reference", reference)
                        .put("execution", actual);
        Files.createDirectories(output);
        Files.writeString(
                output.resolve("code-fingerprint.json"),
                verification.toString(2),
                StandardOpenOption.CREATE_NEW);
        if (!mismatches.isEmpty())
            throw new IllegalStateException(
                    "Run blocked by code fingerprint mismatch: " + mismatches);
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
