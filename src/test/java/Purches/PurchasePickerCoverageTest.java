package Purches;

import Plugin_ERP.System_Modules.Login.purches.PurchaseReviewControls;
import io.qameta.allure.Allure;
import io.qameta.allure.Story;
import java.util.*;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/** Completes owned picker cases whose controls were recorded by the purchase UI scan. */
public final class PurchasePickerCoverageTest extends PurchaseFormActions {
    protected PurchaseDocumentKind kind() {
        return PurchaseDocumentKind.INVOICE;
    }

    private PurchaseReviewControls controls;

    @BeforeMethod(alwaysRun = true)
    public void bindControls() {
        controls = new PurchaseReviewControls(driver, page);
    }

    @Test
    @Story("ERP-1697 — تصفية نافذة الأصناف بالتصنيف وتعارض الاسم")
    public void pickerCategoryAndConflict() {
        var firstCategory =
                data.fixture(
                        "category-a",
                        "ItemCategories",
                        PurchaseTestData.fields(
                                "isMain", false, "parentCategoryId", data.mainCategory().id()));
        var otherCategory =
                data.fixture(
                        "category-b",
                        "ItemCategories",
                        PurchaseTestData.fields(
                                "isMain", false, "parentCategoryId", data.mainCategory().id()));
        item = categorizedItem("item-a", firstCategory);
        allowedItems.add(item.id());
        var other = categorizedItem("item-b", otherCategory);
        prepare("Credit");
        item = categorizedItem("item-a", firstCategory);
        allowedItems.add(item.id());
        controls.dialog("إضافة أصناف");
        controls.pickerBarcode(item.values().get("mainUnitBarcode").toString(), item.name());
        page.puClosePicker();
        page.puPickerSearch("arabicName", other.name(), other.name());
        controls.pickerOnly(other.name());
        page.puClosePicker();
        page.puPickerCategory(firstCategory.name(), item.name());
        Assert.assertTrue(page.puPickerRows().stream().noneMatch(row -> row.contains(other.name())));
        page.puType(
                org.openqa.selenium.By.cssSelector(".modal.show input[label-text='arabicName']"),
                other.name());
        Assert.assertTrue(
                page.puPickerRows().stream()
                        .noneMatch(
                                row ->
                                        row.contains(item.name())
                                                || row.contains(other.name())));
        page.puClosePicker();
        Assert.assertEquals(page.puLineCount(item.name()), 0);
        Assert.assertTrue(page.puSaves().isEmpty());
    }

    @Test
    @Story("ERP-1698 — حصر العرض في الأصناف المختارة بعد إلغاء أحدها")
    public void pickerSelectedViewUnselectsOne() {
        var second = ownItem(2);
        var third = ownItem(3);
        prepare("Credit");
        controls.dialog("إضافة أصناف");
        controls.pickerSelect(item.name());
        controls.pickerSelect(third.name());
        controls.label("عرض الأصناف المختارة");
        awaitSelected(item.name(), third.name());
        Assert.assertTrue(page.puPickerRows().stream().noneMatch(row -> row.contains(second.name())));
        controls.pickerUnselect(item.name());
        awaitSelected(third.name());
        Assert.assertTrue(page.puPickerRows().stream().noneMatch(row -> row.contains(item.name())));
        Assert.assertTrue(page.puPickerRows().stream().noneMatch(row -> row.contains(second.name())));
        controls.close("إغلاق");
        Assert.assertTrue(page.puSaves().isEmpty());
    }

    @Test
    @Story("ERP-1699 — سلامة الاختيار عبر البحث والصفحات قبل الاعتماد")
    public void pickerSelectionAcrossPages() {
        var owned = new ArrayList<PurchaseTestData.Record>();
        owned.add(item = ownItem(1));
        prepare("Credit");
        controls.dialog("إضافة أصناف");
        var sizes = controls.pickerPageSizes();
        Allure.addAttachment("Picker page sizes", sizes.toString());
        String smallest =
                sizes.stream()
                        .filter(v -> v.matches("\\d+"))
                        .min(Comparator.comparingInt(Integer::parseInt))
                        .orElseThrow();
        controls.close("إغلاق");
        for (int i = 2; i <= Integer.parseInt(smallest) + 1; i++) owned.add(ownItem(i));
        controls.dialog("إضافة أصناف");
        controls.pickerPageSize(smallest);
        var firstPage = awaitOwnedPickerRows(owned, Integer.parseInt(smallest));
        Allure.addAttachment("ERP-1699 first page", firstPage.toString());
        String first =
                owned.stream()
                        .map(PurchaseTestData.Record::name)
                        .filter(name -> firstPage.stream().anyMatch(row -> row.contains(name)))
                        .findFirst()
                        .orElseThrow();
        controls.pickerSelectVisible(first);
        controls.pickerPage(2);
        var secondPage = awaitPickerPageWithout(first);
        Allure.addAttachment("ERP-1699 second page", secondPage.toString());
        String second =
                owned.stream()
                        .map(PurchaseTestData.Record::name)
                        .filter(name -> !name.equals(first))
                        .filter(name -> secondPage.stream().anyMatch(row -> row.contains(name)))
                        .findFirst()
                        .orElseThrow();
        controls.pickerSelectVisible(second);
        page.puType(
                org.openqa.selenium.By.cssSelector(".modal.show input[label-text='arabicName']"),
                first);
        page.puType(
                org.openqa.selenium.By.cssSelector(".modal.show input[label-text='arabicName']"), "");
        controls.label("عرض الأصناف المختارة");
        var selected = stablePickerRows();
        Allure.addAttachment("Selected after paging", selected.toString());
        controls.close("حفظ");
        var lines = (List<?>) page.puDocument().get("lines");
        var imported =
                lines.stream().map(v -> ((Map<?, ?>) v).get("itemId")).toList();
        Assert.assertEquals(imported.size(), new HashSet<>(imported).size());
        for (var record : owned) {
            boolean shown = selected.stream().anyMatch(row -> row.contains(record.name()));
            Assert.assertEquals(page.puLineCount(record.name()) == 1, shown, record.name());
        }
        Assert.assertTrue(page.puSaves().isEmpty());
        assertStock("0");
    }

    @Test
    @Story("ERP-1701 — مطابقة الوحدة والكمية والسعر المنقولة من النافذة")
    public void pickerTransfersChosenUnitQuantityAndPrice() {
        prepare("Credit");
        item = alternateUnitItem();
        allowedItems.add(item.id());
        controls.dialog("إضافة أصناف");
        controls.pickerSelect(item.name());
        controls.pickerUnit(item.name(), data.unit(2).name());
        controls.pickerQuantity(item.name(), "3");
        boolean pricedInPicker = controls.pickerPrice(item.name(), "20");
        Allure.addAttachment("Picker price editable", String.valueOf(pricedInPicker));
        controls.close("حفظ");
        controls.awaitLines(item.name());
        if (!pricedInPicker) page.puSetLine(item.name(), "سعر الشراء", "20");
        var line = firstLine(page.puDocument());
        Assert.assertEquals(line.get("itemId"), item.id());
        Assert.assertEquals(line.get("unitId"), data.unit(2).id());
        sameNumber(line.get("quantity"), "3");
        sameNumber(line.get("price"), "20");
        sameNumber(line.get("total"), "60");
        Assert.assertTrue(page.puSaves().isEmpty());
        assertStock("0");
    }

    private PurchaseTestData.Record categorizedItem(
            String key, PurchaseTestData.Record category) {
        var values = stockedValues();
        values.put("categoryId", category.id());
        return data.fixture(key, "Items", values);
    }

    private PurchaseTestData.Record alternateUnitItem() {
        var values = stockedValues();
        values.put(
                "subUnits",
                List.of(
                        PurchaseTestData.fields(
                                "unitId",
                                data.unit(2).id(),
                                "conversionRate",
                                10,
                                "barcode",
                                "ALT" + UUID.randomUUID().toString().replace("-", ""),
                                "salesPrice",
                                100,
                                "minSalesPrice",
                                50,
                                "maxSalesPrice",
                                200)));
        return data.fixture("item-alt-unit", "Items", values);
    }

    private Map<String, Object> stockedValues() {
        var values = data.itemValues();
        values.put(
                "stores",
                List.of(
                        PurchaseTestData.fields(
                                "storeId",
                                data.store(1).id(),
                                "itemPlace",
                                "QA",
                                "openingBalance",
                                1000,
                                "currentBalance",
                                1000,
                                "minimumLimit",
                                0,
                                "reorderLimit",
                                0,
                                "costPrice",
                                80,
                                "isActive",
                                true),
                        PurchaseTestData.fields(
                                "storeId",
                                data.store(2).id(),
                                "itemPlace",
                                "QA",
                                "openingBalance",
                                0,
                                "currentBalance",
                                0,
                                "minimumLimit",
                                0,
                                "reorderLimit",
                                0,
                                "costPrice",
                                80,
                                "isActive",
                                true)));
        return values;
    }

    private List<String> stablePickerRows() {
        return new org.openqa.selenium.support.ui.WebDriverWait(
                        driver, java.time.Duration.ofSeconds(12))
                .until(
                        d -> {
                            try {
                                var rows = page.puPickerRows();
                                return rows.isEmpty() ? null : rows;
                            } catch (org.openqa.selenium.StaleElementReferenceException stale) {
                                return null;
                            }
                        });
    }

    private List<String> awaitOwnedPickerRows(
            List<PurchaseTestData.Record> owned, int pageSize) {
        return new org.openqa.selenium.support.ui.WebDriverWait(
                        driver, java.time.Duration.ofSeconds(12))
                .until(
                        d -> {
                            try {
                                var rows = page.puPickerRows();
                                long visibleOwned =
                                        owned.stream()
                                                .map(PurchaseTestData.Record::name)
                                                .filter(
                                                        name ->
                                                                rows.stream()
                                                                        .anyMatch(
                                                                                row ->
                                                                                        row.contains(
                                                                                                name)))
                                                .count();
                                return rows.isEmpty()
                                                || rows.size() > pageSize
                                                || visibleOwned == 0
                                        ? null
                                        : rows;
                            } catch (org.openqa.selenium.StaleElementReferenceException stale) {
                                return null;
                            }
                        });
    }

    private List<String> awaitPickerPageWithout(String previousName) {
        return new org.openqa.selenium.support.ui.WebDriverWait(
                        driver, java.time.Duration.ofSeconds(12))
                .until(
                        d -> {
                            try {
                                var rows = page.puPickerRows();
                                return rows.isEmpty()
                                                || rows.stream()
                                                        .anyMatch(row -> row.contains(previousName))
                                        ? null
                                        : rows;
                            } catch (org.openqa.selenium.StaleElementReferenceException stale) {
                                return null;
                            }
                        });
    }

    private void awaitSelected(String... names) {
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(12))
                .until(
                        d -> {
                            var rows = page.puPickerRows();
                            return rows.size() == names.length
                                    && Arrays.stream(names)
                                            .allMatch(
                                                    name ->
                                                            rows.stream()
                                                                    .anyMatch(
                                                                            row ->
                                                                                    row.contains(
                                                                                            name)));
                        });
    }
}
