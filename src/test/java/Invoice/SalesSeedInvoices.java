/* شرح الملف: تجهيز فاتورة مستقلة لسيناريوهات القوائم والمرتجعات، بقيم الكمية والسعر والمدفوع التي يحددها الاختبار.
 * فائدته: يفصل شكل فاتورة التجهيز عن مسؤولية تتبع السجلات واسترجاعها وحذفها.
 */
package Invoice;

import static Invoice.SalesTestData.fields;

import Invoice.SalesTestData.Record;
import java.util.*;

final class SalesSeedInvoices {
    private final SalesTestData data;

    SalesSeedInvoices(SalesTestData data) {
        this.data = data;
    }

    Record create(
            int index, String type, String date, String quantity, String paid, Record salesAgent) {
        return create(index, type, date, quantity, paid, salesAgent, data.item(1));
    }

    Record forList(int index, String type, String date, String quantity, String paid) {
        return forList(index, type, date, quantity, paid, data.agent());
    }

    Record forList(
            int index, String type, String date, String quantity, String paid, Record salesAgent) {
        return create(index, type, date, quantity, paid, salesAgent, data.itemInPrimaryStore());
    }

    Record create(
            int index,
            String type,
            String date,
            String quantity,
            String paid,
            Record salesAgent,
            Record item) {
        return create(index, type, date, quantity, paid, salesAgent, item, Map.of());
    }

    Record filtered(int index, String date, String key, String value) {
        if (!Set.of("dealerPhone", "orderNumber").contains(key))
            throw new IllegalArgumentException(key);
        return create(
                index,
                "Sales",
                date,
                "1",
                "0",
                data.agent(),
                data.itemInPrimaryStore(),
                Map.of(key, value));
    }

    Record reportItem(int index, String date, String quantity) {
        return create(
                index, "Sales", date, quantity, "0", data.agent(), data.itemInPrimaryStore(index));
    }

    /** One credit invoice with a line per item at 100 each, and an optional invoice discount. */
    Record withItems(
            int index,
            String date,
            List<Record> items,
            List<String> quantities,
            String discountPercentage) {
        List<Map<String, Object>> lines = new ArrayList<>();
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            var line = line(i + 1, items.get(i), new java.math.BigDecimal(quantities.get(i)));
            lines.add(line);
            total = total.add((java.math.BigDecimal) line.get("total"));
        }
        var percentage = new java.math.BigDecimal(discountPercentage);
        var discount = total.multiply(percentage).movePointLeft(2);
        var net = total.subtract(discount);
        return create(
                index,
                "Sales",
                date,
                quantities.getFirst(),
                "0",
                data.agent(),
                items.getFirst(),
                fields(
                        "lines",
                        lines,
                        "total",
                        total,
                        "discountPercentage",
                        percentage,
                        "discountValue",
                        discount,
                        "netBeforeTaxes",
                        net,
                        "net",
                        net,
                        "roundedNet",
                        net));
    }

    private Map<String, Object> line(int serial, Record item, java.math.BigDecimal quantity) {
        var total = quantity.multiply(new java.math.BigDecimal("100"));
        return fields(
                "lineSerial",
                serial,
                "storeId",
                data.store(1).id(),
                "itemId",
                item.id(),
                "unitId",
                data.unit(1).id(),
                "unitConversionRate",
                1,
                "quantity",
                quantity,
                "price",
                100,
                "total",
                total,
                "net",
                total,
                "costPrice",
                quantity.multiply(new java.math.BigDecimal("80")),
                "discountPercentage",
                0,
                "discountValue",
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
                total);
    }

    private Record create(
            int index,
            String type,
            String date,
            String quantity,
            String paid,
            Record salesAgent,
            Record item,
            Map<String, Object> filters) {
        Record customer = data.customer();
        java.math.BigDecimal qty = new java.math.BigDecimal(quantity),
                total = qty.multiply(new java.math.BigDecimal("100")),
                amount = new java.math.BigDecimal(paid);
        Map<String, Object> line = line(1, item, qty);
        List<?> payments =
                amount.signum() == 0
                        ? List.of()
                        : List.of(
                                fields(
                                        "paymentMethod",
                                        "Other",
                                        "otherPaymentMethodId",
                                        data.payment().id(),
                                        "bankId",
                                        data.bank().id(),
                                        "value",
                                        amount,
                                        "cashPaid",
                                        0));
        var payload =
                fields(
                        "transactionType",
                        type,
                        "transactionChannel",
                        "Normal",
                        "transactionSource",
                        "Web",
                        "transactionDate",
                        date,
                        "transactionTime",
                        "12:00:00",
                        "dueDate",
                        date,
                        "paymentType",
                        amount.signum() == 0 ? "Credit" : "Cash",
                        "dealerId",
                        customer.id(),
                        "agentId",
                        salesAgent.id(),
                        "storeId",
                        data.store(1).id(),
                        "isOffline",
                        false,
                        "isPosted",
                        false,
                        "isComplete",
                        false,
                        "paid",
                        amount,
                        "total",
                        total,
                        "netBeforeTaxes",
                        total,
                        "net",
                        total,
                        "roundedNet",
                        total,
                        "totalTaxes",
                        0,
                        "roundedTotalTaxes",
                        0,
                        "discountValue",
                        0,
                        "discountPercentage",
                        0,
                        "totalAdditionalTaxes",
                        0,
                        "lines",
                        List.of(line),
                        "taxes",
                        List.of(),
                        "payments",
                        payments,
                        "expenses",
                        List.of(),
                        "costCenters",
                        List.of(),
                        "extraProperties",
                        List.of());
        payload.putAll(filters);
        return data.fixture("seed-" + index, "ItemTransactions-" + type, payload);
    }
}
