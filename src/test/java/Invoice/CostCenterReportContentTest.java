/* شرح الملف: يراجع ظهور توزيع فاتورة مبيعات بقيمة٣٠٠ على مركز تكلفة معلوم، في التفصيلي والإجمالي، وبالتجميع حسب الحساب أو المركز. كل شكل حالة مستقلة. يثبت التوزيع المحفوظ والفلاتر قبل مراجعة التقرير. لا يعتبر فتح التقرير نجاحًا، ومطابقة الأعمدة التفصيلية تظل غير مؤهلة إذا لم تظهر الحركة أصلًا. */
package Invoice;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.Invoice.SalesCostCenterAllocationPage;
import Plugin_ERP.Util.VueComponentAccess;

import TestSupport.*;

import org.testng.Assert;
import org.testng.annotations.*;

import java.time.Duration;
import java.util.*;

public final class CostCenterReportContentTest extends SalesScenarioTest {
    private BasicDataFixtures masters;
    private BasicDataFixtures.Record account, center;
    private OwnedBranchOptions options;
    private OwnedBranchAccountingBindings bindings;
    private boolean prepared;
    private boolean sourceAttempted;

    private void prepareSource() throws Exception {
        if (prepared) return;
        if (sourceAttempted)
            throw new IllegalStateException(
                    "تجهيز توزيع مركز التكلفة لم يكتمل؛ راجع فشل التجهيز الأول وسجلات الاسترجاع");
        sourceAttempted = true;
        var branch = BranchProfileReader.capture(driver, Duration.ofSeconds(30));
        Assert.assertEquals(branch.activityType(), ActivityType.PUBLIC);
        Assert.assertEquals(branch.taxPolicy(), TaxPolicy.NET_BASED);
        masters = new BasicDataFixtures(driver);
        account = masters.distributableAccount("cost-report-sales");
        Assert.assertEquals(masters.read(account).get("isDistributable"), true);
        options = new OwnedBranchOptions(driver, Map.of("enableCostCenters", true));
        bindings =
                new OwnedBranchAccountingBindings(driver, Map.of("salesAccountId", account.id()));
        var parent = masters.fixture("cost-report-parent", "CostCenters", treeFields(null));
        center = masters.fixture("cost-report-child", "CostCenters", treeFields(parent));
        prepare("Credit");
        fill("picker");
        var allocation = new SalesCostCenterAllocationPage(driver);
        allocation.open();
        allocation.add(center.name(), "300", marker + " allocation");
        allocation.closeCompleted();
        var invoice = save(false);
        var stored = data.read(invoice);
        var allocations = (List<?>) stored.get("costCenters");
        Assert.assertEquals(allocations.size(), 1, "عدد بنود توزيع الفاتورة المحفوظة");
        var line = (Map<?, ?>) allocations.getFirst();
        Assert.assertEquals(line.get("costCenterId"), center.id(), "مركز تكلفة الفاتورة المحفوظ");
        Assert.assertEquals(line.get("costCenterArabicName"), center.name());
        Assert.assertEquals(
                number(line.get("value")).compareTo(new java.math.BigDecimal("300")), 0);
        Assert.assertEquals(line.get("notes"), marker + " allocation");
        io.qameta.allure.Allure.addAttachment(
                "توزيع الفاتورة المحفوظ قبل مراجعة التقرير",
                "application/json",
                org.json.simple.JSONValue.toJSONString(
                        Map.of(
                                "invoiceCode",
                                stored.get("code"),
                                "account",
                                account.name(),
                                "center",
                                center.name(),
                                "allocation",
                                line)),
                ".json");
        prepared = true;
    }

    private Map<String, Object> treeFields(BasicDataFixtures.Record parent) {
        var values =
                BasicDataFixtures.fields(
                        "code",
                        parent == null
                                ? Integer.toString(
                                        java.util.concurrent.ThreadLocalRandom.current()
                                                .nextInt(7000000, 9999999))
                                : parent.values().get("code") + "01",
                        "type",
                        parent == null ? "Main" : "Sub",
                        "level",
                        parent == null ? 1 : 2,
                        "nature",
                        "Debit",
                        "finalAccountType",
                        "Budget",
                        "isDistributable",
                        false,
                        "isSharedBetweenBranches",
                        false,
                        "prevDebit",
                        0,
                        "prevCredit",
                        0,
                        "previousBalances",
                        List.of());
        if (parent != null) values.put("parentId", parent.id());
        return values;
    }

    private void review(String group, String button) throws Exception {
        prepareSource();
        try (var report = new ReportCataloguePage(driver)) {
            report.open(
                    "accounts-reports",
                    "تقارير الحسابات",
                    "تقرير مراكز التكلفة",
                    "costCenterReport");
            report.choose("اسم الحساب", account.name());
            report.choose("مراكز التكلفة", center.name());
            report.choose("تجميع علي", group);
            report.show(button);
            var filters =
                    (Map<?, ?>)
                            VueComponentAccess.execute(
                                    driver,
                                    """
                                    const q=new URL(location.href).searchParams.get('q');
                                    const p=JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(q),c=>c.charCodeAt(0))));
                                    return {accountId:p.accountId,costCenterId:p.costCenterId,groupBy:p.groupBy};
                                    """);
            Assert.assertEquals(filters.get("accountId"), account.id(), "حساب التقرير المرسل");
            Assert.assertEquals(filters.get("costCenterId"), center.id(), "مركز التقرير المرسل");
            Assert.assertEquals(
                    filters.get("groupBy"), group.equals("الحساب") ? "Account" : "CostCenter");
            var cells = report.cells();
            io.qameta.allure.Allure.addAttachment(
                    "بيانات تقرير توزيع مراكز التكلفة",
                    "application/json",
                    org.json.simple.JSONValue.toJSONString(
                            cells.stream()
                                    .map(
                                            cell ->
                                                    Map.of(
                                                            "text",
                                                            cell.text(),
                                                            "x",
                                                            cell.x(),
                                                            "y",
                                                            cell.y()))
                                    .toList()),
                    ".json");
            Assert.assertTrue(
                    cells.stream().anyMatch(cell -> cell.text().contains(center.name())),
                    "COST_CENTER_REPORT_SAVED_ALLOCATION_MISSING: saved owned allocation300 and"
                            + " exact request filters verified; selected center is absent from "
                            + group
                            + " / "
                            + button);
            Assert.assertTrue(
                    cells.stream().anyMatch(cell -> cell.text().contains(account.name())),
                    "حساب توزيع الفاتورة في التقرير");
            Assert.assertTrue(
                    cells.stream()
                            .map(cell -> cell.text().replace(",", "").trim())
                            .filter(text -> text.matches("-?[0-9]+(\\.[0-9]+)?"))
                            .anyMatch(
                                    text ->
                                            new java.math.BigDecimal(text)
                                                            .compareTo(
                                                                    new java.math.BigDecimal("300"))
                                                    == 0),
                    "قيمة توزيع الفاتورة٣٠٠ في التقرير؛ مطابقة الأعمدة تحتاج صفًا ظاهرًا");
        }
    }

    @Test
    public void detailedAccountGroupingIncludesSavedAllocation() throws Exception {
        review("الحساب", "استعراض تفصيلي");
    }

    @Test
    public void totalAccountGroupingIncludesSavedAllocation() throws Exception {
        review("الحساب", "استعراض اجمالي");
    }

    @Test
    public void detailedCenterGroupingIncludesSavedAllocation() throws Exception {
        review("مراكز التكلفة", "استعراض تفصيلي");
    }

    @Test
    public void totalCenterGroupingIncludesSavedAllocation() throws Exception {
        review("مراكز التكلفة", "استعراض اجمالي");
    }

    @AfterClass(alwaysRun = true)
    @Override
    public void retrySalesCleanup() {
        super.retrySalesCleanup();
        try {
            if (bindings != null) bindings.close();
            if (options != null) options.close();
            if (masters != null) masters.close();
        } catch (Exception failure) {
            throw new IllegalStateException(
                    "لم يكتمل استرجاع إعدادات ومراكز تجربة التقرير؛ سجل الاسترجاع محفوظ", failure);
        }
    }
}
