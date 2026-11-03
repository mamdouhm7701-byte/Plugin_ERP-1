/* شرح الملف: عند اختيار شاشة واحدة، يقصر حالات الاستعراض المشتركة على بيانات هذه الشاشة فقط. */
package SuiteSupport;

import java.util.*;
import org.testng.*;

public final class ScreenDataRows implements IDataProviderInterceptor {
    @Override
    public Iterator<Object[]> intercept(
            Iterator<Object[]> original,
            IDataProviderMethod provider,
            ITestNGMethod method,
            ITestContext context) {
        String selected =
                context.getCurrentXmlTest()
                        .getParameter("screen.rows." + method.getRealClass().getName());
        if (selected == null) return original;
        Set<String> tokens = Set.of(selected.split(","));
        var rows = new ArrayList<Object[]>();
        original.forEachRemaining(
                row -> {
                    if (row.length > 0
                            && tokens.contains(
                                    row[0] instanceof Enum<?> value
                                            ? value.name()
                                            : String.valueOf(row[0]))) rows.add(row);
                });
        if (rows.isEmpty())
            throw new TestNGException("لا توجد بيانات اختبار تطابق الشاشة المختارة: " + selected);
        return rows.iterator();
    }
}
