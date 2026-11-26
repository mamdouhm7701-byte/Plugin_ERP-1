/* شرح الملف: يحفظ نية إنشاء الفاتورة قبل إرسالها ويبحث عن نتيجتها بالمرجع عند انتهاء المهلة، دون تكرار الإنشاء المجهول. */
package TestSupport;

import org.json.JSONObject;
import org.openqa.selenium.TimeoutException;

import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.function.*;

public final class InvoiceCreationGuard {
    private static final Set<String> ENDPOINTS =
            Set.of("ItemTransactions-Sales", "ItemTransactions-ConcreteSales", "Purchases");
    private static final long SETTLEMENT_MILLIS = 60_000;
    private final Clock clock;
    private final LongConsumer pause;

    public record Candidate(Map<String, Object> values, boolean verified) {}

    public InvoiceCreationGuard() {
        this(
                Clock.systemUTC(),
                millis -> {
                    try {
                        Thread.sleep(millis);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("Invoice lookup interrupted", interrupted);
                    }
                });
    }

    public InvoiceCreationGuard(Clock clock, LongConsumer pause) {
        this.clock = clock;
        this.pause = pause;
    }

    public static boolean invoice(String endpoint) {
        return ENDPOINTS.contains(endpoint);
    }

    public static boolean manages(Map<String, Object> attempt) {
        return invoice(String.valueOf(attempt.get("endpoint")))
                && Boolean.TRUE.equals(attempt.get("fixture"))
                && attempt.get("id") == null;
    }

    public static void reference(
            String endpoint, String owner, String key, Map<String, Object> values) {
        if (!invoice(endpoint)) return;
        String caseKey = key.replaceAll("[^A-Za-z0-9-]", "");
        if ("Purchases".equals(endpoint)
                && key.matches("class-filter-(payment-status|document-type)-seed-[0-9]+"))
            caseKey = "case-1-" + key.substring(key.lastIndexOf("seed-"));
        if (caseKey.length() > 24) caseKey = caseKey.substring(0, 24);
        values.put(
                "referenceNumber",
                "FI-"
                        + owner
                        + "-"
                        + caseKey
                        + "-"
                        + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
    }

    public Map<String, Object> create(
            Map<String, Object> attempt,
            Supplier<Map<String, Object>> send,
            Supplier<List<Candidate>> lookup,
            Consumer<Map<String, Object>> track,
            Runnable persist) {
        attempt.put("invoiceCreation", true);
        attempt.put("requestStartedAt", clock.instant().toString());
        attempt.put("creationStatus", "PREPARED");
        persist.run();
        long started = clock.millis();
        try {
            var response = send.get();
            if (response == null || response.get("id") == null)
                throw new IllegalStateException("Invoice create response has no identity");
            return response;
        } catch (RuntimeException | FixtureApiFailure failure) {
            if (failure instanceof FixtureApiFailure api
                    && api.status >= 400
                    && api.status < 500
                    && api.status != 408) throw api;
            boolean timedOut =
                    failure instanceof TimeoutException
                            || (failure instanceof FixtureApiFailure api
                                    && (api.status == 408 || api.status == 504));
            attempt.put("creationFailureType", failure.getClass().getSimpleName());
            attempt.put("creationTimedOut", timedOut);
            attempt.put("creationUncertain", true);
            attempt.put("uncertainAt", clock.instant().toString());
            if (timedOut) attempt.put("timeoutAt", clock.instant().toString());
            attempt.put("requestDurationMs", Math.max(0, clock.millis() - started));
            attempt.put("creationStatus", "UNRESOLVED");
            persist.run();
            return resolve(attempt, lookup, track, persist, true);
        }
    }

    public Map<String, Object> resolve(
            Map<String, Object> attempt,
            Supplier<List<Candidate>> lookup,
            Consumer<Map<String, Object>> track,
            Runnable persist,
            boolean afterTimeout) {
        String outcome = "LOOKUP_ERROR";
        attempt.put("lookupStartedAt", clock.instant().toString());
        attempt.put("lookupDeadlineAt", clock.instant().plusSeconds(60).toString());
        try {
            for (int check = 1; check <= 3; check++) {
                if (!clock.instant()
                        .isBefore(Instant.parse(String.valueOf(attempt.get("lookupDeadlineAt")))))
                    throw new IllegalStateException("Invoice resolution deadline exceeded");
                attempt.put("lookupAttempts", check);
                List<Candidate> matches = lookup.get();
                var unverified = new LinkedHashSet<Object>();
                if (attempt.get("unverifiedIds") instanceof Collection<?> ids)
                    unverified.addAll(ids);
                for (var match : matches) {
                    if (match.verified()) track.accept(match.values());
                    else if (match.values().get("id") != null)
                        unverified.add(match.values().get("id"));
                }
                attempt.put("unverifiedIds", new ArrayList<>(unverified));
                if (matches.size() == 1 && matches.getFirst().verified() && unverified.isEmpty()) {
                    var stored = matches.getFirst().values();
                    attempt.put("creationStatus", "ADOPTED");
                    outcome = "ADOPTED";
                    if (Boolean.TRUE.equals(attempt.get("creationTimedOut"))) {
                        attempt.put("reportTag", "create-timeout-adopted");
                        if (io.qameta.allure.Allure.getLifecycle().getCurrentTestCase().isPresent())
                            io.qameta.allure.Allure.label("tag", "create-timeout-adopted");
                        Plugin_ERP.Bots.LogUtils.warn(
                                "create-timeout-adopted: "
                                        + ((Map<?, ?>) attempt.get("values"))
                                                .get("referenceNumber"));
                    }
                    if (!Boolean.TRUE.equals(attempt.get("creationTimedOut"))
                            && Boolean.TRUE.equals(attempt.get("creationUncertain"))) {
                        attempt.put("reportTag", "create-error-adopted");
                        if (io.qameta.allure.Allure.getLifecycle().getCurrentTestCase().isPresent())
                            io.qameta.allure.Allure.label("tag", "create-error-adopted");
                    }
                    return Map.of("id", stored.get("id"));
                }
                if (!matches.isEmpty()) {
                    outcome = matches.size() > 1 ? "AMBIGUOUS" : "OWNERSHIP_OR_VALUES_MISMATCH";
                    throw new AssertionError("Invoice creation unresolved: " + outcome);
                }
                if (check < 3) pause.accept(250L * check);
            }
            boolean unverified =
                    attempt.get("unverifiedIds") instanceof Collection<?> ids && !ids.isEmpty();
            if (!afterTimeout && settled(attempt) && !unverified) {
                outcome = "RESOLVED_ABSENT";
                attempt.put("creationStatus", "RESOLVED_ABSENT");
                attempt.put("absenceConfirmedAt", clock.instant().toString());
                return Map.of("resolvedAbsent", true);
            }
            outcome = settled(attempt) ? "NOT_FOUND_AFTER_SETTLEMENT" : "NOT_FOUND_SETTLING";
            throw new AssertionError(
                    "Invoice creation UNRESOLVED: "
                            + outcome
                            + "; original request will not be sent again");
        } catch (RuntimeException failure) {
            throw new AssertionError(
                    "Invoice creation UNRESOLVED: lookup failed; original request retained",
                    failure);
        } finally {
            if (!outcome.equals("ADOPTED") && !outcome.equals("RESOLVED_ABSENT"))
                attempt.put("creationStatus", "UNRESOLVED");
            attempt.put("lookupOutcome", outcome);
            attempt.put("lookupFinishedAt", clock.instant().toString());
            persist.run();
            evidence(attempt);
        }
    }

    private boolean settled(Map<String, Object> attempt) {
        try {
            Object started = attempt.get("timeoutAt");
            if (!attempt.containsKey("timeoutAt")
                    && Boolean.FALSE.equals(attempt.get("creationTimedOut"))
                    && Boolean.TRUE.equals(attempt.get("creationUncertain")))
                started = attempt.get("uncertainAt");
            return clock.millis() - Instant.parse(String.valueOf(started)).toEpochMilli()
                    >= SETTLEMENT_MILLIS;
        } catch (RuntimeException unknownTime) {
            return false;
        }
    }

    private static void evidence(Map<String, Object> attempt) {
        String output = System.getProperty("erp.run.evidence.output", "");
        if (output.isBlank()) return;
        var row = new JSONObject();
        for (String key :
                List.of(
                        "endpoint",
                        "timeoutType",
                        "creationFailureType",
                        "creationUncertain",
                        "uncertainAt",
                        "absenceConfirmedAt",
                        "unverifiedIds",
                        "requestStartedAt",
                        "requestDurationMs",
                        "timeoutAt",
                        "lookupAttempts",
                        "lookupOutcome",
                        "lookupFinishedAt",
                        "creationStatus",
                        "reportTag",
                        "browserTiming",
                        "lookupStartedAt",
                        "lookupDeadlineAt"))
            if (attempt.containsKey(key)) row.put(key, attempt.get(key));
        if (attempt.get("values") instanceof Map<?, ?> values)
            row.put("reference", values.get("referenceNumber"));
        try {
            Path project = Path.of("").toAbsolutePath().normalize();
            Path folder = Path.of(output).toAbsolutePath().normalize();
            if (!folder.startsWith(project.resolve("target")))
                throw new IllegalArgumentException("Invoice evidence must stay inside target");
            Files.createDirectories(folder);
            synchronized (InvoiceCreationGuard.class) {
                Files.writeString(
                        folder.resolve("invoice-create-timeouts.jsonl"),
                        row + System.lineSeparator(),
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            }
        } catch (Exception failure) {
            throw new IllegalStateException("Could not persist invoice timeout evidence", failure);
        }
    }

    public static void report(Path run) throws Exception {
        Path events = run.resolve("invoice-create-timeouts.jsonl");
        if (!Files.isRegularFile(events)) return;
        var rows = new org.json.JSONArray();
        StringBuilder fragment =
                new StringBuilder(
                        "<section id='invoice-create-timeouts'><h2>مهلات إنشاء الفواتير</h2>");
        for (String line : Files.readAllLines(events)) {
            if (line.isBlank()) continue;
            var row = new JSONObject(line);
            rows.put(row);
            String outcome = row.optString("reportTag", row.optString("lookupOutcome"));
            String reference =
                    row.optString("reference")
                            .replace("&", "&amp;")
                            .replace("<", "&lt;")
                            .replace(">", "&gt;");
            fragment.append("<p><b>")
                    .append(outcome)
                    .append("</b> — ")
                    .append(reference)
                    .append("</p>");
        }
        fragment.append("</section>");
        Path summary = run.resolve("failure-review/summary.json");
        if (Files.isRegularFile(summary)) {
            var content = new JSONObject(Files.readString(summary));
            content.put("invoiceCreateTimeouts", rows);
            Files.writeString(summary, content.toString(2));
        }
        Path html = run.resolve("failure-review/summary.html");
        if (Files.isRegularFile(html)) {
            String content = Files.readString(html);
            if (!content.contains("id='invoice-create-timeouts'"))
                Files.writeString(html, content.replace("</body>", fragment + "</body>"));
        }
    }

    public static boolean valuesMatch(Map<String, Object> expected, Map<String, Object> stored) {
        for (String key :
                List.of(
                        "referenceNumber",
                        "dealerId",
                        "storeId",
                        "transactionType",
                        "transactionDate",
                        "paymentType",
                        "net",
                        "total",
                        "paid",
                        "notes",
                        "netBeforeTaxes",
                        "totalTaxes",
                        "totalAdditionalTaxes",
                        "discountValue",
                        "discountPercentage")) {
            if (expected.containsKey(key) && !same(expected.get(key), stored.get(key)))
                return false;
        }
        if (!Boolean.FALSE.equals(stored.get("isPosted"))) return false;
        if (!(expected.get("lines") instanceof List<?> lines)
                || !(stored.get("lines") instanceof List<?> actual)
                || lines.size() != actual.size()) return false;
        for (int i = 0; i < lines.size(); i++) {
            if (!(lines.get(i) instanceof Map<?, ?> a) || !(actual.get(i) instanceof Map<?, ?> b))
                return false;
            for (String key :
                    List.of(
                            "itemId",
                            "unitId",
                            "storeId",
                            "quantity",
                            "price",
                            "net",
                            "unitConversionRate",
                            "discountValue",
                            "discountPercentage",
                            "unitPrice",
                            "total"))
                if (a.containsKey(key) && !same(a.get(key), b.get(key))) return false;
        }
        return true;
    }

    private static boolean same(Object expected, Object actual) {
        if (expected instanceof Number || actual instanceof Number) {
            try {
                return new BigDecimal(String.valueOf(expected))
                                .compareTo(new BigDecimal(String.valueOf(actual)))
                        == 0;
            } catch (NumberFormatException invalid) {
                return false;
            }
        }
        return Objects.equals(expected, actual);
    }
}
