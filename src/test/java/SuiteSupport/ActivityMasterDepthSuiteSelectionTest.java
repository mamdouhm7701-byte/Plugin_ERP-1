/* شرح الملف: يثبت أن إضافة وتعديل وحذف البيانات الخاصة بالأنشطة حالات مستقلة، ويقصر ملفاتها على الشاشات المحددة دون إضافتها للحزم السريعة. */
package SuiteSupport;

import java.util.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.xml.internal.Parser;

public final class ActivityMasterDepthSuiteSelectionTest {
    @Test
    public void focusedSuitesSelectIndependentEightCaseMasterContracts() throws Exception {
        var files =
                Map.of(
                        "additional/internal/reviews/business/carshowroom/car-colors-depth-review-testng.xml",
                        Set.of("CoverageTest.CarColorsCoverageTest"),
                        "additional/internal/reviews/business/concrete/concrete-masters-depth-review-testng.xml",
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
                            "CoverageTest.ConcreteCarsCoverageTest",
                            "CoverageTest.ConcreteCarDetailsTest",
                            "CoverageTest.ConcreteCarMaintenanceTest",
                            "CoverageTest.ConcreteDriverEditDetailsTest",
                            "CoverageTest.ConcreteDriversCoverageTest",
                            "CoverageTest.ConcreteDriverNatureTest",
                            "CoverageTest.ConcreteProjectsCoverageTest",
                            "CoverageTest.MaxTemperaturesCoverageTest",
                            "CoverageTest.ConcreteCarsListValuesTest",
                            "CoverageTest.ConcreteDriversListValuesTest",
                            "CoverageTest.ConcreteProjectsListValuesTest",
                            "CoverageTest.MaxTemperaturesListValuesTest",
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
    public void concreteListSuiteSelectsSixSeparateCasesForEachObservedScreen() throws Exception {
        var selected =
                classes(
                        "additional/internal/reviews/business/concrete/concrete-master-list-review-testng.xml");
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
                            "clearingSearchRestoresBothRecordsWithCorrectCodes",
                            "ascendingCodeSortKeepsBothRecordsAndTheirCorrectColumns",
                            "descendingCodeSortKeepsBothRecordsAndTheirCorrectColumns"));
        }
    }

    @Test
    public void carColorListUsesSixIndependentCasesAndOnlyShowroomBusinessScope() throws Exception {
        String type = "CoverageTest.CarColorsListValuesTest";
        Assert.assertEquals(
                classes(
                                "additional/internal/reviews/business/carshowroom/car-color-list-review-testng.xml")
                        .stream()
                        .map(org.testng.xml.XmlClass::getName)
                        .toList(),
                List.of(type));
        Assert.assertEquals(
                Arrays.stream(Class.forName(type).getMethods())
                        .filter(m -> m.isAnnotationPresent(Test.class))
                        .count(),
                6L);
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
        var entries =
                classes(
                        "additional/internal/reviews/business/concrete/concrete-extended-masters-review-testng.xml");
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
        var entries =
                classes(
                        "additional/internal/reviews/business/concrete/concrete-extended-master-lists-review-testng.xml");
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
                    6L);
        }
    }

    @Test
    public void driverNatureReviewSelectsFiveObservedRowsAndSeparateIdentityValidationCases()
            throws Exception {
        String type = "CoverageTest.ConcreteDriverNatureTest";
        Assert.assertEquals(
                classes(
                                "additional/internal/reviews/business/concrete/concrete-driver-nature-review-testng.xml")
                        .stream()
                        .map(org.testng.xml.XmlClass::getName)
                        .toList(),
                List.of(type));
        var rows = new CoverageTest.ConcreteDriverNatureTest().driverNatures();
        Assert.assertEquals(rows.length, 5);
        Assert.assertEquals(
                Arrays.stream(Class.forName(type).getMethods())
                        .filter(method -> method.isAnnotationPresent(Test.class))
                        .map(java.lang.reflect.Method::getName)
                        .collect(java.util.stream.Collectors.toSet()),
                Set.of(
                        "savingDriverNaturePreservesIdentityAndReopenedSelection",
                        "cancellingClearedIdentityKeepsOriginalSavedDriverIdentity",
                        "identityNumberInputRejectsAlphabeticCharacters"));
        Assert.assertEquals(
                Arrays.stream(rows).map(row -> row[0]).collect(java.util.stream.Collectors.toSet()),
                Set.of("PumpDriver", "MixerDriver", "Assistant", "PublicDriver", "Operator"));
        Assert.assertFalse(BranchIsolationListener.independent(type));
    }

    @Test
    public void sortingReviewSelectsOnlyTwoIndependentSortsForSixConcreteScreens()
            throws Exception {
        var entries =
                classes(
                        "additional/internal/reviews/business/concrete/concrete-master-sort-review-testng.xml");
        Assert.assertEquals(entries.size(), 6);
        Assert.assertEquals(
                entries.stream()
                        .map(org.testng.xml.XmlClass::getName)
                        .collect(java.util.stream.Collectors.toSet()),
                Set.of(
                        "CoverageTest.CastingTypesListValuesTest",
                        "CoverageTest.CementTypesListValuesTest",
                        "CoverageTest.ConcreteCarsListValuesTest",
                        "CoverageTest.ConcreteDriversListValuesTest",
                        "CoverageTest.ConcreteProjectsListValuesTest",
                        "CoverageTest.MaxTemperaturesListValuesTest"));
        for (var entry : entries)
            Assert.assertEquals(
                    entry.getIncludedMethods().stream()
                            .map(org.testng.xml.XmlInclude::getName)
                            .toList(),
                    List.of(
                            "ascendingCodeSortKeepsBothRecordsAndTheirCorrectColumns",
                            "descendingCodeSortKeepsBothRecordsAndTheirCorrectColumns"));
    }

    @Test
    public void carDriverDetailReviewSelectsFiveIndependentFieldChangeCases() throws Exception {
        var entries =
                classes(
                        "additional/internal/reviews/business/concrete/concrete-car-driver-details-review-testng.xml");
        Assert.assertEquals(
                entries.stream().map(org.testng.xml.XmlClass::getName).toList(),
                List.of(
                        "CoverageTest.ConcreteCarDetailsTest",
                        "CoverageTest.ConcreteDriverEditDetailsTest"));
        Assert.assertEquals(
                Arrays.stream(Class.forName(entries.get(0).getName()).getMethods())
                        .filter(m -> m.isAnnotationPresent(Test.class))
                        .count(),
                3L);
        Assert.assertEquals(
                Arrays.stream(Class.forName(entries.get(1).getName()).getMethods())
                        .filter(m -> m.isAnnotationPresent(Test.class))
                        .count(),
                2L);
        for (var entry : entries)
            Assert.assertFalse(BranchIsolationListener.independent(entry.getName()));
    }

    @Test
    public void carMaintenanceReviewSelectsOnlyTheSixConcreteScenarios() throws Exception {
        var review = classes("suites/business/concrete/reviews/car-maintenance-8633-testng.xml");
        Assert.assertEquals(review.size(), 1);
        var type = review.getFirst();
        Assert.assertEquals(type.getName(), "CoverageTest.ConcreteCarMaintenanceTest");
        Assert.assertFalse(BranchIsolationListener.independent(type.getName()));
        var expected =
                Set.of(
                        "irregularDaysKeepTheirOwnTimesAndNotes",
                        "completionAndReversalAffectOnlyTheChosenTime",
                        "nextMonthAppearsBelowTheSavedPriorMonth",
                        "missingDateCannotAppendAnIncompleteAppointment",
                        "editingCompletedAppointmentKeepsStatusAndOtherCarUnchanged",
                        "ordinaryCarEditorCanScheduleWithoutExtraPermission");
        Assert.assertEquals(BusinessLevelContracts.methods(type), expected);
        var cars =
                classes("suites/business/concrete/concrete-cars-testng.xml").stream()
                        .filter(c -> c.getName().equals(type.getName()))
                        .toList();
        Assert.assertEquals(cars.size(), 1);
        Assert.assertEquals(BusinessLevelContracts.methods(cars.getFirst()), expected);
    }

    private List<org.testng.xml.XmlClass> classes(String file) throws Exception {
        return new Parser("src/test/resources/" + file)
                .parseToList().stream()
                        .flatMap(s -> s.getTests().stream())
                        .flatMap(t -> t.getXmlClasses().stream())
                        .toList();
    }
}
