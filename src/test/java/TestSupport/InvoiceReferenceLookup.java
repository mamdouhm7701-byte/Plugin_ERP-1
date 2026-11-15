/* شرح الملف: يبحث عن فاتورة التجربة بمرجعها الفريد داخل الفرع والمتعامل المحددين، ويثبت الملكية والقيم قبل اعتمادها. */
package TestSupport;

import java.util.*;
import java.util.function.*;

public final class InvoiceReferenceLookup {
    private InvoiceReferenceLookup() {}

    public static List<InvoiceCreationGuard.Candidate> find(
            Map<String, Object> attempt,
            BiFunction<String, Map<String, Object>, Map<String, Object>> get,
            Function<Object, Map<String, Object>> read,
            Predicate<Map<String, Object>> owns,
            Consumer<Map<String, Object>> track) {
        var expected = (Map<String, Object>) attempt.get("values");
        String reference = Objects.toString(expected.get("referenceNumber"), "");
        if (reference.isBlank())
            throw new IllegalStateException("Pending invoice has no reference; keep its journal");
        boolean purchase = "Purchases".equals(attempt.get("endpoint"));
        String endpoint = purchase ? "PurchaseLists" : "SalesTransactions";
        String dealer =
                java.net.URLEncoder.encode(
                        String.valueOf(expected.get("dealerId")),
                        java.nio.charset.StandardCharsets.UTF_8);
        var matches = new ArrayList<InvoiceCreationGuard.Candidate>();
        var seen = new HashSet<Object>();
        var deadline =
                attempt.containsKey("lookupDeadlineAt")
                        ? java.time.Instant.parse(String.valueOf(attempt.get("lookupDeadlineAt")))
                        : java.time.Instant.now().plusSeconds(60);
        for (int page = 1; page <= 10; page++) {
            if (!java.time.Instant.now().isBefore(deadline))
                throw new IllegalStateException("Invoice reference lookup deadline exceeded");
            Object entity =
                    get.apply(
                                    endpoint
                                            + "?pageNumber="
                                            + page
                                            + "&pageSize=500&dealerId="
                                            + dealer
                                            + (purchase ? "&transactionType=Purch" : ""),
                                    Map.of())
                            .get("entity");
            if (!(entity instanceof Map<?, ?> result)
                    || !(result.get("pageData") instanceof List<?> rows)
                    || !(result.get("totalRecords") instanceof Number total))
                throw new IllegalStateException(
                        "Invoice reference lookup returned incomplete data");
            int added = 0;
            for (Object row : rows) {
                if (!(row instanceof Map<?, ?> summary) || summary.get("id") == null)
                    throw new IllegalStateException(
                            "Invoice reference lookup returned a row without ID");
                Object id = summary.get("id");
                if (!seen.add(id)) continue;
                added++;
                if (summary.containsKey("referenceNumber")
                        && !reference.equals(summary.get("referenceNumber"))) continue;
                if (!java.time.Instant.now().isBefore(deadline))
                    throw new IllegalStateException("Invoice reference lookup deadline exceeded");
                boolean matchingSummary = reference.equals(summary.get("referenceNumber"));
                if (matchingSummary) rememberUnverified(attempt, id);
                Map<String, Object> stored;
                try {
                    stored = read.apply(id);
                } catch (RuntimeException | FixtureApiFailure failure) {
                    rememberUnverified(attempt, id);
                    throw failure;
                }
                if (stored == null || !reference.equals(stored.get("referenceNumber"))) continue;
                boolean branchMatches =
                        !stored.containsKey("branchId")
                                || Objects.equals(attempt.get("branchId"), stored.get("branchId"));
                boolean verified =
                        branchMatches
                                && owns.test(stored)
                                && InvoiceCreationGuard.valuesMatch(expected, stored);
                if (verified) {
                    track.accept(stored);
                    var ids = new LinkedHashSet<Object>();
                    if (attempt.get("unverifiedIds") instanceof Collection<?> previous)
                        ids.addAll(previous);
                    ids.remove(id);
                    attempt.put("unverifiedIds", new ArrayList<>(ids));
                } else rememberUnverified(attempt, id);
                matches.add(new InvoiceCreationGuard.Candidate(stored, verified));
            }
            if (seen.size() >= total.longValue()) return matches;
            if (added == 0)
                throw new IllegalStateException("Invoice reference lookup made no progress");
        }
        throw new IllegalStateException("Invoice reference lookup page limit exceeded");
    }

    private static void rememberUnverified(Map<String, Object> attempt, Object id) {
        var ids = new LinkedHashSet<Object>();
        if (attempt.get("unverifiedIds") instanceof Collection<?> previous) ids.addAll(previous);
        ids.add(id);
        attempt.put("unverifiedIds", new ArrayList<>(ids));
    }
}
