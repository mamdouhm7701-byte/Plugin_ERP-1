package GenralAccountantTest;

import Plugin_ERP.BranchProfiles.BranchProfileScope;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;

import TestSupport.AnalyticalReportAssertions;
import TestSupport.ReportTableAssertions;

import io.qameta.allure.Allure;
import io.qameta.allure.Story;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;

/** Native account selection, isolated journal indicators and complete report output. */
public final class AnalyticalAccountReportSelectionTest extends VoucherContentScenario {
    private OwnedVoucher first, second;

    private void preparedVouchers() {
        if (first == null) {
            first = createBalancedVoucher("100.25", "analytical-first");
            second = createBalancedVoucher("40", "analytical-second");
        }
        Assert.assertNotNull(second, "Owned analytical account controls are incomplete");
        Assert.assertNotEquals(first.debit().id(), second.debit().id());
        unchanged();
    }

    private void unchanged() {
        verifyStored(first, first.amount());
        verifyStored(second, second.amount());
    }

    private String choice(OwnedVoucher voucher) {
        return voucher.debit().values().get("code") + " - " + voucher.debit().name();
    }

    private ReportCataloguePage open(OwnedVoucher voucher) {
        var report = new ReportCataloguePage(driver);
        report.open(
                "analytical-accounts-reports",
                "تقارير الحسابات",
                "تقرير كشف حساب الأستاذ",
                "accountStatementDetails");
        report.choose("اسم الحساب", choice(voucher));
        return report;
    }

    private void selectedReport(
            ReportCataloguePage report, OwnedVoucher selected, OwnedVoucher excluded) {
        report.show("استعراض");
        var request = report.requestedFilters();
        Assert.assertEquals(request.get("reportName"), "AccountStatementDetails-Analytical-ar");
        var filters = (Map<?, ?>) request.get("filters");
        Assert.assertNotNull(filters);
        Assert.assertEquals(filters.get("id"), selected.debit().id());
        Assert.assertEquals(
                filters.get("branchIdList"),
                BranchProfileScope.currentOrSelected().orElseThrow().expected().branchId());
        Assert.assertTrue(
                report.renderingErrors().isEmpty(), "Analytical account rendering failed");
        report.goToPage(1);
        var indicators = report.cells();
        AnalyticalReportAssertions.amount(indicators, "عدد الحسابات", "ACCOUNTS", "1");
        AnalyticalReportAssertions.amount(indicators, "عدد القيود", "VOUCHERS", "1");
        AnalyticalReportAssertions.amount(indicators, "الرصيد الافتتاحي", "OPENING BALANCE", "0");
        AnalyticalReportAssertions.amount(
                indicators, "إجمالي المدين", "TOTAL DEBIT", selected.amount());
        AnalyticalReportAssertions.amount(indicators, "إجمالي الدائن", "TOTAL CREDIT", "0");
        AnalyticalReportAssertions.amount(
                indicators, "الرصيد الختامي", "CLOSING BALANCE", selected.amount());
        AnalyticalReportAssertions.amount(indicators, "أيام بها قيود", "ACTIVE DAYS", "1");
        AnalyticalReportAssertions.amount(indicators, "القيود اليدوية", "MANUAL VOUCHERS", "1");
        AnalyticalReportAssertions.amount(
                indicators, "أكبر سطر قيد", "LARGEST LINE", selected.amount());
        AnalyticalReportAssertions.amount(
                indicators, "متوسط قيمة القيد", "AVG. VOUCHER", selected.amount());
        AnalyticalReportAssertions.amount(
                indicators, "متوسط قيمة السطر", "AVG. LINE", selected.amount());
        AnalyticalReportAssertions.amount(
                indicators, "صافي حركة الفترة", "NET MOVEMENT", selected.amount());
        var cells = report.allPages(10);
        Allure.addAttachment(
                "Analytical account selection cells",
                "application/json",
                new org.json.JSONArray(
                                cells.stream()
                                        .map(
                                                c ->
                                                        Map.of(
                                                                "text",
                                                                c.text(),
                                                                "x",
                                                                c.x(),
                                                                "y",
                                                                c.y(),
                                                                "width",
                                                                c.width(),
                                                                "height",
                                                                c.height()))
                                        .toList())
                        .toString(),
                ".json");
        Assert.assertTrue(
                cells.stream().anyMatch(c -> c.text().contains(selected.debit().name())),
                "Selected owned account must appear in the generated report");
        ReportTableAssertions.excludes(cells, excluded.debit().name());
    }

    @Test
    @Story("اختيار حساب الأستاذ التحليلي يرسل الحساب وفرع التشغيل ويستبعد الحساب الآخر")
    public void selectedAccountAndOwnedBranchReachAnalyticalReport() {
        preparedVouchers();
        try (var report = open(first)) {
            selectedReport(report, first, second);
        }
        unchanged();
    }

    @Test
    @Story("تغيير الحساب في كشف الأستاذ التحليلي يستبدل العرض السابق دون تعديل القيود")
    public void changingAccountReplacesPreviouslySelectedAccount() {
        preparedVouchers();
        try (var report = open(first)) {
            selectedReport(report, first, second);
            report.close();
            report.choose("اسم الحساب", choice(second));
            selectedReport(report, second, first);
        }
        unchanged();
    }
}
