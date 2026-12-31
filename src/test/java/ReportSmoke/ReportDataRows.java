/* شرح الملف: يعد صفوف البيانات في التقرير المعروض، حتى لا يعدي تقرير فيه عناوين وإجمالي فقط على أنه رجع داتا. */
package ReportSmoke;

import Plugin_ERP.Util.PrintedInvoiceAssertions.Cell;
import java.util.*;
import java.util.regex.Pattern;

final class ReportDataRows {
    private static final Pattern DIGIT_NOT_ZERO = Pattern.compile("[1-9١-٩]");
    private static final Pattern ANY_DIGIT = Pattern.compile("\\p{Nd}");
    private static final Pattern PRINT_TIME = Pattern.compile("\\d{1,2}:\\d{2}(:\\d{2})? ?[AP]M");
    private static final Pattern NOT_DATA =
            Pattern.compile("[اإ]جمال[يى]|المجموع|رصيد سابق|رصيد [اأ]ول|[اأ]ول المدة");

    private static final Pattern AMOUNT = Pattern.compile("-?[\\p{Nd},]+[.٫]\\p{Nd}{2,}");

    /** Ageing headings such as {@code من1_30} carry digits without being data. */
    private static final Pattern AGE_BAND =
            Pattern.compile("من\\s*\\p{Nd}+(\\s*[_+-]\\s*\\p{Nd}+|\\+)?");

    private ReportDataRows() {}

    /**
     * Data rows are printed rows under the column headings and above the footer that carry a
     * non-zero value and are not totals or opening balances. The column headings are the first
     * printed row with at least three texts and no digits other than age bands.
     */
    static int count(List<Cell> cells) {
        var pages = new LinkedHashMap<String, List<Cell>>();
        for (var cell : cells) pages.computeIfAbsent(cell.page(), p -> new ArrayList<>()).add(cell);
        int count = 0;
        boolean headed = false;
        for (var page : pages.values()) {
            for (var row : rows(page)) {
                if (row.stream().anyMatch(ReportDataRows::footer)) break;
                if (!headed) {
                    headed =
                            row.size() >= 3
                                    && row.stream().noneMatch(ReportDataRows::carriesDigits);
                    continue;
                }
                if (row.size() >= 2
                        && row.stream().noneMatch(c -> NOT_DATA.matcher(plain(c)).find())
                        && hasValue(row)) count++;
            }
        }
        return count;
    }

    /** Where a row prints amounts, one must be non-zero: an account code alone is not data. */
    private static boolean hasValue(List<Cell> row) {
        var amounts = row.stream().filter(c -> AMOUNT.matcher(plain(c)).matches()).toList();
        return (amounts.isEmpty() ? row : amounts)
                .stream().anyMatch(c -> DIGIT_NOT_ZERO.matcher(c.text()).find());
    }

    private static boolean carriesDigits(Cell cell) {
        return ANY_DIGIT.matcher(AGE_BAND.matcher(cell.text()).replaceAll("")).find();
    }

    private static boolean footer(Cell cell) {
        return plain(cell).equals("صفحة") || PRINT_TIME.matcher(cell.text()).find();
    }

    private static String plain(Cell cell) {
        return cell.text().replace("ـ", "").strip();
    }

    /** Groups boxes whose vertical centres share a line, and drops repeated nested boxes. */
    private static List<List<Cell>> rows(List<Cell> page) {
        var rows = new ArrayList<List<Cell>>();
        var sorted = new ArrayList<>(new LinkedHashSet<>(page));
        sorted.sort(Comparator.comparingDouble(c -> c.y() + c.height() / 2));
        double line = Double.NEGATIVE_INFINITY;
        for (var cell : sorted) {
            double centre = cell.y() + cell.height() / 2;
            if (centre - line > 6) {
                rows.add(new ArrayList<>());
                line = centre;
            }
            rows.getLast().add(cell);
        }
        return rows;
    }
}
