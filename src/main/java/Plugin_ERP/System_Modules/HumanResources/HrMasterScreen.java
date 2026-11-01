/* شرح الملف: أسماء شاشات تعريفات الموظفين البسيطة ومساراتها وخدمة البيانات الخاصة بكل شاشة؛ بنود الرواتب لها صفحة منفصلة لاختلاف قواعدها. */
package Plugin_ERP.System_Modules.HumanResources;

public enum HrMasterScreen {
    MARITAL_STATUS("marital-status", "MaritalStatuses", "الحالة الاجتماعية"),
    QUALIFICATIONS("qualification", "Qualifications", "المؤهلات"),
    DIVISIONS("sections", "Divisions", "الأقسام"),
    JOBS("jop-title", "Jobs", "المسمى الوظيفي"),
    DEPARTMENTS("mangement", "Departments", "الإدارات"),
    RELIGIONS("religion", "Religions", "الديانات"),
    NATIONALITIES("nationalties", "Nationalities", "الجنسيات"),
    VACATION_TYPES("typeVacations", "TypesVacations", "أنواع الإجازات"),
    SALARY_ITEMS("salary-items", "salaryItems", "بنود الرواتب");
    public final String route, endpoint, title;

    HrMasterScreen(String route, String endpoint, String title) {
        this.route = route;
        this.endpoint = endpoint;
        this.title = title;
    }
}
