/* شرح الملف: يجهز بيانات سيارة وسائق تجريبيين بأرقام مختلفة وتواريخ معلومة، لاستخدامهما في مراجعة بيانات الاستعراض دون ربطهما بحركات. */
package TestSupport;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class ConcreteMasterFixtureValues {
    private ConcreteMasterFixtureValues() {}

    public static Map<String, Object> car() {
        String date = LocalDate.now().toString();
        return Map.of(
                "carType",
                "Mixer",
                "plateNumber",
                Integer.toString(ThreadLocalRandom.current().nextInt(1000000, 9999999)),
                "formExpireDate",
                date,
                "insuranceExpireDate",
                date);
    }

    public static Map<String, Object> driver() {
        return Map.of(
                "identityNumber",
                Integer.toString(ThreadLocalRandom.current().nextInt(1000000000, 1999999999)),
                "type",
                "PumpDriver");
    }
}
