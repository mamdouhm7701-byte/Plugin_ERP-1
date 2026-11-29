from pathlib import Path
import json
r=Path.cwd();p=r/'scripts/organize_test_suites.py';s=p.read_text(encoding='utf8')
labels={
'business/carshowroom/car-showroom-sales-testng.xml':'فاتورة مبيعات السيارات',
'business/concrete/concrete-operational-report-testng.xml':'تقارير حركة سيارات وسائقي ومشاريع الخرسانة',
'business/concrete/concrete-report-request-testng.xml':'معاينة تقارير الخرسانة والفرع المحدد',
'business/concrete/concrete-reservation-report-testng.xml':'تقرير حجوزات الخرسانة',
'business/concrete/concrete-projects-testng.xml':'مشاريع الخرسانة',
'business/concrete/max-temperatures-testng.xml':'أقصى درجة حرارة',
'business/restaurant/restaurant-additional-tax-order-testng.xml':'طلبات المطعم — الضريبة الإضافية والمخزون',
'business/restaurant/restaurant-additional-tax-return-testng.xml':'مرتجع المطعم — استرداد الضريبة الإضافية',
'modules/basic-data/discount-type-testng.xml':'أنواع الخصومات',
'modules/basic-data/treasury-handover-testng.xml':'استلام الخزينة',
'modules/finance/customer-discount-notice-testng.xml':'إشعار خصم عميل',
'modules/finance/supplier-discount-notice-testng.xml':'إشعار خصم مورد',
'modules/sales/actions-testng.xml':'إجراءات فواتير المبيعات',
'modules/sales/posting-testng.xml':'قيد وترحيل فواتير المبيعات',
'modules/sales/under-review-testng.xml':'فاتورة مبيعات تحت الإجراء',
'modules/settings/zatca-configuration-testng.xml':'إعدادات الربط مع هيئة الزكاة والضريبة والجمارك',
}
s=s.replace('screen_labels = {','screen_labels = {\n'+''.join('    '+json.dumps(k,ensure_ascii=False)+': '+json.dumps(v,ensure_ascii=False)+',\n' for k,v in labels.items()))
a=s.index('    label="كل شاشات — "');b=s.index('    write_suite(OUT/folder/',a)
s=s[:a]+'''    module_label = next(g["module"] for k,g in groups.items() if k.startswith(folder+"/"))
    if folder.startswith("business/"):
        module_label = module_label.removeprefix("بيزنس ").replace("قواعد البيزنس المشتركة", "قواعد الأنشطة المشتركة")
    label = module_label + " — جميع الاختبارات"
'''+s[b:]
s=s.replace('"smoke":"الاسموك — الأساسيات السريعة","sanity":"السينستي — مراجعة مركزة","e2e":"دورات العمل الكاملة","regression":"الريجريشن — جميع حالات ERP"','"smoke":"Smoke — فحص سريع","sanity":"Sanity — فحص مركّز","e2e":"E2E — دورة عمل كاملة","regression":"Regression — اختبارات شاملة"')
p.write_text(s,encoding='utf8')
p=r/'studio/src/SuitePicker.tsx';s=p.read_text(encoding='utf8').replace('"الأساسيات السريعة",','"فحص سريع",').replace('"مراجعة مركزة",','"فحص مركّز",').replace('"رحلة عمل كاملة",','"دورة عمل كاملة",').replace('"الحزمة الشاملة",','"اختبارات شاملة",');p.write_text(s,encoding='utf8')
e=r/'target/studio-labels-20261126';e.mkdir(parents=True,exist_ok=True)
(e/'catalog-before.json').write_bytes((r/'src/test/resources/suites/catalog.json').read_bytes())
