/* شرح الملف: يجهز بيانات نوع الخصم المطلوبة لحفظه، بما فيها النسبة والحالة وتأثير الفواتير المعلقة. التجهيز العادي يستخدم نسبة صفر حتى لا يضيف خصمًا غير مقصود إلى فواتير الاختبارات. */
package TestSupport;

import java.util.*;

public final class DiscountTypeFixtureValues {
    private DiscountTypeFixtureValues() {}

    public static BasicDataFixtures.Record createForList(
            BasicDataFixtures data, boolean active, boolean pending) {
        try {
            return data.fixture("list-discount", "DiscountTypes", values(10, active, pending));
        } catch (FixtureApiFailure failure) {
            if (!pending
                    || failure.status != 400
                    || !failure.getMessage()
                            .contains("A DiscountType with HangingTimeApplied already exists."))
                throw failure;
            throw new AssertionError(
                    "Discount list setup blocked: server reports an existing pending-invoice discount. List was not checked. Existing discounts were left unchanged.",
                    failure);
        }
    }

    public static Map<String, Object> defaults() {
        return values(0, true, false);
    }

    public static Map<String, Object> values(
            Number percentage, boolean active, boolean hangingTimeApplied) {
        return new LinkedHashMap<>(
                Map.of(
                        "secretCode",
                        UUID.randomUUID().toString().substring(0, 8),
                        "users",
                        List.of(),
                        "percentage",
                        Objects.requireNonNull(percentage),
                        "isActive",
                        active,
                        "hangingTimeApplied",
                        hangingTimeApplied));
    }
}
