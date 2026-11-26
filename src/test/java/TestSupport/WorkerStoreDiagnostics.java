package TestSupport;

import java.time.Instant;
import java.util.*;

/** In-memory observations only; never persisted into recovery journals or used for allocation. */
final class WorkerStoreDiagnostics {
    record Availability(boolean releasedHealthy, Set<Integer> slots) {}

    private final Map<String, Map<String, Object>> borrowers = new LinkedHashMap<>();
    private final Map<String, Set<Integer>> demands = new HashMap<>();
    private final Map<String, Long> starts = new HashMap<>();
    private long repeatRequests, crossBorrowerReuses, creationAttempts, candidateCreates;
    private final Map<String, Integer> refusals = new LinkedHashMap<>();

    void begin(String token, String type) {
        starts.put(token, System.nanoTime());
        demands.put(token, new LinkedHashSet<>());
        borrowers.put(
                token,
                new LinkedHashMap<>(
                        Map.of(
                                "token",
                                token,
                                "class",
                                type,
                                "startedAt",
                                Instant.now().toString(),
                                "released",
                                false)));
    }

    void demand(String token, int slot, boolean existing, int candidates) {
        var requested = demands.get(token);
        if (requested == null) return; // Recovered scopes have no invented historical observations.
        if (!requested.add(slot)) repeatRequests++;
        else if (existing) crossBorrowerReuses++;
        if (!existing) {
            creationAttempts++;
            if (candidates > 0) candidateCreates++;
        }
    }

    void release(String token) {
        var row = borrowers.get(token);
        if (row == null || Boolean.TRUE.equals(row.get("released"))) return;
        row.put("released", true);
        row.put("releasedAt", Instant.now().toString());
        row.put("leaseMilliseconds", (System.nanoTime() - starts.get(token)) / 1_000_000.0);
    }

    void refused(String operation) {
        refusals.merge(operation, 1, Integer::sum);
    }

    Map<String, Object> snapshot() {
        var rows = new ArrayList<Map<String, Object>>();
        borrowers.forEach(
                (token, values) -> {
                    var row = new LinkedHashMap<>(values);
                    row.put("requestedSlots", List.copyOf(demands.get(token)));
                    rows.add(row);
                });
        long released =
                borrowers.values().stream()
                        .filter(row -> Boolean.TRUE.equals(row.get("released")))
                        .count();
        return Map.of(
                "borrowersStarted",
                borrowers.size(),
                "borrowersReleased",
                released,
                "borrowersUnresolved",
                borrowers.size() - released,
                "creationAttempts",
                creationAttempts,
                "crossBorrowerSlotReuses",
                crossBorrowerReuses,
                "repeatRequestsWithinBorrower",
                repeatRequests,
                "createsWithOtherReleasedCandidate",
                candidateCreates,
                "refusalStages",
                new LinkedHashMap<>(refusals),
                "borrowers",
                rows,
                "note",
                "Candidates are metadata observations, not health proofs or measured savings;"
                        + " recovered history is unknown");
    }
}
