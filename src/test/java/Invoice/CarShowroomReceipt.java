/* شرح الملف: تجهيز استلام سيارة برقم شاسيه ولون خاصين بالتجربة.
 */
package Invoice;

import java.util.List;

final class CarShowroomReceipt {
    private CarShowroomReceipt() {}

    static SalesTestData.Record create(
            SalesTestData data,
            SalesTestData.Record car,
            SalesTestData.Record color,
            String serial) {
        return create(data, car, color, serial, "showroom-receipt");
    }

    static SalesTestData.Record create(
            SalesTestData data,
            SalesTestData.Record car,
            SalesTestData.Record color,
            String serial,
            String key) {
        var supplier = data.supplier();
        return data.fixture(
                key,
                "Purchases",
                SalesTestData.fields(
                        "transactionType",
                        "Purch",
                        "transactionChannel",
                        "Normal",
                        "transactionSource",
                        "Web",
                        "transactionDate",
                        java.time.LocalDate.now().toString(),
                        "transactionTime",
                        "12:00:00",
                        "dueDate",
                        java.time.LocalDate.now().toString(),
                        "paymentType",
                        "Credit",
                        "dealerId",
                        supplier.id(),
                        "storeId",
                        data.store(1).id(),
                        "isPosted",
                        false,
                        "isComplete",
                        false,
                        "paid",
                        0,
                        "total",
                        100,
                        "netBeforeTaxes",
                        100,
                        "totalTaxes",
                        0,
                        "net",
                        100,
                        "discountValue",
                        0,
                        "discountPercentage",
                        0,
                        "totalAdditionalTaxes",
                        0,
                        "lines",
                        List.of(
                                SalesTestData.fields(
                                        "lineSerial",
                                        1,
                                        "itemId",
                                        car.id(),
                                        "storeId",
                                        data.store(1).id(),
                                        "unitId",
                                        data.unit(1).id(),
                                        "unitConversionRate",
                                        1,
                                        "quantity",
                                        1,
                                        "price",
                                        100,
                                        "total",
                                        100,
                                        "net",
                                        100,
                                        "costPrice",
                                        100,
                                        "serial",
                                        serial,
                                        "carColorId",
                                        color.id(),
                                        "carColorName",
                                        color.name(),
                                        "carStatus",
                                        "New",
                                        "discountValue",
                                        0,
                                        "discountPercentage",
                                        0,
                                        "additions",
                                        List.of(),
                                        "attributes",
                                        List.of(),
                                        "attachmentDetails",
                                        List.of(),
                                        "roundedAdditions",
                                        0,
                                        "roundedNet",
                                        100)),
                        "payments",
                        List.of(),
                        "taxes",
                        List.of(),
                        "expenses",
                        List.of(),
                        "costCenters",
                        List.of(),
                        "extraProperties",
                        List.of()));
    }
}
