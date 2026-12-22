/* شرح الملف: تجهيز الخطوات المشتركة للحالات ثم تنظيف بياناتها، ضمن المخازن.
 */
package StoreTest;

import Plugin_ERP.System_Modules.Login.Coverage.ScreenPage;
import Plugin_ERP.Tests.LoginTest.BaseTest;
import TestSupport.BasicDataFixtures;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.*;

public abstract class AdjustmentCoverageScenario extends BaseTest {
    protected abstract String endpoint();

    protected abstract String route();

    protected abstract int stockDirection();

    protected abstract String title();

    private StoreTestData refs;
    private BasicDataFixtures documents;
    private ScreenPage page;
    private StoreTestData.Record item;
    private Map<String, Object> adjustment;
    private BigDecimal expected;
    private boolean closeAttempted;

    private boolean concreteReview;
    private String closedCode;
    private BigDecimal difference = new BigDecimal("1.25");

    @BeforeClass(alwaysRun = true)
    public void closeOwnedStocktakingThroughUi(org.testng.ITestContext context) {
        requirePreparedSession();
        concreteReview =
                "true".equals(context.getCurrentXmlTest().getParameter("concreteInventoryReview"));
        if (concreteReview) {
            TestSupport.ConcreteReviewScope.require(driver);
            difference = BigDecimal.valueOf(stockDirection() < 0 ? 2 : 3);
        }
        refs = new StoreTestData(driver);
        documents = new BasicDataFixtures(driver);
        page = new ScreenPage(driver);
        refs.beginScenario();
        documents.beginScenario();
        item = refs.inventoryItem(1);
        BigDecimal before = new BigDecimal(refs.balance(item, 1).toString());
        expected = before.add(difference.multiply(BigDecimal.valueOf(stockDirection())));
        String marker = documents.reserveName("Stocktakings", "close-for-" + endpoint());
        var draft = saveDraft(refs, documents, item, marker, expected);
        closedCode = documents.read(draft).get("code").toString();
        var draftPage = new Plugin_ERP.System_Modules.Login.StoreModel.StocktakingDraftPage(driver);
        draftPage.openCloseDialog(closedCode);
        closeAttempted = true;
        draftPage.confirmClosing();
        new WebDriverWait(driver, Duration.ofSeconds(40))
                .until(d -> Boolean.TRUE.equals(documents.read(draft).get("isComplete")));
        refs.awaitOriginalSession();
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .until(
                        d ->
                                new BigDecimal(refs.balance(item, 1).toString()).compareTo(expected)
                                        == 0);
        adjustment =
                new WebDriverWait(driver, Duration.ofSeconds(30))
                        .withMessage("Generated adjustment for the owned stocktaking was not found")
                        .until(d -> findGeneratedAdjustment(endpoint(), marker));
        io.qameta.allure.Allure.addAttachment(
                "Closed stocktaking and generated adjustment",
                "application/json",
                new org.json.JSONObject(
                                BasicDataFixtures.fields(
                                        "stocktaking",
                                        documents.read(draft),
                                        "adjustment",
                                        adjustment))
                        .toString(),
                ".json");
    }

    private BasicDataFixtures.Record saveDraft(
            StoreTestData refs,
            BasicDataFixtures documents,
            StoreTestData.Record item,
            String marker,
            BigDecimal expected) {
        page.open("inventory/new", "انشاء محضر جديد");
        documents.installCapture();
        page.choose("المخزن", refs.store(1).name());
        page.notes(marker);
        page.addItem(item.name());
        page.tableLine(item.name(), "الرصيد الفعلي", expected.toPlainString());
        page.click("حفظ");
        page.visibleElement(By.cssSelector(".swal2-cancel"));
        page.confirm(true);
        var draft = documents.awaitSaved("Stocktakings", marker);
        var stored = documents.read(draft);
        Assert.assertEquals(stored.get("storeId"), refs.store(1).id());
        page.dismissSuccess();
        return draft;
    }

    // ERP-1785 reuses the closed count from ERP-1786. Only the second draft is disposable.
    private void verifyDraftBesideClosedCount() {
        var other = new StoreTestData(driver);
        var drafts = new BasicDataFixtures(driver);
        try {
            other.beginScenario();
            drafts.beginScenario();
            var second = other.inventoryItem(1);
            Assert.assertNotEquals(other.store(1).id(), refs.store(1).id());
            String marker = drafts.reserveName("Stocktakings", "review-draft");
            var draft =
                    saveDraft(
                            other,
                            drafts,
                            second,
                            marker,
                            new BigDecimal(other.balance(second, 1).toString())
                                    .subtract(BigDecimal.ONE));
            var saved = drafts.read(draft);
            Assert.assertEquals(saved.get("isComplete"), false);
            String code = saved.get("code").toString();
            Assert.assertNotEquals(code, closedCode);
            var list = new Plugin_ERP.System_Modules.Login.StoreModel.StocktakingDraftPage(driver);
            list.openDrafts();
            var closed = list.displayedDraft(closedCode);
            var pending = list.displayedDraft(code);
            TestSupport.DisplayedRowAssertions.text(closed, refs.store(1).name(), "المخزن");
            TestSupport.DisplayedRowAssertions.text(pending, other.store(1).name(), "المخزن");
            TestSupport.DisplayedRowAssertions.text(pending, "جديد", "الحالة");
            String status = TestSupport.DisplayedRowAssertions.column(closed, "الحالة");
            Assert.assertFalse(status.isBlank() || status.equals("جديد"));
            list.editDraft(draft.id());
            Assert.assertEquals(list.notesValue(), marker);
            list.openDrafts();
            for (var entry : Map.of(code, pending, closedCode, closed).entrySet()) {
                var row = list.displayedDraft(entry.getKey());
                for (String key : List.of("الكود", "المخزن", "الحالة"))
                    TestSupport.DisplayedRowAssertions.text(
                            row,
                            TestSupport.DisplayedRowAssertions.column(entry.getValue(), key),
                            key);
            }
        } finally {
            drafts.close();
            other.close();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> findGeneratedAdjustment(String target, String marker) {
        Object response =
                documents.query(
                        target + "?storeId=" + refs.store(1).id() + "&pageNumber=1&pageSize=500");
        if (!(response instanceof Map<?, ?> result)
                || !(result.get("pageData") instanceof List<?> rows))
            throw new AssertionError("Unexpected generated adjustment response");
        List<Map<String, Object>> matches = new ArrayList<>();
        for (Object value : rows) {
            if (!(value instanceof Map<?, ?> summary) || summary.get("id") == null) continue;
            // List projections may omit storeId; verify the detail rather than dropping the row.
            if (summary.get("storeArabicName") != null
                    && !refs.store(1).name().equals(summary.get("storeArabicName"))) continue;
            var detail =
                    documents.read(
                            new BasicDataFixtures.Record(
                                    target, summary.get("id"), marker, Map.of()));
            if (detail != null && refs.store(1).id().equals(detail.get("storeId")))
                matches.add(detail);
        }
        if (matches.size() > 1)
            throw new AssertionError(
                    "Multiple generated adjustments matched the fresh owned store");
        return matches.isEmpty() ? null : matches.getFirst();
    }

    private void openDetail() {
        page.open(route() + "/edit/" + adjustment.get("id"), title());
        new WebDriverWait(driver, Duration.ofSeconds(30))
                .withMessage("اسم الصنف المحفوظ لم يظهر في تفاصيل التسوية: " + item.name())
                .until(d -> page.bodyText().contains(item.name()));
    }

    @Test
    public void generatedFractionalAdjustmentMatchesOwnedItemAndStock() {
        // ERP-1786 and ERP-1787 retain the existing fractional scenario outside this suite.
        var lines = (List<?>) adjustment.get("lines");
        Assert.assertEquals(lines.size(), 1);
        var line = (Map<?, ?>) lines.getFirst();
        Assert.assertEquals(line.get("itemId"), item.id());
        Assert.assertEquals(
                new BigDecimal(line.get("quantity").toString()).abs().compareTo(difference), 0);
        openDetail();
        Assert.assertTrue(page.bodyText().contains(item.name()));
        Assert.assertEquals(
                new BigDecimal(refs.balance(item, 1).toString()).compareTo(expected), 0);
        if (concreteReview) {
            if (stockDirection() < 0) verifyDraftBesideClosedCount();
            else
                Assert.assertNull(
                        findGeneratedAdjustment("ShortageAdjustments", closedCode),
                        "Overflow also generated a shortage for this isolated store");
        }
    }

    @Test
    public void adjustmentScreenDoesNotOfferIndependentCreationOrDeletion() {
        page.open(route(), stockDirection() < 0 ? "تسوية العجز" : "تسوية الفائض");
        Assert.assertFalse(
                page.visible(
                        By.cssSelector(
                                "button[data-action-type='new'],button[data-action-type='delete']")));
        page.click(
                By.xpath(
                        "//tr[@data-pk="
                                + ScreenPage.literal(adjustment.get("id").toString())
                                + "]//button[.//*[local-name()='svg' and"
                                + " contains(@class,'feather-tv')]]"));
        new WebDriverWait(driver, Duration.ofSeconds(25))
                .until(
                        d ->
                                d.getCurrentUrl().contains(adjustment.get("id").toString())
                                        && page.bodyText().contains(item.name()));
        Assert.assertFalse(page.visible(By.cssSelector("button[data-action-type='save']")));
    }

    @Test
    public void reopeningAdjustmentDoesNotPostStockAgain() {
        openDetail();
        openDetail();
        Assert.assertTrue(page.bodyText().contains(item.name()));
        Assert.assertEquals(
                new BigDecimal(refs.balance(item, 1).toString()).compareTo(expected), 0);
    }

    @AfterClass(alwaysRun = true)
    public void retainClosedInventoryAuditOrCleanDraft() {
        if (closeAttempted) {
            // These documents represent posted inventory history and must not be deleted.
            try {
                documents.preserveAuditHistory("inventory-audit-documents");
            } finally {
                refs.preserveInventoryAuditHistory();
            }
        } else {
            if (documents != null) documents.close();
            if (refs != null) refs.close();
        }
    }
}
