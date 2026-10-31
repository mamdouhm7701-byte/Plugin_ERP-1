/* شرح الملف: يعيد تحميل النموذج عند الرجوع لنفس الشاشة حتى لا تبقى بيانات الحركة السابقة. */
package Plugin_ERP.Util;

public final class NavigationRefresh {
    private NavigationRefresh() {}

    public static boolean required(String previous, String destination, String mode) {
        return "always".equalsIgnoreCase(mode)
                || previous.split("\\?", 2)[0].equals(destination.split("\\?", 2)[0]);
    }
}
