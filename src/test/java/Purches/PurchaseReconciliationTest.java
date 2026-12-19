package Purches;

import FinancialMovementsTest.FinancialWorkflow;
import Plugin_ERP.System_Modules.Login.Coverage.ReportCataloguePage;
import Plugin_ERP.System_Modules.Login.Coverage.TransactionDashboardPage;
import Plugin_ERP.System_Modules.Login.purches.PurchaseReviewControls;
import Plugin_ERP.Util.AppDatePicker;
import TestSupport.DisplayedRowAssertions;
import TestSupport.ReportTableAssertions;
import TestSupport.WorkflowCleanupOrder;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import java.time.LocalDate;
import java.util.*;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.*;

/** Narrow purchase checks against independently owned source documents. */
public final class PurchaseReconciliationTest extends PurchaseFormActions {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private final List<FinancialWorkflow> children = new ArrayList<>();
    private PurchaseReviewControls ui;

    @BeforeMethod(alwaysRun = true)
    public void bindControls() {
        ui = new PurchaseReviewControls(driver, page);
    }

    @Override
    @AfterMethod(alwaysRun = true)
    public void finishPurchaseCase(ITestResult result) {
        for (var flow : children) flow.capture();
        super.finishPurchaseCase(result);
    }

    @Override
    @AfterClass(alwaysRun = true)
    public void cleanPurchasePage() {
        WorkflowCleanupOrder.closeChildrenBeforeParents(children, () -> super.cleanPurchasePage());
    }

    @Test
    @Story("ERP-1693 — تقاطع الفترة والمورد ونوع الحركة والسداد")
    public void intersectListFilters() {
        String today = page.puListFixtureDate();
        String earlier = LocalDate.parse(today).minusDays(1).toString();
        var match = data.seedPurchase(1, "Purchases", today, "1", "40");
        var previous = data.seedPurchase(2, "Purchases", earlier, "1", "40");
        data.seedPurchase(3, "Purchases", today, "1", "100");
        data.seedPurchase(4, "PurchaseOrders", today, "1", "0");
        String name = data.supplier().name();
        data.beginScenario();
        data.seedPurchase(5, "Purchases", today, "1", "40");
        page.puListScope(name);
        page.puListRadio("type", "purch");
        page.puListRadio("status", "1");
        page.puListText("fromDate", today);
        page.puListText("toDate", today);
        var rows = page.puAwaitRenderedRows(Set.of(match.id()));
        DisplayedRowAssertions.amount(rows.getFirst(), "40", "المدفوع");
        page.puListText("fromDate", earlier);
        page.puWaitListIds(Set.of(match.id(), previous.id()));
    }

    @Test
    @Story("ERP-1692 — عزل مستند غير مرحل عند تبديل حالة الترحيل")
    public void postingFilterRoundTrip() {
        var invoice = data.seedPurchase(1, "Purchases", page.puListFixtureDate(), "1", "0");
        Assert.assertEquals(data.read(invoice).get("isPosted"), false);
        page.puListScope(data.supplier().name());
        page.puWaitListIds(Set.of(invoice.id()));
        String selector = "div[name=isPosted] input[type=search]";
        var options = ui.options(selector);
        Allure.addAttachment("Posting choices", options.toString());
        String negative =
                options.stream()
                        .filter(x -> x.contains("غير") || x.contains("لم ") || x.equals("لا"))
                        .findFirst()
                        .orElseThrow();
        String positive =
                options.stream()
                        .filter(
                                x ->
                                        !x.equals(negative)
                                                && !x.contains("الكل")
                                                && !x.contains("الجميع"))
                        .findFirst()
                        .orElseThrow();
        ui.choose(selector, positive);
        page.puApplyListFilters();
        page.puWaitListIds(Set.of());
        ui.choose(selector, negative);
        page.puApplyListFilters();
        page.puWaitListIds(Set.of(invoice.id()));
    }

    @Test
    @Story("V12 — رصد حدود فترة معكوسة ثم استعادة نطاق صحيح")
    public void reversedDateRecovery() {
        String day = page.puListFixtureDate();
        var invoice = data.seedPurchase(1, "Purchases", day, "1", "0");
        page.puListScope(data.supplier().name());
        page.puListText("fromDate", day);
        page.puListText("toDate", LocalDate.parse(day).minusDays(1).toString());
        page.puAwaitListReady();
        Allure.addAttachment(
                "V12 applied boundaries",
                AppDatePicker.readBoundary(driver, "fromDate")
                        + " / "
                        + AppDatePicker.readBoundary(driver, "toDate")
                        + " rows="
                        + page.puListRows().size());
        page.puListText("toDate", day);
        page.puListText("fromDate", day);
        page.puWaitListIds(Set.of(invoice.id()));
    }

    @Test
    @Story("V11 — تكرار مرجع المورد مع حماية الفاتورة الأصلية")
    public void duplicateReferencePreservesSource() {
        var source = data.seedPurchase(1, "Purchases", page.puListFixtureDate(), "1", "0");
        var reference = source.values().get("referenceNumber").toString();
        prepare("Credit");
        fill("picker");
        page.puType(By.cssSelector("input[name=ReferenceNumber]"), reference);
        page.puSave(false);
        awaitSaveOutcome();
        page.puSettled();
        var records = capture();
        Assert.assertTrue(records.size() <= 1);
        for (var saved : records) {
            Assert.assertNotEquals(saved.id(), source.id());
            Assert.assertEquals(data.read(saved).get("referenceNumber"), reference);
        }
        Allure.addAttachment(
                "V11 result", "saved=" + records.size() + " validation=" + page.puValidation());
        sameNumber(data.read(source).get("net"), "100");
        Assert.assertEquals(data.read(source).get("referenceNumber"), reference);
    }

    @Test
    @Story("ERP-1694 — انتقال الفاتورة بين مرشحات السداد بعد دفعتين")
    public void paymentTransition() {
        var invoice = create("picker", "Credit", false);
        var flow =
                new FinancialWorkflow(
                        driver,
                        true,
                        supplier.id(),
                        supplier.name(),
                        agent.name(),
                        invoice.id(),
                        data.read(invoice).get("code"));
        children.add(flow);
        verifyStatus(invoice, "0", "0");
        flow.pay("100");
        verifyStatus(invoice, "1", "100");
        flow.pay("200");
        verifyStatus(invoice, "2", "300");
        assertStock("3");
    }

    private void verifyStatus(PurchaseTestData.Record invoice, String current, String amount) {
        page.puListScope(supplier.name());
        for (String value : List.of("0", "1", "2")) {
            page.puListRadio("status", value);
            if (!current.equals(value)) {
                page.puWaitListIds(Set.of());
                continue;
            }
            var row = page.puAwaitRenderedRows(Set.of(invoice.id())).getFirst();
            DisplayedRowAssertions.amount(row, amount, "المدفوع");
            DisplayedRowAssertions.amount(
                    row,
                    number("300").subtract(number(amount)).toPlainString(),
                    "الباقي",
                    "المتبقي");
        }
    }

    @Test
    @Story("ERP-1708 — مطابقة صافي فاتورتين في تفصيل وإجمالي التقرير")
    public void reportTotalsReconcile() {
        String date = page.puListFixtureDate();
        data.seedPurchase(1, "Purchases", date, "1", "0");
        data.seedPurchase(2, "Purchases", date, "2", "0");
        data.seedPurchase(
                3, "Purchases", LocalDate.parse(date).minusDays(1).toString(), "0.7", "0");
        for (String button : List.of("استعراض", "استعراض اجمالي")) {
            try (var report = openReport()) {
                report.choose("المورد", data.supplier().name());
                report.period(date, date);
                report.show(button);
                ReportTableAssertions.total(report.cells(), "الاجمالي العام:", "الصافي", "300");
            }
        }
    }

    private ReportCataloguePage openReport() {
        var report = new ReportCataloguePage(driver);
        report.open("purchase-reports", "تقارير المشتريات", "تقرير المشتريات", "purchaseReport");
        return report;
    }

    @Test
    @Story("V13 — توثيق حقلي المورد الرئيسي وتوزيع الفواتير مع مرشحات التقرير")
    public void reportDimensionFilters() {
        String date = page.puListFixtureDate();
        data.seedPurchase(1, "Purchases", date, "1", "0");
        data.seedPurchase(2, "PurchaseOrders", date, "2", "0");
        var party = data.supplier().name();
        var store = data.store(1).name();
        var agentName = data.agent().name();
        data.beginScenario();
        data.seedPurchase(3, "Purchases", date, "3", "0");
        try (var report = openReport()) {
            Allure.addAttachment(
                    "V13 filters",
                    ui.state("div[name=mainDealer] input[type=search]")
                            + " / "
                            + ui.state("div[name=distributingInvoices] input[type=search]"));
            report.choose("المورد", party);
            ui.choose("div[name=defaultStoreId] input[type=search]", store);
            ui.choose("div[name=agent] input[type=search]", agentName);
            var field = "div[name=transactionType] input[type=search]";
            var choices = ui.options(field);
            Allure.addAttachment("Report movement types", choices.toString());
            ui.choose(
                    field,
                    choices.stream()
                            .filter(t -> t.contains("مشتريات") && !t.contains("مرتجع"))
                            .findFirst()
                            .orElseThrow());
            report.show("استعراض");
            var cells = report.cells();
            ReportTableAssertions.excludes(cells, data.supplier().name());
            ReportTableAssertions.total(cells, "الاجمالي العام:", "الصافي", "100");
        }
    }

    @Test
    @Story("ERP-1711 — مطابقة صافي المشتريات عبر تجميعين")
    public void groupingDoesNotChangeTotal() {
        String date = page.puListFixtureDate();
        for (int i = 1; i <= 3; i++)
            data.seedPurchase(i, "Purchases", date, List.of("0.4", "0.6", "1").get(i - 1), "0");
        List<String> choices = null;
        for (int i = 0; i < 2; i++) {
            try (var report = openReport()) {
                report.choose("المورد", data.supplier().name());
                String selector = "div[name=groupBy] input[type=search]";
                if (choices == null) {
                    choices = ui.options(selector);
                    Allure.addAttachment("Group by", choices.toString());
                    Assert.assertTrue(choices.size() >= 2);
                }
                ui.choose(selector, choices.get(i));
                report.show("استعراض اجمالي");
                ReportTableAssertions.total(report.cells(), "الاجمالي العام:", "الصافي", "200");
            }
        }
    }

    @Test
    @Story("ERP-1713 — مطابقة صف المورد بعد الشراء والمرتجع")
    public void dashboardSupplierNet() {
        String day = page.puListFixtureDate();
        data.seedPurchase(1, "Purchases", day, "3", "0");
        data.seedPurchase(2, "ReturnPurchases", day, "0.8", "0");
        var name = data.supplier().name();
        data.beginScenario();
        data.seedPurchase(3, "Purchases", day, "0.5", "0");
        dashboard();
        var row = ui.dashboardRow("المرتجعات", name);
        DisplayedRowAssertions.amount(row, "300", "المشتريات");
        DisplayedRowAssertions.amount(row, "80", "المرتجعات");
        DisplayedRowAssertions.amount(row, "220", "الصافي");
        DisplayedRowAssertions.amount(
                ui.dashboardRow("المرتجعات", data.supplier().name()), "50", "الصافي");
    }

    private void dashboard() {
        new TransactionDashboardPage(driver).open(TransactionDashboardPage.Dashboard.PURCHASES);
        Allure.addAttachment(
                "Dashboard tables",
                driver.findElements(By.tagName("table")).stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed)
                        .map(org.openqa.selenium.WebElement::getText)
                        .toList()
                        .toString());
    }

    @Test
    @Story("ERP-1714 — مطابقة صف أمر الشراء بعد التحويل الكامل")
    public void dashboardConvertedOrder() {
        convertOrder();
        dashboard();
        var row = ui.dashboardRow("اوامر الشراء", supplier.name());
        DisplayedRowAssertions.amount(row, "300", "اوامر الشراء");
        DisplayedRowAssertions.amount(row, "300", "المشتريات المنفذه");
        DisplayedRowAssertions.amount(row, "0", "الفرق");
    }

    @Test
    @Story("ERP-1712 — زوال نتيجة المورد عند تقييد التقرير بمخزن بلا حركات")
    public void conflictingStoreExcludesPreviousRows() {
        String date = page.puListFixtureDate();
        var invoice = data.seedPurchase(1, "Purchases", date, "1.2", "0");
        var party = data.supplier().name();
        var code = data.read(invoice).get("code").toString();
        var other = data.store(2).name();
        for (boolean conflict : List.of(false, true, false)) {
            try (var report = openReport()) {
                report.choose("المورد", party);
                if (conflict) ui.choose("div[name=defaultStoreId] input[type=search]", other);
                report.show("استعراض اجمالي");
                var rows = report.cells();
                if (conflict) {
                    ReportTableAssertions.excludes(rows, party);
                    Assert.assertTrue(report.renderingErrors().isEmpty());
                } else {
                    ReportTableAssertions.row(rows, code, "رقم الحركة", "المورد", party);
                    ReportTableAssertions.total(rows, "الاجمالي العام:", "الصافي", "120");
                }
            }
        }
    }

    @Test
    @Story("ERP-1716 — عزل قيم المشتريات بين مندوبين")
    public void dashboardAgentAttribution() {
        var day = page.puListFixtureDate();
        var a = agent("attribution-a");
        var b = agent("attribution-b");
        data.seedPurchase(1, "Purchases", day, "1", "0", a);
        data.seedPurchase(2, "Purchases", day, "1.7", "0", b);
        dashboard();
        DisplayedRowAssertions.amount(ui.dashboardRow("المندوب", a.name()), "100", "المشتريات");
        DisplayedRowAssertions.amount(ui.dashboardRow("المندوب", b.name()), "170", "المشتريات");
    }

    private PurchaseTestData.Record agent(String key) {
        return data.fixture(
                key,
                "Agents",
                PurchaseTestData.fields(
                        "nature",
                        "Purch",
                        "isActive",
                        true,
                        "commissionSlices",
                        List.of(),
                        "itemCommissions",
                        List.of()));
    }

    @Test
    @Story("ERP-1717 — ثبات صفوف الموردين عند فرز صافي المشتريات")
    public void dashboardSupplierSort() {
        String date = page.puListFixtureDate();
        data.seedPurchase(1, "Purchases", date, "1", "0");
        String first = data.supplier().name();
        data.beginScenario();
        data.seedPurchase(2, "Purchases", date, "2", "0");
        String second = data.supplier().name();
        dashboard();
        for (int i = 0; i < 2; i++) {
            var header =
                    driver.findElement(
                            By.xpath(
                                    "//table[.//thead//th[contains(.,'المرتجعات')]]//th[contains(.,'الصافي')]"));
            var before = header.getDomAttribute("aria-sort");
            header.click();
            new org.openqa.selenium.support.ui.WebDriverWait(
                            driver, java.time.Duration.ofSeconds(10))
                    .until(d -> !Objects.equals(before, header.getDomAttribute("aria-sort")));
            var body = header.findElement(By.xpath("ancestor::table[1]/tbody")).getText();
            Assert.assertTrue(body.contains(first) && body.contains(second), body);
            Assert.assertEquals(
                    body.indexOf(first) < body.indexOf(second),
                    "ascending".equals(header.getDomAttribute("aria-sort")));
            DisplayedRowAssertions.amount(ui.dashboardRow("المرتجعات", first), "100", "الصافي");
            DisplayedRowAssertions.amount(ui.dashboardRow("المرتجعات", second), "200", "الصافي");
        }
    }
}
