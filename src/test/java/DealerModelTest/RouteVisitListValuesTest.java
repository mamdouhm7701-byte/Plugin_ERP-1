/* شرح الملف: ثلاث عشرة حالة منفصلة لبيانات خط السير وزياراته وبحث العنوان وفلاتر العميل والمندوب والمنطقة والحالة. يجهز خطين مستقلين لكل منهما زيارتين في يومين متتاليين، ويطابق بيانات الخط والزيارة ويستبعد خط المقارنة، ثم ينظف الزيارات وبياناتها في نهاية المجموعة. */
package DealerModelTest;

import Plugin_ERP.System_Modules.Login.DealerModel.RouteVisitListPage;
import Plugin_ERP.Util.DocumentDates;

import TestSupport.DisplayedRowAssertions;

import io.qameta.allure.Allure;

import org.testng.Assert;
import org.testng.annotations.*;

import java.time.LocalDate;
import java.util.*;

public final class RouteVisitListValuesTest extends RouteVisitScenario {
    private RoutePlan source, control;

    private void sources() {
        if (source == null) {
            source = createRoute("LIST-FIRST", "2", "2");
            data().beginScenario();
            control = createRoute("LIST-CONTROL", "2", "2");
            Assert.assertNotEquals(source.agent().id(), control.agent().id());
            Assert.assertNotEquals(source.area().id(), control.area().id());
        }
    }

    private RouteVisitListPage list() {
        sources();
        var page = new RouteVisitListPage(driver);
        page.openList();
        page.waitForTitles(Set.of(source.title(), control.title()));
        return page;
    }

    private void verify(RouteVisitListPage page, RoutePlan plan) {
        var row = page.summary(plan.title(), plan.start(), plan.start().plusDays(1));
        DisplayedRowAssertions.text(row, plan.title(), "مسمى خط السير");
        Assert.assertEquals(plan.start(), LocalDate.now(), "تاريخ البداية المدخل هو اليوم");
        Assert.assertEquals(
                DocumentDates.parse(DisplayedRowAssertions.column(row, "تاريخ البداية")),
                plan.start());
        Assert.assertEquals(
                DocumentDates.parse(DisplayedRowAssertions.column(row, "تاريخ الانتهاء")),
                plan.start().plusDays(1));
        Allure.addAttachment(
                "صف خط السير الظاهر",
                "application/json",
                new org.json.JSONObject(row).toString(),
                ".json");
    }

    @Test
    public void groupedRouteShowsItsOwnTitleAndBothVisitDates() {
        var page = list();
        verify(page, source);
        verify(page, control);
    }

    @Test
    public void expandedVisitsShowExactCustomerStatusCodesAndEnteredDates() {
        var page = list();
        verify(page, source);
        var rows = page.visits(source.title());
        Assert.assertEquals(
                rows.size(),
                2,
                "زيارتان كما أدخلنا، مع عرض الشهر حتى لا تختفي زيارة بسبب حدود الأسبوع");
        var stored = data().ownedRouteVisits(source.title());
        Assert.assertEquals(stored.size(), 2, "زيارتا خط التجربة محفوظتان");
        var expectedCodes = new HashSet<String>();
        var dates = new HashSet<LocalDate>();
        for (var value : stored) {
            Assert.assertEquals(value.get("agentId"), source.agent().id());
            var visit = (Map<?, ?>) value.get("visit");
            Assert.assertEquals(visit.get("title"), source.title());
            Assert.assertEquals(visit.get("statusId"), source.status().id());
            Assert.assertEquals(visit.get("areaId"), source.area().id());
            var customers = (List<?>) visit.get("customer");
            Assert.assertEquals(customers.size(), 1);
            Assert.assertEquals(
                    ((Map<?, ?>) customers.getFirst()).get("customerId"), source.customer().id());
            expectedCodes.add(visit.get("code").toString());
        }
        Assert.assertEquals(expectedCodes.size(), 2);
        for (var row : rows) {
            DisplayedRowAssertions.text(row, source.customer().name(), "العميل");
            DisplayedRowAssertions.text(row, source.status().name(), "الحالة");
            DisplayedRowAssertions.text(
                    row, source.agent().name() + " - " + source.customer().name(), "مسمى خط السير");
            var date = DocumentDates.parse(DisplayedRowAssertions.column(row, "تاريخ البداية"));
            Assert.assertEquals(
                    DocumentDates.parse(DisplayedRowAssertions.column(row, "تاريخ الانتهاء")),
                    date);
            dates.add(date);
            Assert.assertTrue(
                    expectedCodes.remove(DisplayedRowAssertions.column(row, "الكود")),
                    "كود الزيارة الظاهر يطابق إحدى زيارتي خط التجربة دون تكرار");
            Allure.addAttachment(
                    "صف زيارة خط السير الظاهر",
                    "application/json",
                    new org.json.JSONObject(row).toString(),
                    ".json");
        }
        Assert.assertTrue(expectedCodes.isEmpty());
        Assert.assertEquals(dates, Set.of(source.start(), source.start().plusDays(1)));
    }

    @Test
    public void matchingTitleShowsOnlyTheRequestedRouteWithCorrectDates() {
        var page = list();
        page.searchTitle(source.title());
        page.waitForTitles(Set.of(source.title()));
        verify(page, source);
    }

    @Test
    public void missingTitleClearsThePreviouslyDisplayedRoute() {
        var page = list();
        page.searchTitle(source.title());
        page.waitForTitles(Set.of(source.title()));
        page.searchTitle("QA-MISSING-" + UUID.randomUUID());
        page.waitForTitles(Set.of());
    }

    @Test
    public void clearingTitleRestoresBothOwnedRoutes() {
        var page = list();
        page.searchTitle("QA-MISSING-" + UUID.randomUUID());
        page.waitForTitles(Set.of());
        page.searchTitle("");
        page.waitForTitles(Set.of(source.title(), control.title()));
        verify(page, source);
        verify(page, control);
    }

    @DataProvider
    public Object[][] filters() {
        return new Object[][] {{"مندوب"}, {"العميل"}, {"المناطق"}, {"الحالة"}};
    }

    @Test(dataProvider = "filters")
    public void matchingReferenceFilterKeepsOnlyItsOwnedRoute(String label) {
        var page = list();
        String name =
                switch (label) {
                    case "مندوب" -> source.agent().name();
                    case "العميل" -> source.customer().name();
                    case "المناطق" -> source.area().name();
                    case "الحالة" -> source.status().name();
                    default -> throw new IllegalArgumentException(label);
                };
        page.filter(label, name);
        page.waitForTitles(Set.of(source.title()));
        verify(page, source);
    }

    @Test
    public void differentAgentExcludesThePreviouslyMatchedRoute() {
        var page = list();
        page.filter("مندوب", source.agent().name());
        page.waitForTitles(Set.of(source.title()));
        page.filter("مندوب", control.agent().name());
        page.waitForTitles(Set.of(control.title()));
        verify(page, control);
    }

    @DataProvider
    public Object[][] conflictingFilters() {
        return new Object[][] {{"مندوب"}, {"المناطق"}, {"الحالة"}};
    }

    @Test(dataProvider = "conflictingFilters")
    public void conflictingCustomerAndReferenceFiltersExcludeBothRoutes(String label) {
        var page = list();
        page.filter("العميل", source.customer().name());
        page.waitForTitles(Set.of(source.title()));
        String conflicting =
                switch (label) {
                    case "مندوب" -> control.agent().name();
                    case "المناطق" -> control.area().name();
                    case "الحالة" -> control.status().name();
                    default -> throw new IllegalArgumentException(label);
                };
        page.filter(label, conflicting);
        page.waitForTitles(Set.of());
    }
}
