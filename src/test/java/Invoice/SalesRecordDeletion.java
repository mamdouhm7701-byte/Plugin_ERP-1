/* شرح الملف: يتحقق من ملكية سجل المبيعات قبل حذفه، ويفك رابط المخزن المملوك فقط عند تنظيف بياناته.
 * فائدته: يبقي قواعد الحذف والاسترجاع في مكان مستقل دون تغيير خطوات حالات البيع.
 */
package Invoice;

import static Invoice.SalesTestData.fields;

import Invoice.SalesTestData.Record;

final class SalesRecordDeletion {
    private final SalesTestData data;
    private final SalesBranchStores stores;

    SalesRecordDeletion(SalesTestData data, SalesBranchStores stores) {
        this.data = data;
        this.stores = stores;
    }

    void remove(Record record) {
        boolean membership = record.endpoint().equals("SalesBranchStoreMembership");
        if (membership
                && data.read(
                                new Record(
                                        "Stores",
                                        record.values().get("storeId"),
                                        record.name(),
                                        fields()))
                        == null) {
            stores.changeBranchStore(record, false);
            return;
        }
        TestSupport.FixtureRecordDeletion.delete(
                record,
                data::read,
                data::owns,
                owned -> {
                    if (membership) stores.changeBranchStore(owned, false);
                    else data.call("delete", owned.endpoint(), fields("id", owned.id()));
                });
    }
}
