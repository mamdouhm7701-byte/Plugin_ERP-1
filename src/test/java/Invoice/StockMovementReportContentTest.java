/* شرح الملف: يطبق مراجعات حركة الأصناف المشتركة على شاشة التقارير الأساسية. */
package Invoice;

public final class StockMovementReportContentTest extends StockMovementReportScenario {
    @Override
    protected String reportRoute() {
        return "items-reports";
    }
}
