package TestSupport;

import java.util.Map;
import java.util.function.Supplier;

/** Only invoked while the creating fixture owner and its cleanup journal are live. */
@FunctionalInterface
public interface PostingDocument {
    void inspect(Source source);

    record Source(
            Object id,
            Supplier<Map<String, Object>> read,
            Object debit,
            Object credit,
            Runnable beforeVoucherRemoval,
            Runnable verifyStock) {
        public Source(
                Object id,
                Supplier<Map<String, Object>> read,
                Object debit,
                Object credit,
                Runnable beforeVoucherRemoval) {
            this(id, read, debit, credit, beforeVoucherRemoval, () -> {});
        }

        public Source(Object id, Supplier<Map<String, Object>> read, Object debit, Object credit) {
            this(id, read, debit, credit, () -> {});
        }

        public Source {
            java.util.Objects.requireNonNull(id);
            java.util.Objects.requireNonNull(read);
            java.util.Objects.requireNonNull(verifyStock);
            if (debit == null && credit == null)
                throw new IllegalArgumentException("Missing owned account");
        }
    }
}
