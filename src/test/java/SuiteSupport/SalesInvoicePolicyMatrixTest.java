/* شرح الملف: يراجع أن ملف الفواتير يمر على ست تركيبات صحيحة، ويمنع الانتقال عند فشل التنظيف، ولا يضم المشتريات أو يغيّر التشغيل القديم. */
package SuiteSupport;

import Plugin_ERP.BranchProfiles.*;
import Plugin_ERP.BranchProfiles.BranchPolicies.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;
import org.testng.*;
import org.testng.annotations.Test;
import org.testng.xml.*;

public final class SalesInvoicePolicyMatrixTest {
    private static final List<String> EVENTS = new ArrayList<>();

    public static final class VisibleCase {
        @Test
        public void invoice() {
            EVENTS.add("case");
        }
    }

    private static BusinessRunDialog.Selection selection() {
        return new BusinessRunDialog.Selection(
                new BusinessRunRequest(
                        ActivityType.RESTAURANT,
                        DiscountLevel.TRANSACTION,
                        TaxPolicy.NET_BASED,
                        StocktakingMethod.PERIODIC,
                        false),
                "XML:" + XmlSuiteCatalog.SALES_POLICY_REVIEW,
                "LocalHeadless",
                new BusinessRunTarget(
                        "Cloud", "Probe", "https://probe.example", "user", "secret".toCharArray()),
                1);
    }

    private static final class Probe extends XmlReviewSuiteListener {
        final Path project;
        final boolean fail;

        Probe(Path project, boolean fail) {
            this.project = project;
            this.fail = fail;
        }

        @Override
        void acquire(Path path) {}

        @Override
        BusinessRunDialog.Selection selection() {
            return SalesInvoicePolicyMatrixTest.selection();
        }

        @Override
        Path output(Path path) {
            return project.resolve("output");
        }

        @Override
        List<XmlSuite> plan(Path path, BusinessRunDialog.Selection choice, Path output)
                throws Exception {
            return super.plan(project, choice, output);
        }

        @Override
        BusinessRunListener preparer(BusinessRunDialog.Selection choice, XmlSuite suite) {
            return new BusinessRunListener() {
                @Override
                public void alter(List<XmlSuite> suites) {
                    EVENTS.add(
                            "prepare:"
                                    + choice.business().tax()
                                    + "/"
                                    + choice.business().discount());
                }

                @Override
                public void onExecutionFinish() {
                    EVENTS.add("cleanup");
                    if (fail) throw new IllegalStateException("cleanup unavailable");
                }
            };
        }
    }

    private Path project() throws Exception {
        Path root = Files.createTempDirectory("sales-policy-matrix-");
        Path resources = Files.createDirectories(root.resolve("src/test/resources"));
        Files.createDirectories(resources.resolve(XmlSuiteCatalog.SALES_POLICY_REVIEW).getParent());
        Files.writeString(
                resources.resolve(XmlSuiteCatalog.SALES_POLICY_REVIEW),
                "<!DOCTYPE suite SYSTEM \"https://testng.org/testng-1.0.dtd\">"
                        + "<suite name='Visible invoice'><test name='Review'><classes><class name='SuiteSupport.SalesInvoicePolicyMatrixTest$VisibleCase'/></classes></test></suite>");
        return root;
    }

    @Test
    public void newReviewHasSixUniqueCombinationsAndOldReviewKeepsThree() {
        var combinations =
                XmlReviewPolicies.combinations(
                        "XML:" + XmlSuiteCatalog.SALES_POLICY_REVIEW,
                        TaxPolicy.ITEM_BASED,
                        DiscountLevel.ITEMS);
        Assert.assertEquals(combinations.size(), 6);
        Assert.assertEquals(new HashSet<>(combinations).size(), 6);
        Assert.assertEquals(
                combinations.stream().map(XmlReviewPolicies.Combination::tax).distinct().count(),
                3L);
        Assert.assertEquals(
                combinations.stream()
                        .map(XmlReviewPolicies.Combination::discount)
                        .distinct()
                        .count(),
                2L);
        Assert.assertEquals(
                XmlReviewPolicies.combinations(
                                "XML:" + XmlSuiteCatalog.INVOICE_REVIEW,
                                TaxPolicy.ITEM_BASED,
                                DiscountLevel.ITEMS)
                        .size(),
                3);
        Assert.assertEquals(
                XmlReviewPolicies.combinations("Smoke", TaxPolicy.ITEM_BASED, DiscountLevel.ITEMS),
                List.of(
                        new XmlReviewPolicies.Combination(
                                TaxPolicy.ITEM_BASED, DiscountLevel.ITEMS)));
    }

    @Test
    public void allSixRoundsPrepareExecuteAndCleanBeforeTheNextRound() throws Exception {
        EVENTS.clear();
        var engine = BusinessStabilityChild.engine();
        engine.setUseDefaultListeners(false);
        var root = project();
        var probe = new Probe(root, false);
        engine.addListener(probe);
        engine.run();
        Assert.assertTrue(probe.allRoundsCleaned());
        Assert.assertEquals(engine.getStatus(), 0);
        Assert.assertEquals(EVENTS.size(), 18);
        for (int index = 0; index < 6; index++) {
            Assert.assertTrue(EVENTS.get(index * 3).startsWith("prepare:"));
            Assert.assertEquals(EVENTS.get(index * 3 + 1), "case");
            Assert.assertEquals(EVENTS.get(index * 3 + 2), "cleanup");
        }
        Assert.assertEquals(
                EVENTS.stream().filter(e -> e.startsWith("prepare:")).distinct().count(), 6L);
        Assert.assertTrue(Files.isDirectory(root.resolve("output/NET_BASED/TRANSACTION")));
        Assert.assertTrue(Files.isDirectory(root.resolve("output/PRICE_INCLUDED/ITEMS")));
    }

    @Test
    public void allureKeepsTheSixCombinationsAsDifferentCasesRatherThanRetries() throws Exception {
        EVENTS.clear();
        var results = new ArrayList<io.qameta.allure.model.TestResult>();
        var writer =
                new io.qameta.allure.AllureResultsWriter() {
                    public void write(io.qameta.allure.model.TestResult result) {
                        results.add(result);
                    }

                    public void write(io.qameta.allure.model.TestResultContainer container) {}

                    public void write(String source, java.io.InputStream stream) {
                        try {
                            stream.close();
                        } catch (java.io.IOException failure) {
                            throw new IllegalStateException(failure);
                        }
                    }
                };
        var engine = BusinessStabilityChild.engine();
        engine.setUseDefaultListeners(false);
        engine.addListener(
                new io.qameta.allure.testng.AllureTestNg(
                        new io.qameta.allure.AllureLifecycle(writer)));
        engine.addListener(new Probe(project(), false));
        engine.run();
        Assert.assertEquals(results.size(), 6);
        Assert.assertEquals(
                results.stream()
                        .map(io.qameta.allure.model.TestResult::getHistoryId)
                        .distinct()
                        .count(),
                6L);
        Assert.assertTrue(
                results.stream()
                        .allMatch(
                                r ->
                                        r.getParameters().stream()
                                                .anyMatch(
                                                        p ->
                                                                p.getName()
                                                                        .equals(
                                                                                "reviewDiscountLevel"))));
    }

    @Test
    public void aCleanupFailureStopsTheOtherFiveRounds() throws Exception {
        EVENTS.clear();
        var engine = BusinessStabilityChild.engine();
        engine.setUseDefaultListeners(false);
        var probe = new Probe(project(), true);
        engine.addListener(probe);
        try {
            engine.run();
        } catch (IllegalStateException expected) {
            Assert.assertTrue(expected.getMessage().contains("blocked"));
        }
        Assert.assertEquals(EVENTS.stream().filter(e -> e.startsWith("prepare:")).count(), 1L);
        Assert.assertEquals(Collections.frequency(EVENTS, "case"), 1);
        Assert.assertEquals(Collections.frequency(EVENTS, "cleanup"), 1);
        Assert.assertFalse(probe.allRoundsCleaned());
    }

    @Test
    public void reviewContainsOnlyTheThreeSalesScreensAndPreservesMethodFilter() throws Exception {
        var suites =
                new org.testng.xml.internal.Parser(
                                "src/test/resources/" + XmlSuiteCatalog.SALES_POLICY_REVIEW)
                        .parseToList();
        var classes = suites.getFirst().getTests().getFirst().getXmlClasses();
        Assert.assertEquals(
                classes.stream()
                        .map(XmlClass::getName)
                        .collect(java.util.stream.Collectors.toSet()),
                Set.of(
                        "SuiteSupport.BusinessProfileVerificationTest",
                        "Invoice.SalesInvoiceTaxReviewTest",
                        "Invoice.SelectedBranchSalesPolicyTest",
                        "SpecialSalesTest.PosInvoiceTaxReviewTest",
                        "SpecialSalesTest.RestaurantInvoiceTaxReviewTest"));
        Assert.assertEquals(
                classes.stream()
                        .filter(c -> c.getName().equals("Invoice.SelectedBranchSalesPolicyTest"))
                        .findFirst()
                        .orElseThrow()
                        .getIncludedMethods()
                        .getFirst()
                        .getName(),
                "selectedDiscountLevelReducesTaxableBaseBeforeVat");
        var entry =
                new org.testng.xml.internal.Parser(
                                "src/test/resources/" + XmlSuiteCatalog.SALES_POLICY_MATRIX)
                        .parseToList()
                        .getFirst();
        Assert.assertEquals(
                entry.getListeners(), List.of(SalesInvoicePolicyMatrixListener.class.getName()));
        Assert.assertTrue(entry.getTests().isEmpty());
        var catalog = XmlSuiteCatalog.loadInternal(Path.of(""));
        Assert.assertTrue(
                catalog.stream()
                        .anyMatch(e -> e.path().equals(XmlSuiteCatalog.SALES_POLICY_REVIEW)));
        Assert.assertFalse(
                catalog.stream()
                        .anyMatch(e -> e.path().equals(XmlSuiteCatalog.SALES_POLICY_MATRIX)));
    }

    @Test
    public void matrixChoiceLocksDimensionsAndRejectsTheSinglePolicyLauncher() throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    var activity = new JComboBox<>(new String[] {"عام", "مطاعم"});
                    var discount = new JComboBox<>(new String[] {"حركة", "أصناف"});
                    var tax = new JComboBox<>(new String[] {"صافى", "أصناف", "شامل"});
                    InvoiceReviewChoice.configure(
                            XmlSuiteCatalog.SALES_POLICY_REVIEW, activity, discount, tax);
                    Assert.assertEquals(activity.getSelectedIndex(), 1);
                    Assert.assertFalse(activity.isEnabled());
                    Assert.assertFalse(discount.isEnabled());
                    Assert.assertFalse(tax.isEnabled());
                    InvoiceReviewChoice.configure("another.xml", activity, discount, tax);
                    Assert.assertTrue(activity.isEnabled());
                    Assert.assertTrue(discount.isEnabled());
                    Assert.assertTrue(tax.isEnabled());
                    activity.setSelectedIndex(0);
                    var catalog = XmlSuiteCatalog.loadInternal(Path.of(""));
                    var picker =
                            new XmlSuitePicker(
                                    catalog,
                                    () ->
                                            activity.getSelectedIndex() == 1
                                                    ? "Restaurant"
                                                    : "Public");
                    picker.setSelectedItem(
                            catalog.stream()
                                    .filter(
                                            e ->
                                                    e.path()
                                                            .equals(
                                                                    XmlSuiteCatalog
                                                                            .SALES_POLICY_REVIEW))
                                    .findFirst()
                                    .orElseThrow());
                    picker.addActionListener(
                            event -> {
                                if (picker.getSelectedItem() instanceof XmlSuiteCatalog.Entry entry)
                                    InvoiceReviewChoice.configure(
                                            entry.path(), activity, discount, tax);
                            });
                    activity.addActionListener(event -> picker.refresh());
                    picker.lockSelection();
                    Assert.assertEquals(
                            picker.selectedPaths(), XmlSuiteCatalog.SALES_POLICY_REVIEW);
                    Assert.assertEquals(activity.getSelectedIndex(), 1);
                    Assert.assertFalse(activity.isEnabled());
                });
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        InvoiceReviewChoice.validate(
                                false,
                                "XML:" + XmlSuiteCatalog.SALES_POLICY_REVIEW,
                                ActivityType.RESTAURANT));
        Assert.expectThrows(
                IllegalArgumentException.class,
                () ->
                        InvoiceReviewChoice.validate(
                                true,
                                "XML:" + XmlSuiteCatalog.SALES_POLICY_REVIEW,
                                ActivityType.PUBLIC));
        var selected = selection();
        try {
            Assert.expectThrows(
                    IllegalArgumentException.class,
                    () ->
                            BusinessRunSuites.plan(
                                    Path.of(""),
                                    selected.business(),
                                    selected.level(),
                                    Files.createTempDirectory("wrong-invoice-launch-")));
        } finally {
            selected.target().clearSecrets();
        }
    }
}
