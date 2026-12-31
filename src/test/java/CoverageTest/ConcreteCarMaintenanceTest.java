package CoverageTest;

import static TestSupport.BasicDataFixtures.fields;

import Plugin_ERP.Drivers.Chrome;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteCarMaintenancePage;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteCarMaintenancePage.Appointment;
import Plugin_ERP.System_Modules.Login.Coverage.ConcreteCarMaintenancePage.Month;
import Plugin_ERP.System_Modules.Login.Login.LoginPage;
import Plugin_ERP.Util.BrowserSessionHealth;
import Plugin_ERP.Util.LoginUsernames;
import Plugin_ERP.Util.PropertyReader;
import TestSupport.BasicDataFixtures.Record;
import TestSupport.BasicDataScenarioTest;
import TestSupport.ConcreteMasterFixtureValues;
import TestSupport.FixtureSession;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Azure 8633. Each method owns its cars and uses the native form to change the schedule. */
public final class ConcreteCarMaintenanceTest extends BasicDataScenarioTest {
    private record Car(
            Record record, Map<String, Object> original, ConcreteCarMaintenancePage page) {}

    private Car openCar(String key) {
        var record = basicData().fixture(key, "Cars", ConcreteMasterFixtureValues.car());
        var original = basicData().read(record);
        var page = new ConcreteCarMaintenancePage(driver);
        page.open(record.name());
        return new Car(record, original, page);
    }

    private void saveAndCheck(Car car, Appointment... expected) {
        car.page().saveAndReopen(car.record().name());
        var groups =
                Arrays.stream(expected)
                        .collect(
                                Collectors.groupingBy(
                                        a -> YearMonth.from(a.when()),
                                        TreeMap::new,
                                        Collectors.toList()));
        var months =
                groups.entrySet().stream().map(e -> new Month(e.getKey(), e.getValue())).toList();
        Assert.assertEquals(car.page().months(), months, "Reopened car schedule by month");
        verifyStored(car, expected);
    }

    private void verifyStored(Car car, Appointment... expected) {
        var stored = basicData().read(car.record());
        for (var field :
                List.of(
                        "id",
                        "code",
                        "arabicName",
                        "englishName",
                        "plateNumber",
                        "carType",
                        "formExpireDate",
                        "insuranceExpireDate",
                        "notes"))
            Assert.assertEquals(stored.get(field), car.original().get(field), "Car field " + field);
        var rows = (List<?>) stored.get("maintenanceAppointments");
        Assert.assertNotNull(rows, "Missing persisted maintenance appointments");
        var actual =
                rows.stream()
                        .map(
                                row -> {
                                    var data = (Map<?, ?>) row;
                                    return new Appointment(
                                            LocalDateTime.parse(
                                                    (String) data.get("maintenanceDateTime")),
                                            (String) data.get("notes"),
                                            (Boolean) data.get("isCompleted"));
                                })
                        .sorted(Comparator.comparing(Appointment::when))
                        .toList();
        Assert.assertEquals(actual, List.of(expected), "Stored appointments on the original car");
    }

    private Appointment add(Car car, LocalDateTime when, String note) {
        car.page().add(when, note);
        return new Appointment(when, note, false);
    }

    @Test(description = "ERP-1979 | 8633 AC1–5")
    public void irregularDaysKeepTheirOwnTimesAndNotes() {
        var car = openCar("service");
        var month = YearMonth.now().plusMonths(1);
        var first = add(car, month.atDay(4).atTime(8, 5), "فحص الإطارات");
        var second = add(car, month.atDay(19).atTime(16, 40), "تغيير زيت المحرك");
        saveAndCheck(car, first, second);
    }

    @Test(description = "ERP-1980 | 8633 AC4–6")
    public void completionAndReversalAffectOnlyTheChosenTime() {
        var car = openCar("check");
        var day = LocalDate.now().plusDays(3);
        var first = add(car, day.atTime(8, 15), "صيانة الخلاط");
        var second = add(car, day.atTime(15, 30), "اختبار المكابح");
        saveAndCheck(car, first, second);
        car.page().toggle(second.when());
        saveAndCheck(car, first, new Appointment(second.when(), second.note(), true));
        car.page().toggle(second.when());
        saveAndCheck(car, first, second);
    }

    @Test(description = "ERP-1981 | 8633 AC3, AC7")
    public void nextMonthAppearsBelowTheSavedPriorMonth() {
        var car = openCar("months");
        var last = YearMonth.now().atEndOfMonth();
        var before = add(car, last.atTime(23, 59), "فحص نهاية الشهر");
        saveAndCheck(car, before);
        var after = add(car, last.plusDays(1).atStartOfDay(), "فحص بداية الشهر");
        saveAndCheck(car, before, after);
    }

    @Test(description = "ERP-1982 | 8633 AC2–4 | validation")
    public void missingDateCannotAppendAnIncompleteAppointment() {
        var car = openCar("required");
        var warning = car.page().addWithoutDate("موعد ناقص");
        Assert.assertTrue(warning.contains("تاريخ ووقت الصيانة مطلوبان"), warning);
        Assert.assertTrue(
                car.page().months().isEmpty(), "Incomplete appointment added to the form");
        var valid = add(car, LocalDate.now().plusDays(2).atTime(10, 25), "فحص البطارية");
        saveAndCheck(car, valid);
    }

    @Test(description = "ERP-1983 | 8633 AC3–6 | isolation")
    public void editingCompletedAppointmentKeepsStatusAndOtherCarUnchanged() {
        var other = openCar("other");
        var when = LocalDate.now().plusDays(5).atTime(11, 10);
        var control = add(other, when, "فحص السيارة الثانية");
        saveAndCheck(other, control);
        var car = openCar("edit");
        add(car, when, "فحص المحرك");
        car.page().toggle(when);
        saveAndCheck(car, new Appointment(when, "فحص المحرك", true));
        var changed =
                new Appointment(when.plusDays(2).plusMinutes(35), "فحص المحرك والفلاتر", true);
        car.page().edit(when, changed.when(), changed.note());
        saveAndCheck(car, changed);
        verifyStored(other, control);
    }

    @Test(description = "ERP-1984 | 8633 AC1, AC8")
    public void ordinaryCarEditorCanScheduleWithoutExtraPermission() {
        var car = openCar("editor-car");
        var branch = new FixtureSession(driver);
        String username = "qa_car_" + UUID.randomUUID().toString().replace("-", "");
        String password = UUID.randomUUID() + "Aa1!";
        var permissions = Set.of("viewCars", "editCars");
        var user =
                basicData()
                        .fixture(
                                "editor-user",
                                "users",
                                fields(
                                        "userName",
                                        username,
                                        "passwordHash",
                                        password,
                                        "isAdmin",
                                        false,
                                        "isActive",
                                        true,
                                        "maxAllowedDiscount",
                                        0,
                                        "permissions",
                                        permissions.stream()
                                                .map(
                                                        id ->
                                                                fields(
                                                                        "permissionId",
                                                                        id,
                                                                        "type",
                                                                        "ERP"))
                                                .toList(),
                                        "branches",
                                        List.of(fields("branchId", branch.branchId)),
                                        "defaultOtherPaymentMethods",
                                        List.of(),
                                        "imageUrl",
                                        "",
                                        "phone",
                                        "",
                                        "email",
                                        "",
                                        "base64Image",
                                        "",
                                        "imageExtension",
                                        ""));
        var saved = basicData().read(user);
        Assert.assertEquals(saved.get("isAdmin"), false);
        Assert.assertEquals(
                ((List<?>) saved.get("permissions"))
                        .stream()
                                .map(p -> ((Map<?, ?>) p).get("permissionId"))
                                .collect(Collectors.toSet()),
                permissions);
        var browser = BrowserSessionHealth.decorate(new Chrome().createDriver());
        try {
            browser.get(PropertyReader.getApplicationUrl() + "/#/login");
            var login = new LoginPage(browser);
            login.Login(
                    LoginUsernames.withinSameCompany(PropertyReader.getValidUsername(), username),
                    password);
            login.assertAuthenticatedBranch(branch.branchId, user.id());
            var page = new ConcreteCarMaintenancePage(browser);
            page.open(car.record().name());
            var editor = new Car(car.record(), car.original(), page);
            var visit = add(editor, LocalDate.now().plusDays(4).atTime(9, 35), "فحص دوري");
            page.toggle(visit.when());
            saveAndCheck(editor, new Appointment(visit.when(), visit.note(), true));
        } finally {
            browser.quit();
        }
    }
}
