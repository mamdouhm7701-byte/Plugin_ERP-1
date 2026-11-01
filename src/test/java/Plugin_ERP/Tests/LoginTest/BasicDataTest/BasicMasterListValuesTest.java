/* شرح الملف: يراجع بيانات الاستعراض الظاهرة لتسع شاشات بالبيانات الأساسية، منها البنك والخزنة والمخزن والمنطقة وطريقة الدفع وجهة الصرف وحالة خط السير وأنواع المصروفات والإيرادات. كل شاشة لها حالة مستقلة تقارن الكود والاسم، ورقم الحساب في الشاشات التي تعرضه، ببيانات التجربة المحفوظة. */
package Plugin_ERP.Tests.LoginTest.BasicDataTest;

import Plugin_ERP.Enums.Pages;
import Plugin_ERP.System_Modules.Login.AbstractForDealer;
import Plugin_ERP.System_Modules.Login.BasicData.*;

import TestSupport.BasicDataFixtures;
import TestSupport.BasicDataScenarioTest;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.util.*;

public final class BasicMasterListValuesTest extends BasicDataScenarioTest {
    enum Master {
        BANK(Pages.BANK, "Banks", "اسم البنك", "البنك"),
        PAYMENT(Pages.PAYMENT, "PaymentMethods", "طريقة الدفع", "طريقة الدفع"),
        EXPENSE(Pages.EXPENSES, "Expenses", "اسم المصروف", "نوع المصروف"),
        INCOME(Pages.REVENUES, "Incomes", "اسم الايراد", "نوع الإيراد"),
        AREA(Pages.AREA, "Areas", "اسم المنطقة", "المنطقة"),
        SAFE(Pages.SAFES, "Safes", "اسم الخزنة", "الخزنة"),
        STORE(Pages.WAREHOUSES, "Stores", "اسم المخزن", "المخزن"),
        DESTINATION(Pages.DISTRIBUTION, "ExchangeDestinations", "اسم جهة الصرف", "جهة الصرف"),
        STATUS(
                Pages.ROUTELINESTATUES,
                "AgentItinerariesStatus",
                "حالة خط السير",
                "حالة خط السير بدون نوع مستند");
        final Pages route;
        final String endpoint, nameColumn, title;

        Master(Pages route, String endpoint, String nameColumn, String title) {
            this.route = route;
            this.endpoint = endpoint;
            this.nameColumn = nameColumn;
            this.title = title;
        }

        public String toString() {
            return title;
        }
    }

    @DataProvider
    public Object[][] masters() {
        return Arrays.stream(Master.values())
                .map(kind -> new Object[] {kind})
                .toArray(Object[][]::new);
    }

    private AbstractForDealer page(Master kind) {
        return switch (kind) {
            case BANK -> new BankPage(driver);
            case PAYMENT -> new PaymentPage(driver);
            case EXPENSE -> new ExpensesPage(driver);
            case INCOME -> new RevenuesPage(driver);
            case AREA -> new AreaPage(driver);
            case SAFE -> new CashPage(driver);
            case STORE -> new StorePage(driver);
            case DESTINATION -> new DistributionEntityPage(driver);
            case STATUS -> new RoutLine(driver);
        };
    }

    private void text(Map<String, String> row, String heading, Object expected) {
        Assert.assertNotNull(expected, "القيمة المتوقعة لعمود " + heading);
        Assert.assertTrue(row.containsKey(heading), "العمود غير ظاهر في الاستعراض: " + heading);
        Assert.assertEquals(
                row.get(heading), expected.toString(), "القيمة الظاهرة تحت عمود " + heading);
    }

    @Test(dataProvider = "masters")
    public void listShowsOwnedMasterCodeNameAndAssignedAccount(Master kind) {
        Allure.parameter("الشاشة", kind.title);
        BasicDataFixtures.Record account = null, bank = null;
        Map<String, Object> values = new LinkedHashMap<>();
        if (kind == Master.PAYMENT) {
            bank = basicData().bank(1);
            values.put("bankId", bank.id());
        } else if (EnumSet.of(Master.BANK, Master.EXPENSE, Master.INCOME, Master.SAFE, Master.STORE)
                .contains(kind)) {
            account = basicData().account("list-" + kind.name().toLowerCase(Locale.ROOT));
            values.put("accountId", account.id());
        }
        var record =
                basicData()
                        .fixture(
                                "list-" + kind.name().toLowerCase(Locale.ROOT),
                                kind.endpoint,
                                values);
        var stored = basicData().read(record);
        Assert.assertEquals(stored.get("arabicName"), record.name(), "اسم سجل التجربة محفوظ");
        if (account != null)
            Assert.assertEquals(stored.get("accountId"), account.id(), "ربط الحساب محفوظ");
        if (bank != null)
            Assert.assertEquals(
                    stored.get("bankId"),
                    bank.id(),
                    "ربط البنك محفوظ؛ شاشة طرق الدفع لا تعرض عمود البنك");
        var page = page(kind);
        page.NavigationHelper(kind.route);
        Allure.step(
                "مطابقة الاسم "
                        + record.name()
                        + " والكود "
                        + stored.get("code")
                        + " تحت أعمدتهما في الاستعراض");
        var row = page.displayedDealerRow(kind.nameColumn, record.name());
        text(row, kind.nameColumn, record.name());
        text(row, "الكود", stored.get("code"));
        if (kind == Master.STATUS) {
            Allure.step("حالة خط السير أُنشئت دون نوع مستند؛ عمود نوع المستند يجب أن يكون خاليًا");
            text(row, "نوع المستند", "");
        }
        if (account != null) {
            Allure.step("مطابقة رقم الحساب " + account.values().get("code") + " المسجل لهذا السجل");
            text(row, "رقم الحساب", account.values().get("code"));
        }
    }
}
