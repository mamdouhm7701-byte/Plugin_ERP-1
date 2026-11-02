/* شرح الملف: ثلاث حالات مستقلة لتقرير حجز الخرسانة: قبل التسليم، وبعد تسليم وحدة، وبعد تسليم الوحدتين. يطابق أصل الحجز والمنفذ والمتبقي وكود الصنف وإجماليات الكميات والقيم. إنشاء الحجز يترك المخزون ثابتًا، وإذن التسليم وحده يخصم الكمية المسلمة. */
package Invoice;

import Plugin_ERP.BranchProfiles.BranchPolicies;
import Plugin_ERP.BranchProfiles.BranchProfiles;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.ReportTableAssertions;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.math.BigDecimal;
import java.util.List;

public final class ReservationProgressReportContentTest extends ConcreteOwnedReportScenario {
    private BigDecimal stockBeforeReservation;

    @Override
    protected void prepareReservationReferences() {
        stockBeforeReservation = number(data.balance(item, 1));
        Assert.assertEquals(stockBeforeReservation.compareTo(new BigDecimal("1000")), 0);
    }

    @Test
    public void unexecutedReservationShowsOriginalTwoAndRemainingTwoWithZeroDelivered() {
        review(0);
    }

    @Test
    public void partiallyDeliveredReservationShowsOneDeliveredAndOneRemaining() {
        review(1);
    }

    @Test
    public void fullyDeliveredReservationShowsTwoDeliveredAndZeroRemaining() {
        review(2);
    }

    private void review(int delivered) {
        var profile = BranchProfiles.selected().orElseThrow();
        Assert.assertEquals(
                profile.expected().activityType(), BranchPolicies.ActivityType.CONCRETE);
        Assert.assertEquals(profile.expected().taxPolicy(), BranchPolicies.TaxPolicy.NET_BASED);
        var source = saveOwnedReservation();
        sameNumber(data.balance(item, 1), stockBeforeReservation.toPlainString());
        String code = data.read(source).get("code").toString();
        String itemCode = data.read(item).get("code").toString();
        if (delivered > 0) saveOwnedDelivery(source, Integer.toString(delivered));
        sameNumber(data.balance(item, 1), Integer.toString(1000 - delivered));
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "sales-reports",
                    "تقارير المبيعات",
                    "تقرير الحجوزات والمنفذ منها",
                    "reservationDetailsReport");
            report.code(code);
            report.choose("العميل", customer.name());
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.labeledText(cells, "حجز :", code);
            ReportTableAssertions.labeledText(cells, "العميل:", customer.name());
            var row = ReportTableAssertions.row(cells, item.name(), "الصنف");
            ReportTableAssertions.text(cells, row, "كود الصنف", itemCode);
            for (var anchor :
                    List.of(
                            row,
                            ReportTableAssertions.row(cells, "الاجمالي", "الصنف"),
                            ReportTableAssertions.row(cells, "الاجمالي العام", "الصنف"))) {
                amounts(cells, anchor, "اصل الحجز", 2);
                amounts(cells, anchor, "المباع", delivered);
                amounts(cells, anchor, "المتبقي", 2 - delivered);
            }
        }
    }

    private void amounts(
            List<Plugin_ERP.Util.PrintedInvoiceAssertions.Cell> cells,
            Plugin_ERP.Util.PrintedInvoiceAssertions.Cell row,
            String group,
            int quantity) {
        ReportTableAssertions.groupedAmount(cells, row, group, "كمية", Integer.toString(quantity));
        ReportTableAssertions.groupedAmount(
                cells, row, group, "قيمة", Integer.toString(quantity * 100));
    }
}
