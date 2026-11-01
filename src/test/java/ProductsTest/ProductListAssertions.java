/* شرح الملف: يطابق بيانات سجل التجربة في الاستعراض: باركود الصنف وسعره وفئته ورصيده، أو كود واسم الفئة والوحدة وقائمة الأسعار، تحت أعمدة الشاشة الفعلية. */
package ProductsTest;

import static TestSupport.DisplayedRowAssertions.*;

final class ProductListAssertions {
    private final ProductScenarioTest owner;

    ProductListAssertions(ProductScenarioTest owner) {
        this.owner = owner;
    }

    void verifySeed(ProductsTestData.Record record) {
        String heading =
                switch (owner.kind()) {
                    case ITEM -> "اسم الصنف";
                    case CATEGORY -> "اسم الفئة";
                    case UNIT -> "اسم الوحدة";
                    case PRICE -> "الاسم";
                };
        var row = owner.page.prDisplayedRow(heading, record.name());
        text(row, record.name(), heading);
        if (owner.kind() == ProductScenarioTest.Kind.ITEM) {
            text(row, record.values().get("mainUnitBarcode").toString(), "الباركود");
            amount(row, "100", "سعر الصنف");
            text(row, owner.data.category().name(), "اسم الفئة");
            amount(row, "0", "رصيد الصنف");
        } else {
            text(row, owner.data.read(record).get("code").toString(), "الكود");
        }
    }
}
