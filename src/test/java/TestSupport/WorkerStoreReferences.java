/* شرح الملف: يثبت أن الحركة التي يستخدم اختبارها مخزنًا مشتركًا تخص بيانات المجموعة نفسها، من سجلات الملكية المحددة.
 * فائدته: يسمح باسترجاع حركات فقدت ملاحظاتها دون اعتبار المخزن المستعار ملكًا للمجموعة أو حذفه معها.
 */
package TestSupport;

import org.json.*;

import java.nio.file.*;
import java.util.*;

final class WorkerStoreReferences {
    private WorkerStoreReferences() {}

    static boolean ownsStore(
            String prefix, Object id, Collection<? extends OwnedFixtureRecord> created) {
        String module =
                switch (prefix) {
                    case "QA-SL-" -> "sales";
                    case "QA-PU-" -> "purchase";
                    case "QA-ST-" -> "store";
                    default -> null;
                };
        var profile = Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected();
        if (module == null || id == null || profile.isEmpty()) return false;
        Path project = Path.of("").toAbsolutePath().normalize();
        try {
            for (String suffix : WorkerStoreJournal.pending(project)) {
                Path file =
                        WorkerStoreJournal.path(
                                project, WorkerStoreJournal.LEASE + "-fixtures", suffix);
                var row = new JSONArray(Files.readString(file)).getJSONObject(0);
                if (!profile.get().expected().origin().equals(row.optString("origin"))
                        || !profile.get().expected().branchId().equals(row.optString("branchId")))
                    continue;
                var journal = WorkerStoreJournal.load(project, suffix, null);
                for (var slot : journal.slots.values()) {
                    if (slot.store == null
                            || !id.equals(slot.store.id())
                            || !ownerContains(project, slot)) continue;
                    for (var borrower : journal.borrowers.values())
                        for (var dependency : borrower.dependencies)
                            if (module.equals(dependency.module())
                                    && matchesOwnedItem(project, dependency, prefix, created))
                                return true;
                }
            }
            return false;
        } catch (java.io.IOException | JSONException failure) {
            throw new IllegalStateException(
                    "Cannot verify borrowed store ownership; preserve recovery journals", failure);
        }
    }

    private static boolean ownerContains(Path project, WorkerStoreJournal.Slot slot)
            throws java.io.IOException {
        Path file =
                WorkerStoreJournal.path(
                        project, WorkerStoreJournal.OWNER + "-fixtures", slot.owner);
        if (!Files.isRegularFile(file)) return false;
        for (Object item : new JSONArray(FixtureJournals.read(file))) {
            var row = (JSONObject) item;
            if ("Stores".equals(row.optString("endpoint"))
                    && slot.store.id().equals(row.opt("id"))
                    && slot.store.name().equals(row.optString("name"))) return true;
        }
        return false;
    }

    private static boolean matchesOwnedItem(
            Path project,
            WorkerStoreJournal.Dependency dependency,
            String prefix,
            Collection<? extends OwnedFixtureRecord> created)
            throws java.io.IOException {
        Path file =
                WorkerStoreJournal.path(
                        project, dependency.module() + "-fixtures", dependency.suffix());
        if (!Files.isRegularFile(file)) return false;
        for (Object value : new JSONArray(FixtureJournals.read(file))) {
            var row = (JSONObject) value;
            if (!"Items".equals(row.optString("endpoint"))
                    || !row.optString("name").startsWith(prefix)
                    || !row.optString("name").endsWith("-" + dependency.suffix())) continue;
            if (created.stream()
                    .anyMatch(
                            record ->
                                    record.endpoint().equals("Items")
                                            && record.id().equals(row.opt("id"))
                                            && record.name().equals(row.optString("name"))))
                return true;
        }
        return false;
    }
}
