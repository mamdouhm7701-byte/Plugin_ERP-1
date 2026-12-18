/* شرح الملف: يراجع ظهور صنف ومندوب التجربة في إحصائيات الفروع بقيم مستقلة، وبقاء الأثر بعد تصفية الفرع الحالي. */
package Invoice;

import Plugin_ERP.System_Modules.Login.Coverage.BranchesDashboardPage;
import TestSupport.DecimalAmountAssertions;
import io.qameta.allure.Story;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public final class BranchesDashboardContentTest extends SalesScenarioTest {
    private String expectedNet;
    private String preparedItemName;
    private String preparedAgentName;

    private BranchesDashboardPage openDashboard() {
        if (preparedItemName == null) {
            var profile =
                    Plugin_ERP.BranchProfiles.BranchProfileScope.currentOrSelected().orElseThrow();
            Assert.assertTrue(
                    profile.name().matches("business-[a-f0-9]{16}"),
                    "Branches dashboard checks require a fresh Business run branch");
            create("picker", "Credit", false);
            expectedNet = salesNet("300");
            // SalesScenarioTest clears method-scoped records before each report check.
            preparedAgentName = agent.name();
            preparedItemName = item.name();
        }
        var dashboard = new BranchesDashboardPage(driver);
        dashboard.open();
        return dashboard;
    }

    @Test
    @Story("إحصائيات الفروع تعرض صنف التجربة بقيمة المبيعات المحسوبة مستقلًا")
    public void ownedItemAppearsWithIndependentSalesValue() {
        var dashboard = openDashboard();
        DecimalAmountAssertions.amount(itemSales(dashboard, preparedItemName), expectedNet);
    }

    @Test
    @Story("إحصائيات الفروع تعرض مندوب التجربة بصافي المبيعات المحسوب مستقلًا")
    public void ownedAgentAppearsWithIndependentSalesNet() {
        var dashboard = openDashboard();
        DecimalAmountAssertions.amount(agentSales(dashboard, preparedAgentName), expectedNet);
    }

    @Test
    @Story("تصفية الفرع الحالي تبقي صنف التجربة وقيمته المستقلة")
    public void currentBranchFilterKeepsOwnedItemSales() {
        var dashboard = openDashboard();
        String branch =
                (String)
                        Plugin_ERP.Util.VueComponentAccess.execute(
                                driver,
                                "return erpVue.root().$store.getters['app/currentBranch'].arabicName");
        dashboard.filterCurrentBranch(branch);
        DecimalAmountAssertions.amount(itemSales(dashboard, preparedItemName), expectedNet);
    }

    @SuppressWarnings("unchecked")
    private static String itemSales(BranchesDashboardPage dashboard, String itemName) {
        for (Map<String, Object> branch : dashboard.itemSales()) {
            Object items = branch.get("items");
            if (!(items instanceof List<?> rows)) continue;
            for (Object row : rows) {
                var item = (Map<String, Object>) row;
                if (itemName.equals(String.valueOf(item.get("arabicName")).trim()))
                    return String.valueOf(item.get("totalSales"));
            }
        }
        throw new AssertionError("Owned item is missing from branches dashboard: " + itemName);
    }

    @SuppressWarnings("unchecked")
    private static String agentSales(BranchesDashboardPage dashboard, String agentName) {
        for (Map<String, Object> row : dashboard.agentSales())
            if (agentName.equals(String.valueOf(row.get("agentArabicName")).trim()))
                return String.valueOf(row.get("salesNet"));
        throw new AssertionError("Owned agent is missing from branches dashboard: " + agentName);
    }
}
