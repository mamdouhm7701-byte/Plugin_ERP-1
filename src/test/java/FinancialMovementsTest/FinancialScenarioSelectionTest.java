/* شرح الملف: يحافظ على الحالات المشتركة الثماني في شاشات الحركات المالية السبع، ويتأكد أن تشغيل كلاس التقارير لا يضيف إليه اختبارات الحفظ والحذف والتصدير تلقائيًا. */
package FinancialMovementsTest;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.*;

public final class FinancialScenarioSelectionTest {
    @Test
    public void allExistingMovementScreensKeepTheirEightExplicitCommonCases() throws Exception {
        var methods =
                List.of(
                        "FM_CloseNewWithoutSaving",
                        "FM_CancelEditWithoutSaving",
                        "FM_CancelDelete",
                        "FM_RejectNegativeAmount",
                        "FM_RejectZeroAmount",
                        "FM_ListStructure",
                        "FM_ExportPdf",
                        "FM_ExportExcel");
        for (var type :
                List.of(
                        CustomerReceiptTest.class,
                        SupplierBillOfExchangeTest.class,
                        ExpenseMovementTest.class,
                        OtherRevenueMovementTest.class,
                        CustomerDiscountNoticeTest.class,
                        SupplierDiscountNoticeTest.class,
                        TransfersAndSettlementsTest.class)) {
            for (var name : methods) {
                var method = type.getDeclaredMethod(name);
                Assert.assertNotNull(method.getAnnotation(Test.class), type.getName() + "#" + name);
                Assert.assertTrue(method.getAnnotation(Test.class).enabled());
            }
        }
        Assert.assertTrue(
                Arrays.stream(FinancialScenarioTest.class.getDeclaredMethods())
                        .noneMatch(method -> method.getAnnotation(Test.class) != null));
    }

    @Test
    public void reportClassExposesOnlyItsContentCaseWhenRunDirectly() {
        var tests =
                Arrays.stream(FinancialReportContentTest.class.getMethods())
                        .filter(method -> method.getAnnotation(Test.class) != null)
                        .map(java.lang.reflect.Method::getName)
                        .collect(java.util.stream.Collectors.toSet());
        Assert.assertEquals(
                tests, Set.of("filteredFinancialReportMatchesSavedMovementAndExcludesControl"));
    }
}
