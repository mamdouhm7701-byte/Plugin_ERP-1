/* شرح الملف: يراجع استرجاع حركة معلومة المعرف دون البحث في سجلات أخرى، مع بقاء تنظيفها عند مالك التجربة. */
package Invoice;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class SalesMovementRecoveryTest {
    @Test
    public void blankOrNullListNotesCannotHideAnOwnedUncertainCreate() {
        for (String note : new String[] {null, ""}) {
            var api = new SalesFixtureApiStub();
            var data = new SalesTestData(api.driver());
            var item = data.item(1);
            String marker = "QA-SL-uncertain-return";
            var values =
                    SalesTestData.fields(
                            "notes",
                            marker,
                            "transactionType",
                            "ReturnSales",
                            "storeId",
                            data.store(1).id(),
                            "lines",
                            List.of(Map.of("itemId", item.id(), "unitId", data.unit(1).id())));
            var stored = new LinkedHashMap<String, Object>(values);
            stored.put("id", "uncertain-return");
            stored.put("notes", note);
            api.records.put("uncertain-return", stored);
            var before = data.documentIdentities();
            data.rememberAttempts(
                    List.of(
                            SalesTestData.fields(
                                    "endpoint", "ItemTransactions-ReturnSales", "values", values)),
                    List.of(),
                    marker);
            Assert.expectThrows(AssertionError.class, () -> data.verifyNoNewDocuments(before));
            Assert.assertTrue(
                    data.documentIdentities()
                            .contains("ItemTransactions-ReturnSales/uncertain-return"));
            Assert.assertFalse(api.deletes.contains("uncertain-return"));
            data.close();
            Assert.assertTrue(api.records.isEmpty());
        }
    }

    @Test
    public void identifiedOwnedUpdateRecoversWithoutListingOtherDocuments() {
        SalesFixtureApiStub api = new SalesFixtureApiStub();
        try (SalesTestData data = new SalesTestData(api.driver())) {
            var record =
                    data.fixture("known-update", "ItemTransactions-Sales", SalesTestData.fields());
            var recovery =
                    new SalesMovementRecovery(
                            data,
                            List.of(record),
                            (url, values) -> {
                                throw new AssertionError(
                                        "Identified updates must not list unrelated documents");
                            });
            recovery.recover(
                    Map.of(
                            "endpoint",
                            record.endpoint(),
                            "id",
                            record.id(),
                            "name",
                            record.name(),
                            "values",
                            record.values()));
            Assert.assertEquals(data.read(record).get("notes"), record.name());
        }
        Assert.assertTrue(api.records.isEmpty());
    }
}
