/* شرح الملف: يثبت أن الريجريشن يجمع الحالات الوظيفية دون إسقاط أو تكرار، وأن اختيار الشاشة يحترم النشاط والبحث وبياناتها. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import org.json.*;
import org.testng.*;
import org.testng.annotations.Test;
import org.testng.xml.*;
import org.testng.xml.internal.Parser;

public final class SuiteOrganizationTest {
    private static final Path ROOT = Path.of("");

    @Test
    public void closedPeriodReviewSelectsOnlyTheSixManualCases() throws Exception {
        var rows =
                new JSONArray(
                        Files.readString(
                                ROOT.resolve("docs/testing/manual-closed-period-8653.json")));
        var expected = new TreeSet<String>();
        for (Object row : rows) expected.add(((JSONObject) row).getString("source"));
        Assert.assertEquals(rows.length(), 6);
        Assert.assertEquals(expected.size(), 6);
        Assert.assertEquals(
                selected("suites/modules/settings/reviews/closed-period-8653-testng.xml"),
                expected);
    }

    @Test
    public void incompatibleSingleMethodDoesNotReenableTheWholeClassAndXmlKeepsOmissionEvidence()
            throws Exception {
        var request =
                new BusinessRunRequest(
                        ActivityType.CAR_SHOWROOM,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.ITEM_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        var suite = new XmlSuite();
        var test = new XmlTest(suite);
        var type = new XmlClass("Invoice.CarShowroomSalesTest");
        type.setIncludedMethods(
                List.of(
                        new XmlInclude(
                                "ownedChassisSalesReportMatchesSerialColorDateInvoicePriceAndTotals")));
        test.setXmlClasses(List.of(type));
        var omitted = SuiteOrganization.apply(request, List.of(suite));
        Assert.assertFalse(SuiteOrganization.hasCases(List.of(suite)));
        Assert.assertEquals(omitted.size(), 1);
        Assert.assertEquals(omitted.getFirst().get("countsAsPassed"), false);
        var publicRequest =
                new BusinessRunRequest(
                        ActivityType.PUBLIC,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false);
        Path output = Files.createTempDirectory("xml-scope-proof-");
        BusinessRunSuites.plan(
                ROOT, publicRequest, "XML:suites/levels/regression-testng.xml", 1, output);
        var proof = new JSONObject(Files.readString(output.resolve("activity-applicability.json")));
        Assert.assertTrue(
                proof.getJSONArray("notApplicable").toList().stream()
                        .anyMatch(
                                o ->
                                        ((Map<?, ?>) o)
                                                .get("class")
                                                .equals("SpecialSalesTest.RestaurantInvoiceTest")));
    }

    private Set<String> selected(String path) throws Exception {
        var result = new TreeSet<String>();
        collect(
                new Parser(ROOT.resolve("src/test/resources").resolve(path).toString())
                        .parseToList(),
                result);
        return result;
    }

    private void collect(List<XmlSuite> suites, Set<String> result) {
        for (var suite : suites) {
            for (var test : suite.getTests())
                for (var type : test.getXmlClasses())
                    for (String method : BusinessLevelContracts.methods(type))
                        Assert.assertTrue(result.add(type.getName() + "#" + method));
            collect(suite.getChildSuites(), result);
        }
    }

    @Test
    public void concreteReviewKeepsExplicitCasesSeparateFromInheritedScenarios() throws Exception {
        var review =
                selected(
                        "additional/internal/reviews/business/concrete/concrete-manual-review-testng.xml");
        var regression = selected("regression-testng.xml");
        int direct = 0;
        int inherited = 0;
        for (Object item : SuiteOrganization.catalog(ROOT).getJSONArray("excluded")) {
            JSONObject entry = (JSONObject) item;
            String name = entry.getString("class");
            if (!name.endsWith("ReviewTest") || !name.contains(".Concrete")) continue;
            Class<?> type = Class.forName(name, false, getClass().getClassLoader());
            var actual = new TreeSet<String>();
            for (Method method : type.getMethods()) {
                Test test = method.getAnnotation(Test.class);
                if (test == null || !test.enabled()) continue;
                actual.add(method.getName());
                String key = name + "#" + method.getName();
                Assert.assertFalse(regression.contains(key), key);
                boolean declared = method.getDeclaringClass() == type;
                Assert.assertEquals(review.contains(key), declared, key);
                if (declared) direct++;
                else inherited++;
            }
            Assert.assertEquals(
                    actual,
                    new TreeSet<>(
                            entry.getJSONArray("methods").toList().stream()
                                    .map(Object::toString)
                                    .toList()),
                    name);
        }
        Assert.assertEquals(direct, 26);
        Assert.assertEquals(inherited, 23);
    }

    @Test
    public void regressionSelectsEveryEnabledFunctionalSourceMethodExceptDocumentedEntries()
            throws Exception {
        var config = SuiteOrganization.catalog(ROOT);
        var excluded = new HashSet<String>();
        config.getJSONArray("excluded")
                .forEach(o -> excluded.add(((JSONObject) o).getString("class")));
        var expected = new TreeSet<String>();
        Class<?> erp = Plugin_ERP.Tests.LoginTest.BaseTest.class;
        try (var files = Files.walk(ROOT.resolve("src/test/java"))) {
            for (var file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                var pkg =
                        java.util.regex.Pattern.compile("package\\s+([\\w.]+);")
                                .matcher(Files.readString(file));
                if (!pkg.find()) continue;
                String name =
                        pkg.group(1) + "." + file.getFileName().toString().replace(".java", "");
                Class<?> type = Class.forName(name, false, getClass().getClassLoader());
                if (Modifier.isAbstract(type.getModifiers()) || excluded.contains(name)) continue;
                if (!erp.isAssignableFrom(type)
                        && !name.equals("Plugin_ERP.Tests.LoginTest.LoginTest")) continue;
                for (var method : type.getMethods()) {
                    var test = method.getAnnotation(Test.class);
                    if (test != null && test.enabled()) expected.add(name + "#" + method.getName());
                }
            }
        }
        Assert.assertEquals(selected("regression-testng.xml"), expected);
        Assert.assertEquals(expected.size(), config.getInt("erpMethods"));
        Assert.assertTrue(expected.stream().noneMatch(c -> c.startsWith("HumanResourcesTest.")));
    }

    @Test
    public void everyScreenIsReachableFromRegressionOrIndependentHrAndModuleKeepsSharedMethods()
            throws Exception {
        var regression = selected("regression-testng.xml");
        for (var row : SuiteOrganization.entries(ROOT).values()) {
            String path = row.getString("path");
            if (path.startsWith("suites/levels/")) continue;
            // Read-only report checks are listed in Studio but are not functional regression.
            if (path.startsWith("suites/report-smoke/")
                    || path.equals("reports-regression-testng.xml")) {
                Assert.assertTrue(
                        selected(path).stream().allMatch(c -> c.startsWith("ReportSmoke.")), path);
                continue;
            }
            var picks = selected(path);
            // The customer app is deployed to Test only, so it stays out of the Cloud regression.
            if (path.endsWith("/customer-app-link-testng.xml")) continue;
            if (!path.startsWith("suites/hr/"))
                Assert.assertTrue(regression.containsAll(picks), path);
            else
                Assert.assertTrue(
                        picks.stream().allMatch(c -> c.startsWith("HumanResourcesTest.")));
        }
        var all = selected("suites/modules/basic-data/all-testng.xml");
        Assert.assertTrue(
                all.contains(
                        "Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterFilterValuesTest#bothOwnedRowsShowCorrectValuesInListsWithoutSearch"));
        Assert.assertTrue(
                all.contains(
                        "Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterFilterValuesTest#exactNameFilterReturnsOnlyOwnedRecordWithItsValues"));
    }

    @Test
    public void bankScreenSelectsCrudAndOnlyItsOwnSharedRowsAndCombinedModuleRemovesFilters()
            throws Exception {
        String bank = "suites/modules/basic-data/bank-testng.xml";
        var plan = new Parser("src/test/resources/" + bank).parseToList();
        Assert.assertEquals(
                plan.getFirst()
                        .getTests()
                        .getFirst()
                        .getParameter(
                                "screen.rows.Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterListValuesTest"),
                "BANK");
        var combined =
                XmlSuiteCatalog.plan(
                        ROOT,
                        bank + "|" + bank + "|suites/modules/basic-data/all-testng.xml",
                        1,
                        Files.createTempDirectory("screen-merge-"));
        var test = combined.getFirst().getTests().getFirst();
        Assert.assertEquals(
                test.getXmlClasses().size(),
                new HashSet<>(test.getXmlClasses().stream().map(XmlClass::getName).toList())
                        .size());
        Assert.assertNull(
                test.getParameter(
                        "screen.rows.Plugin_ERP.Tests.LoginTest.BasicDataTest.BasicMasterListValuesTest"));
    }

    @Test
    public void searchWorksInArabicAndEnglishAndSeparatesActivityAndAdvancedEntries() {
        var entries = XmlSuiteCatalog.load(ROOT);
        var info = SuiteOrganization.entries(ROOT);
        var bank =
                entries.stream()
                        .filter(e -> e.path().equals("suites/modules/basic-data/bank-testng.xml"))
                        .findFirst()
                        .orElseThrow();
        Assert.assertTrue(
                XmlSuitePicker.matches(bank, "البنوك", "كل الموديولات", "Public", false, info));
        Assert.assertTrue(
                XmlSuitePicker.matches(bank, "BANK", "كل الموديولات", "Public", false, info));
        var restaurant =
                entries.stream()
                        .filter(
                                e ->
                                        e.path()
                                                .equals(
                                                        "suites/business/restaurant/restaurant-invoice-testng.xml"))
                        .findFirst()
                        .orElseThrow();
        Assert.assertFalse(
                XmlSuitePicker.matches(restaurant, "", "كل الموديولات", "Public", false, info));
        Assert.assertTrue(
                XmlSuitePicker.matches(restaurant, "", "كل الموديولات", "Restaurant", false, info));
        var old =
                new XmlSuiteCatalog.Entry(
                        "additional/internal/reviews/modules/sales/invoice-tax-review-testng.xml",
                        "Internal compatibility input");
        Assert.assertFalse(
                XmlSuitePicker.matches(old, "", "كل الموديولات", "Restaurant", false, info));
        Assert.assertTrue(
                XmlSuitePicker.matches(old, "", "كل الموديولات", "Restaurant", true, info));
    }

    enum Row {
        BANK,
        PAYMENT
    }

    @Test
    public void pickerRendersLocallyAndKeepsTheSelectedScreen() throws Exception {
        javax.swing.SwingUtilities.invokeAndWait(
                () -> {
                    var entries = XmlSuiteCatalog.load(ROOT);
                    var picker = new XmlSuitePicker(entries, () -> "Public");
                    var bank =
                            entries.stream()
                                    .filter(
                                            e ->
                                                    e.path()
                                                            .equals(
                                                                    "suites/modules/basic-data/bank-testng.xml"))
                                    .findFirst()
                                    .orElseThrow();
                    picker.setSelectedItem(
                            entries.stream()
                                    .filter(e -> e.path().equals("suites/levels/smoke-testng.xml"))
                                    .findFirst()
                                    .orElseThrow());
                    var module = find(picker, javax.swing.JComboBox.class);
                    module.setSelectedItem("البيانات الأساسية");
                    var list = find(picker, javax.swing.JList.class);
                    for (int i = 0; i < list.getModel().getSize(); i++)
                        if (((XmlSuiteCatalog.Entry) list.getModel().getElementAt(i))
                                .path()
                                .equals(bank.path())) list.setSelectedIndex(i);
                    Assert.assertEquals(picker.selectedPaths(), bank.path());
                    picker.setSize(900, 520);
                    layout(picker);
                    var image =
                            new java.awt.image.BufferedImage(
                                    900, 520, java.awt.image.BufferedImage.TYPE_INT_RGB);
                    var graphics = image.createGraphics();
                    picker.paint(graphics);
                    graphics.dispose();
                    try {
                        javax.imageio.ImageIO.write(
                                image, "png", Path.of("target/suite-picker-preview.png").toFile());
                    } catch (java.io.IOException failure) {
                        throw new IllegalStateException(failure);
                    }
                });
    }

    private void layout(java.awt.Container parent) {
        parent.doLayout();
        for (var child : parent.getComponents())
            if (child instanceof java.awt.Container container) layout(container);
    }

    private <T extends java.awt.Component> T find(java.awt.Container parent, Class<T> type) {
        for (var child : parent.getComponents()) {
            if (type.isInstance(child)) return type.cast(child);
            if (child instanceof java.awt.Container container) {
                var found = find(container, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test
    public void sharedDataProviderReturnsOnlyRequestedScreenAndRejectsEmptyMatches() {
        var suite = new XmlSuite();
        var test = new XmlTest(suite);
        test.addParameter("screen.rows." + getClass().getName(), "BANK");
        var context =
                (ITestContext)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class[] {ITestContext.class},
                                (p, m, a) -> m.getName().equals("getCurrentXmlTest") ? test : null);
        var method =
                (ITestNGMethod)
                        Proxy.newProxyInstance(
                                getClass().getClassLoader(),
                                new Class[] {ITestNGMethod.class},
                                (p, m, a) ->
                                        m.getName().equals("getRealClass") ? getClass() : null);
        var rows =
                new ScreenDataRows()
                        .intercept(
                                List.of(new Object[] {Row.BANK}, new Object[] {Row.PAYMENT})
                                        .iterator(),
                                null,
                                method,
                                context);
        Assert.assertEquals(rows.next()[0], Row.BANK);
        Assert.assertFalse(rows.hasNext());
        Assert.expectThrows(
                TestNGException.class,
                () ->
                        new ScreenDataRows()
                                .intercept(
                                        Collections.singletonList(new Object[] {Row.PAYMENT})
                                                .iterator(),
                                        null,
                                        method,
                                        context));
    }

    @Test
    public void everyActivityTaxDiscountAndStockCombinationPreservesItsApplicableRegressionCases()
            throws Exception {
        for (var activity : ActivityType.values())
            for (var tax : TaxPolicy.values())
                for (var discount : DiscountLevel.values())
                    for (var stock : StocktakingMethod.values())
                        for (boolean additional :
                                activity == ActivityType.RESTAURANT
                                        ? List.of(false, true)
                                        : List.of(false)) {
                            var request =
                                    new BusinessRunRequest(
                                            activity, discount, tax, stock, additional);
                            var suites =
                                    new Parser("src/test/resources/regression-testng.xml")
                                            .parseToList();
                            SuiteOrganization.apply(request, suites);
                            var rules = SuiteOrganization.catalog(ROOT).getJSONObject("rules");
                            var names =
                                    suites.getFirst().getTests().getFirst().getXmlClasses().stream()
                                            .map(XmlClass::getName)
                                            .toList();
                            for (String cls : rules.keySet())
                                if (!cls.startsWith("HumanResourcesTest."))
                                    Assert.assertEquals(
                                            names.contains(cls),
                                            SuiteOrganization.applicable(
                                                    rules.getJSONObject(cls), request),
                                            activity + "/" + tax + "/" + discount + "/" + stock
                                                    + "/" + cls);
                        }
    }
}
