/* شرح الملف: يحفظ أن الفاتورة تحتاج إلغاء ترحيل يدويًا عند فشل إلغاء الترحيل، ويحتفظ بالدليل قبل أي تنظيف. */
package Invoice;

import TestSupport.FixtureJournals;

import org.json.*;

import java.nio.file.*;
import java.util.*;

final class PostingFailureState {
    private PostingFailureState() {}

    static void preserve(Path journal, Object posted, String failureType) throws Exception {
        var source = new JSONArray(Files.readString(journal));
        var records = new ArrayList<Map<String, Object>>();
        for (Object value : source) {
            var record = ((JSONObject) value).toMap();
            record.put("unpostFailureType", failureType);
            record.put("automaticUnpostRetryAllowed", false);
            record.put("cleanupBlocked", true);
            if (Boolean.TRUE.equals(posted)) {
                record.put("invoiceState", "POSTED_MANUAL_UNPOST_REQUIRED");
                record.put("manualAction", "الفاتورة مرحّلة، محتاجة إلغاء ترحيل يدوي");
            } else {
                record.put("invoiceState", "UNPOST_RESULT_UNCERTAIN");
                record.put("manualAction", "راجع حالة ترحيل الفاتورة قبل أي حذف");
            }
            records.add(record);
        }
        FixtureJournals.write(journal, records);
    }
}
