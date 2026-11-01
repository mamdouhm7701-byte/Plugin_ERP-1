/* شرح الملف: يسمح بإعادة استخدام فئة الصنف الثابتة داخل مجموعة الحالات نفسها، ويترك الصنف والحساب والمتعامل والحركة مستقلين لكل حالة. يمكن إيقافه للمقارنة بالتشغيل السابق. */
package TestSupport;

public final class FixtureReferenceReuse {
    private FixtureReferenceReuse() {}

    public static boolean sharedCategory(String key) {
        return Boolean.parseBoolean(System.getProperty("fixture.references.reuse", "true"))
                && (key.equals("category") || key.equals("invoice-category"));
    }
}
