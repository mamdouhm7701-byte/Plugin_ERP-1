/* شرح الملف: يطبق العدد التلقائي عند تفعيل حماية الموارد، أو يلتزم بالعدد اليدوي المختار دون تغيير حماية البيانات. */
package SuiteSupport;

final class WorkerResourcePolicy {
    private WorkerResourcePolicy() {}

    static int select(int requested, double freeGb, int cpus, boolean protection) {
        if (requested < 1 || requested > 6)
            throw new IllegalArgumentException("Choose 1–6 browsers");
        return protection
                ? NativeInteractiveSuiteListener.safeWorkers(requested, freeGb, cpus)
                : requested;
    }
}
