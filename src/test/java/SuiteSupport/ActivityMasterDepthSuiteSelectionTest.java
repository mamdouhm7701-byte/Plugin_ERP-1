/* شرح الملف: يثبت أن إضافة وتعديل وحذف البيانات الخاصة بالأنشطة حالات مستقلة، ويقصر ملفاتها على الشاشات المحددة دون إضافتها للحزم السريعة. */
package SuiteSupport;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

import java.util.*;

public final class ActivityMasterDepthSuiteSelectionTest {
    @Test
    public void focusedSuitesSelectIndependentEightCaseMasterContracts() throws Exception {
        var files =
                Map.of(
                        "car-colors-depth-review-testng.xml",
                        Set.of("CoverageTest.CarColorsCoverageTest"),
                        "concrete-masters-depth-review-testng.xml",
                        Set.of(
                                "CoverageTest.CastingTypesCoverageTest",
                                "CoverageTest.CementTypesCoverageTest"));
        for (var entry : files.entrySet()) {
            var names =
                    classes(entry.getKey()).stream().map(org.testng.xml.XmlClass::getName).toList();
            Assert.assertEquals(new HashSet<>(names), entry.getValue());
            Assert.assertEquals(names.size(), entry.getValue().size());
            for (String type : names) {
                var methods =
                        Arrays.stream(Class.forName(type).getMethods())
                                .filter(
                                        m ->
                                                m.isAnnotationPresent(
                                                        org.testng.annotations.Test.class))
                                .map(java.lang.reflect.Method::getName)
                                .collect(java.util.stream.Collectors.toSet());
                Assert.assertEquals(
                        methods,
                        Set.of(
                                "createsAndReadsBackExactOwnedRecord",
                                "savedNotesSurviveReopening",
                                "editsOwnedRecordWithoutCreatingAnother",
                                "missingRequiredFieldCannotPersist",
                                "abandoningFormDoesNotSave",
                                "cancelDeletionKeepsOwnedRecord",
                                "confirmDeletionRemovesOwnedRecord",
                                "cancelEditingKeepsOriginalNamesAndStoredDetails"));
                Assert.assertFalse(BranchIsolationListener.independent(type));
            }
        }
    }

    @Test
    public void quickSuitesDoNotAcquireActivityMasterDepthClasses() throws Exception {
        for (String file : List.of("smoke-testng.xml", "sanity-testng.xml", "e2e-testng.xml"))
            Assert.assertTrue(
                    classes(file).stream()
                            .noneMatch(
                                    c ->
                                            Set.of(
                                                            "CoverageTest.CarColorsCoverageTest",
                                                            "CoverageTest.CastingTypesCoverageTest",
                                                            "CoverageTest.CementTypesCoverageTest")
                                                    .contains(c.getName())));
    }

    @Test
    public void carColorBusinessSelectionRequiresShowroomAndKeepsQuickLevelsUnchanged() {
        for (var activity : Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.values()) {
            var request =
                    new Plugin_ERP.BranchProfiles.BusinessRunRequest(
                            activity,
                            Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,
                            Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,
                            Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.CONTINUOUS,
                            false);
            String type = "CoverageTest.CarColorsCoverageTest";
            Assert.assertEquals(
                    BusinessRunSuites.businessContracts(request).stream()
                            .anyMatch(c -> c.getName().equals(type)),
                    activity == Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.CAR_SHOWROOM);
            for (String level : List.of("Smoke", "Sanity", "E2E"))
                Assert.assertTrue(
                        BusinessLevelContracts.missing(request, level, List.of()).stream()
                                .noneMatch(c -> c.getName().equals(type)));
        }
    }

    @Test
    public void concreteBusinessSelectionRequiresConcreteAndKeepsQuickLevelsUnchanged() {
        for (var activity : Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.values()) {
            var request =
                    new Plugin_ERP.BranchProfiles.BusinessRunRequest(
                            activity,
                            Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,
                            Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,
                            Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.CONTINUOUS,
                            false);
            for (String type :
                    List.of(
                            "CoverageTest.CastingTypesCoverageTest",
                            "CoverageTest.CastingTypesListValuesTest",
                            "CoverageTest.CementTypesListValuesTest",
                            "CoverageTest.CementTypesCoverageTest")) {
                Assert.assertEquals(
                        BusinessRunSuites.businessContracts(request).stream()
                                .anyMatch(c -> c.getName().equals(type)),
                        activity == Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.CONCRETE);
                for (String level : List.of("Smoke", "Sanity", "E2E"))
                    Assert.assertTrue(
                            BusinessLevelContracts.missing(request, level, List.of()).stream()
                                    .noneMatch(c -> c.getName().equals(type)));
            }
        }
    }

    @Test
    public void concreteListSuiteSelectsFourSeparateCasesForEachObservedScreen() throws Exception {
        var selected = classes("concrete-master-list-review-testng.xml");
        Assert.assertEquals(
                selected.stream()
                        .map(org.testng.xml.XmlClass::getName)
                        .collect(java.util.stream.Collectors.toSet()),
                Set.of(
                        "CoverageTest.CastingTypesListValuesTest",
                        "CoverageTest.CementTypesListValuesTest"));
        Assert.assertEquals(selected.size(), 2);
        for (var type : selected) {
            Assert.assertFalse(BranchIsolationListener.independent(type.getName()));
            var methods =
                    Arrays.stream(Class.forName(type.getName()).getMethods())
                            .filter(m -> m.isAnnotationPresent(Test.class))
                            .map(java.lang.reflect.Method::getName)
                            .collect(java.util.stream.Collectors.toSet());
            Assert.assertEquals(
                    methods,
                    Set.of(
                            "listMatchesBothOwnedNamesAndCodes",
                            "exactNameSearchShowsOnlySelectedRecord",
                            "missingNameSearchReturnsNoRecords",
                            "clearingSearchRestoresBothRecordsWithCorrectCodes"));
        }
    }

    @Test
    public void carColorListUsesFourIndependentCasesAndOnlyShowroomBusinessScope()
            throws Exception {
        String type = "CoverageTest.CarColorsListValuesTest";
        Assert.assertEquals(
                classes("car-color-list-review-testng.xml").stream()
                        .map(org.testng.xml.XmlClass::getName)
                        .toList(),
                List.of(type));
        Assert.assertEquals(
                Arrays.stream(Class.forName(type).getMethods())
                        .filter(m -> m.isAnnotationPresent(Test.class))
                        .count(),
                4L);
        Assert.assertFalse(BranchIsolationListener.independent(type));
        for (var activity : Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.values()) {
            var request =
                    new Plugin_ERP.BranchProfiles.BusinessRunRequest(
                            activity,
                            Plugin_ERP.BranchProfiles.BranchPolicies.DiscountLevel.TRANSACTION,
                            Plugin_ERP.BranchProfiles.BranchPolicies.TaxPolicy.NET_BASED,
                            Plugin_ERP.BranchProfiles.BranchPolicies.StocktakingMethod.CONTINUOUS,
                            false);
            Assert.assertEquals(
                    BusinessRunSuites.businessContracts(request).stream()
                            .anyMatch(c -> c.getName().equals(type)),
                    activity == Plugin_ERP.BranchProfiles.BranchPolicies.ActivityType.CAR_SHOWROOM);
            for (String level : List.of("Smoke", "Sanity", "E2E"))
                Assert.assertTrue(
                        BusinessLevelContracts.missing(request, level, List.of()).stream()
                                .noneMatch(c -> c.getName().equals(type)));
        }
    }

    @Test
    public void extendedConcreteMasterXmlUsesFourClassesWithEightIndependentCasesEach()
            throws Exception {
        var entries = classes("concrete-extended-masters-review-testng.xml");
        Assert.assertEquals(
                entries.stream()
                        .map(org.testng.xml.XmlClass::getName)
                        .collect(java.util.stream.Collectors.toSet()),
                Set.of(
                        "CoverageTest.ConcreteCarsCoverageTest",
                        "CoverageTest.ConcreteDriversCoverageTest",
                        "CoverageTest.ConcreteProjectsCoverageTest",
                        "CoverageTest.MaxTemperaturesCoverageTest"));
        Assert.assertEquals(entries.size(), 4);
        for (var entry : entries) {
            Assert.assertFalse(BranchIsolationListener.independent(entry.getName()));
            Assert.assertEquals(
                    Arrays.stream(Class.forName(entry.getName()).getMethods())
                            .filter(m -> m.isAnnotationPresent(Test.class))
                            .count(),
                    8L);
        }
    }

    @Test
    public void extendedConcreteListXmlSelectsFourObservedScreenLists() throws Exception {
        var entries = classes("concrete-extended-master-lists-review-testng.xml");
        Assert.assertEquals(
                entries.stream()
                        .map(org.testng.xml.XmlClass::getName)
                        .collect(java.util.stream.Collectors.toSet()),
                Set.of(
                        "CoverageTest.ConcreteCarsListValuesTest",
                        "CoverageTest.ConcreteDriversListValuesTest",
                        "CoverageTest.ConcreteProjectsListValuesTest",
                        "CoverageTest.MaxTemperaturesListValuesTest"));
        Assert.assertEquals(entries.size(), 4);
        for (var entry : entries) {
            Assert.assertFalse(BranchIsolationListener.independent(entry.getName()));
            Assert.assertEquals(
                    Arrays.stream(Class.forName(entry.getName()).getMethods())
                            .filter(m -> m.isAnnotationPresent(Test.class))
                            .count(),
                    4L);
        }
    }

    private List<org.testng.xml.XmlClass> classes(String file) throws Exception {
        return new Parser("src/test/resources/" + file)
                .parseToList().stream()
                        .flatMap(s -> s.getTests().stream())
                        .flatMap(t -> t.getXmlClasses().stream())
                        .toList();
    }
}
