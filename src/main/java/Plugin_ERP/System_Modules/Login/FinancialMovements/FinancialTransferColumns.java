/* شرح الملف: يقرأ أعمدة طرفي التحويل المالي كل طرف على حدة، حتى لو تكرر عنوان الخزينة أو البنك أو العميل أو المورد. يرفض تغير ترتيب المجموعتين أو غياب عمود بدل خلط المصدر بالوجهة. */
package Plugin_ERP.System_Modules.Login.FinancialMovements;

import Plugin_ERP.Util.DisplayedTableRow;

import java.util.*;

final class FinancialTransferColumns {
    private static final List<String> PARTIES = List.of("خزينة", "البنك", "العميل", "المورد");

    private FinancialTransferColumns() {}

    static Map<String, String> values(List<String> headers, List<String> cells) {
        if (headers.size() != cells.size())
            throw new AssertionError("خلايا التحويل لا تطابق أعمدته");
        var titles = headers.stream().map(DisplayedTableRow::title).toList();
        var starts =
                java.util.stream.IntStream.range(0, titles.size())
                        .filter(i -> titles.get(i).equals("خزينة"))
                        .boxed()
                        .toList();
        if (starts.size() != 2)
            throw new AssertionError("يجب ظهور مجموعتي المصدر والوجهة في التحويل");
        for (int start : starts)
            if (start + PARTIES.size() > titles.size()
                    || !titles.subList(start, start + PARTIES.size()).equals(PARTIES))
                throw new AssertionError(
                        "ترتيب أعمدة طرف التحويل تغير؛ لا يمكن مطابقة الطرف بأمان");
        if (starts.get(1) < starts.get(0) + PARTIES.size())
            throw new AssertionError("مجموعتا التحويل متداخلتان");
        var result = new LinkedHashMap<String, String>();
        for (int i = 0; i < titles.size(); i++) {
            String title = titles.get(i);
            if (title.isBlank()) continue;
            for (int side = 0; side < 2; side++)
                if (i >= starts.get(side) && i < starts.get(side) + PARTIES.size())
                    title = (side == 0 ? "من " : "إلى ") + title;
            if (result.put(title, cells.get(i).trim()) != null)
                throw new AssertionError("عمود تحويل مكرر دون سياق: " + title);
        }
        return result;
    }
}
