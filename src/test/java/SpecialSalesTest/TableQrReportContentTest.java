/* شرح الملف: يختار طاولة تجربة ويطابق رقمها في تقرير QR، ويرفض ظهور خطأ بدل عنصر الرمز. قراءة الرابط المشفر بالماسح ليست ضمن هذه الحالة. */
package SpecialSalesTest;

import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.SpecialSales.*;

import TestSupport.ReportTableAssertions;

import org.testng.Assert;
import org.testng.annotations.Test;

public final class TableQrReportContentTest extends SpecialSalesScenario {
    protected SpecialSalesPage createPage() {
        return new RestaurantInvoicePage(driver);
    }

    protected boolean useDefaultDraft() {
        return false;
    }

    @Test
    public void selectedTableNumberMatchesAndQrElementHasNoRenderingError() {
        var table = data.table();
        var saved = data.read(table);
        String code = saved.get("code").toString();
        Assert.assertEquals(saved.get("notes"), table.name(), "ملاحظة ملكية طاولة التجربة");
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "items-reports",
                    "تقارير الأصناف",
                    "تقرير QR كود الطاولات",
                    "qrCodeInvoiceReport");
            report.choose("رقم الطاولة", code);
            report.show("استعراض");
            ReportTableAssertions.labeledText(report.cells(), ": رقم الطاولة", code);
            var errors = report.renderingErrors();
            Assert.assertTrue(
                    errors.isEmpty(),
                    "TABLE_QR_RENDERING_ERROR: selected table number matched but QR report element"
                            + " failed: "
                            + errors);
        }
    }
}
