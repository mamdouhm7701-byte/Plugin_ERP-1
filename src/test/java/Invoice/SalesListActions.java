/* شرح الملف: تجميع خطوات البحث والتصفية ومراجعة القائمة، ضمن المبيعات.
 */
package Invoice;

import Plugin_ERP.System_Modules.Login.Invoice.InvoicListPage;
import java.util.*;
import org.testng.Assert;

public abstract class SalesListActions extends SalesScenarioTest {
    protected String seedDate;

    @org.testng.annotations.BeforeMethod(alwaysRun = true)
    public void selectBrowsePairScope(java.lang.reflect.Method method) {
        if (data != null) data.browsePairContext(getClass().getName(), method.getName());
    }

    protected final void withReadOnlyInvoicePair(Runnable checks) {
        if (!data.sharesBrowsePair()) {
            checks.run();
            return;
        }
        data.classDatasetFixtures(
                "browse-pair",
                () -> {
                    var a = seed(1);
                    var b = seed(2);
                    try {
                        data.verifyDatasetInvoices(data.customer(), Set.of(a.id(), b.id()));
                    } catch (RuntimeException | AssertionError failure) {
                        throw new AssertionError("dataset تلوّث", failure);
                    }
                    checks.run();
                    data.verifyDatasetInvoices(data.customer(), Set.of(a.id(), b.id()));
                    return null;
                });
    }

    protected void ownCustomerFilterReturnsOnlyOwnDocuments() {
        var a = seed(1);
        var b = seed(2);
        page.slListScope(data.customer().name());
        page.slWaitListIds(Set.of(a.id(), b.id()));
        verifyDisplayed(a, "0");
        verifyDisplayed(b, "0");
        Assert.assertEquals(page.slListRows().size(), 2);
    }

    protected void verifySubmittedCodeFilter(String part) {
        var filterEvidence = page.slCodeFilterEvidence(part);
        Assert.assertEquals(
                Objects.toString(filterEvidence.get("dealerId"), ""),
                data.customer().id().toString(),
                "طلب البحث يجب أن يظل على عميل التجربة نفسه");
        io.qameta.allure.Allure.addAttachment(
                "قيمة فلتر الكود المكتوبة والمرسلة للبرنامج",
                "application/json",
                new org.json.JSONObject(filterEvidence).toString(2),
                ".json");
    }

    protected void exactCodeFilterFindsOwnedDocument() {
        var a = seed(1);
        seed(2);
        page.slListScope(data.customer().name());
        page.slListText("filteredCode", data.read(a).get("code").toString());
        page.slWaitListIds(Set.of(a.id()));
        verifyDisplayed(a, "0");
    }

    protected void notesFilterFindsOwnedDocument() {
        var a = seed(1);
        seed(2);
        page.slListScope(data.customer().name());
        page.slListText("notes", a.name());
        page.slWaitListIds(Set.of(a.id()));
        verifyDisplayed(a, "0");
    }

    protected void unmatchedCodeShowsNoOwnDocuments() {
        var a = seed(1);
        page.slListScope(data.customer().name());
        page.slWaitListIds(Set.of(a.id()));
        page.slListText("filteredCode", "QA-SL-NO-MATCH-" + UUID.randomUUID());
        page.slWaitListIds(Set.of());
    }

    public Object[][] pageSizes() {
        return new Object[][] {{15}, {25}, {50}, {100}, {500}};
    }

    protected void pageSizeKeepsOwnedResults(int size) {
        var a = seed(1);
        var b = seed(2);
        page.slListScope(data.customer().name());
        page.slWaitListIds(Set.of(a.id(), b.id()));
        verifyDisplayed(a, "0");
        verifyDisplayed(b, "0");
        var list = new InvoicListPage(driver);
        list.setInvoicePageSize(size);
        page.slWaitListIds(Set.of(a.id(), b.id()));
        verifyDisplayed(a, "0");
        verifyDisplayed(b, "0");
        Assert.assertEquals(list.getInvoicePageSize(), size);
    }

    protected void paginationHasNoDuplicatesAndReturnsToFirst() {
        Set<Object> expected = openPaginationDataset();
        var list = new InvoicListPage(driver);
        list.setInvoicePageSize(25);
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(35))
                .until(
                        d ->
                                page.slListRows().size() == 25
                                        && page.slListRows().stream()
                                                .allMatch(r -> expected.contains(r.get("id"))));
        Set<Object> first = ids();
        Assert.assertFalse(list.isPreviousInvoicePageEnabled());
        list.goToNextInvoicePage();
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(35))
                .until(d -> page.slListRows().size() == 1);
        Set<Object> second = ids();
        Assert.assertTrue(Collections.disjoint(first, second));
        var union = new HashSet<>(first);
        union.addAll(second);
        Assert.assertEquals(union, expected);
        Assert.assertFalse(list.isNextInvoicePageEnabled());
        list.goToFirstInvoicePage();
        page.slWaitListIds(first);
        list.goToLastInvoicePage();
        page.slWaitListIds(second);
        Assert.assertEquals(list.getCurrentInvoicePageNumber(), 2);
        list.goToPreviousInvoicePage();
        page.slWaitListIds(first);
        Assert.assertEquals(list.getCurrentInvoicePageNumber(), 1);
    }

    protected Set<Object> openPaginationDataset() {
        var expected = new HashSet<Object>();
        for (int i = 0; i < 26; i++) expected.add(seed(i).id());
        page.slListScope(data.customer().name());
        return expected;
    }

    protected void sortingCodeKeepsOwnedRecords() {
        var a = seed(1);
        var b = seed(2);
        page.slListScope(data.customer().name());
        page.slWaitListIds(Set.of(a.id(), b.id()));
        verifyDisplayed(a, "0");
        verifyDisplayed(b, "0");
        var list = new InvoicListPage(driver);
        for (boolean ascending : new boolean[] {true, false}) {
            list.sortInvoiceColumn("الكود", ascending);
            page.slWaitListIds(Set.of(a.id(), b.id()));
            new org.openqa.selenium.support.ui.WebDriverWait(
                            driver, java.time.Duration.ofSeconds(30))
                    .ignoring(org.openqa.selenium.StaleElementReferenceException.class)
                    .withMessage(
                            "Sales codes did not settle in requested order, ascending=" + ascending)
                    .until(
                            d ->
                                    list.getInvoiceColumnValues("الكود").size() == 2
                                            && list.isInvoiceColumnSorted("الكود", ascending));
            page.slWaitListIds(Set.of(a.id(), b.id()));
            verifyDisplayed(a, "0");
            verifyDisplayed(b, "0");
        }
    }

    protected void clearingCodeRestoresOwnCustomerScope() {
        var a = seed(1);
        var b = seed(2);
        page.slListScope(data.customer().name());
        page.slWaitListIds(Set.of(a.id(), b.id()));
        verifyDisplayed(a, "0");
        verifyDisplayed(b, "0");
        page.slListText("filteredCode", data.read(a).get("code").toString());
        page.slWaitListIds(Set.of(a.id()));
        page.slListText("filteredCode", "");
        page.slWaitListIds(Set.of(a.id(), b.id()));
        verifyDisplayed(a, "0");
        verifyDisplayed(b, "0");
    }

    protected void exportsOwnFilteredListToExcel() {
        export("excel");
    }

    protected void exportsOwnFilteredListToPdf() {
        export("pdf");
    }

    protected void ownedAgentFilterKeepsOnlyOwnDocuments() {
        var a = seed(1);
        var b =
                new SalesSeedInvoices(data)
                        .forList(2, "Sales", seedDate, "1", "0", data.otherSalesAgent());
        page.slListScope(data.customer().name());
        page.slWaitListIds(Set.of(a.id(), b.id()));
        verifyDisplayed(a, "0");
        verifyDisplayed(b, "0");
        page.slChoose("مندوب", data.agent().name());
        page.slWaitListIds(Set.of(a.id()));
        verifyDisplayed(a, "0");
    }

    protected void paymentStatusesMatchOwnedAmounts() {
        var unpaid = seed(1);
        String fullAmount = data.read(unpaid).get("net").toString();
        var paid = new SalesSeedInvoices(data).forList(2, "Sales", seedDate, "1", fullAmount);
        var partial = new SalesSeedInvoices(data).forList(3, "Sales", seedDate, "1", "40");
        var unpaidStored = data.read(unpaid);
        var paidStored = data.read(paid);
        var partialStored = data.read(partial);
        io.qameta.allure.Allure.addAttachment(
                "Owned payment status fixtures",
                "application/json",
                new org.json.JSONObject(
                                SalesTestData.fields(
                                        "unpaid",
                                        unpaidStored,
                                        "paid",
                                        paidStored,
                                        "partial",
                                        partialStored))
                        .toString(),
                ".json");
        TestSupport.DecimalAmountAssertions.amount(unpaidStored.get("paid"), "0");
        TestSupport.DecimalAmountAssertions.amount(
                paidStored.get("paid"), paidStored.get("net").toString());
        Assert.assertTrue(
                number(partialStored.get("paid")).signum() > 0
                        && number(partialStored.get("paid"))
                                        .compareTo(number(partialStored.get("net")))
                                < 0,
                "Partial-payment fixture must actually be partially paid");
        page.slListScope(data.customer().name());
        var all = Set.of(unpaid.id(), paid.id(), partial.id());
        page.slWaitListIds(all);
        page.slListRadio("status", "2");
        page.slWaitListIds(Set.of(paid.id()));
        verifyDisplayed(paid, fullAmount);
        page.slListRadio("status", "0");
        page.slWaitListIds(Set.of(unpaid.id()));
        verifyDisplayed(unpaid, "0");
        page.slListRadio("status", "1");
        page.slWaitListIds(Set.of(partial.id()));
        verifyDisplayed(partial, "40");
        page.slListRadio("status", "");
        page.slWaitListIds(all);
        verifyDisplayed(unpaid, "0");
        verifyDisplayed(partial, "40");
        verifyDisplayed(paid, fullAmount);
    }

    protected void documentTypeFilterSeparatesOwnedSalesDocuments() {
        var invoice = seed(1);
        var order = new SalesSeedInvoices(data).forList(2, "SalesOrder", seedDate, "1", "0");
        page.slListScope(data.customer().name());
        var all = Set.of(invoice.id(), order.id());
        page.slWaitListIds(all);
        page.slListRadio("type", "salesOrder");
        page.slWaitListIds(Set.of(order.id()));
        verifyDisplayed(order, "0");
        page.slListRadio("type", "sales");
        page.slWaitListIds(Set.of(invoice.id()));
        verifyDisplayed(invoice, "0");
        page.slListRadio("type", "");
        page.slWaitListIds(all);
    }

    protected void singleDayDateRangeKeepsOwnDocuments() {
        var a = seed(1);
        page.slListScope(data.customer().name());
        page.slWaitListIds(Set.of(a.id()));
        verifyDisplayed(a, "0");
        var list = new InvoicListPage(driver);
        list.setInvoiceTextFilter("من تاريخ", seedDate);
        list.setInvoiceTextFilter("الي تاريخ", seedDate);
        page.slWaitListIds(Set.of(a.id()));
        verifyDisplayed(a, "0");
    }

    protected void dateRangeWithoutOwnRecordsClearsStaleRows() {
        var a = seed(1);
        page.slListScope(data.customer().name());
        page.slWaitListIds(Set.of(a.id()));
        String previous = java.time.LocalDate.parse(seedDate).minusDays(1).toString();
        var list = new InvoicListPage(driver);
        list.setInvoiceTextFilter("من تاريخ", previous);
        list.setInvoiceTextFilter("الي تاريخ", previous);
        page.slWaitListIds(Set.of());
    }

    protected void export(String format) {
        var a = seed(1);
        page.slListScope(data.customer().name());
        page.slWaitListIds(Set.of(a.id()));
        SalesExportAssertions.assertExportDownloaded(driver, () -> page.slExport(format), format);
    }

    protected void verifyDisplayed(SalesTestData.Record record, String paid) {
        var policy =
                Plugin_ERP.BranchProfiles.BranchProfileReader.capture(
                                driver, java.time.Duration.ofSeconds(30))
                        .taxPolicy();
        var expectedNet =
                new TestSupport.SalesTaxProfile(
                                policy.code(), List.of(new java.math.BigDecimal("15")))
                        .net("100", true);
        var displayed =
                Plugin_ERP.Util.DisplayedTableRow.findByCode(
                        driver, data.read(record).get("code").toString());
        TestSupport.DisplayedRowAssertions.text(displayed, data.customer().name(), "المتعامل");
        TestSupport.DisplayedRowAssertions.text(displayed, seedDate, "تاريخ الحركة");
        TestSupport.DisplayedRowAssertions.amount(displayed, expectedNet, "الصافي", "الصافى");
        TestSupport.DisplayedRowAssertions.amount(displayed, paid, "المدفوع");
        TestSupport.DisplayedRowAssertions.amount(
                displayed,
                new java.math.BigDecimal(expectedNet)
                        .subtract(new java.math.BigDecimal(paid))
                        .toPlainString(),
                "الباقي",
                "المتبقي");
    }

    protected Set<Object> ids() {
        Set<Object> ids = new HashSet<>();
        for (var row : page.slListRows())
            Assert.assertTrue(ids.add(row.get("id")), "Repeated document on the same page");
        return ids;
    }

    protected SalesTestData.Record seed(int index) {
        if (seedDate == null) seedDate = page.slListFixtureDate();
        return new SalesSeedInvoices(data).forList(index, "Sales", seedDate, "1", "0");
    }
}
