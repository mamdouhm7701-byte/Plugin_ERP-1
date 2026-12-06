"""Generate Arabic explanations from reviewed manual cases; no live execution or coverage promotion."""
import json
import re
from pathlib import Path
ROOT=Path(__file__).resolve().parent

WORDS={
 'COST_V2_TEST':'بيانات التجربة','PriceIncluded':'السعر شامل الضريبة','ItemBased':'الضريبة على كل صنف',
 'NetBased':'الضريبة على صافي الفاتورة','Pending':'في انتظار القبول','enableClosedPeriod':'منع الحركات في الفترة المغلقة',
 'journal':'سجل البيانات المحفوظ للاسترجاع','Sales':'البيع','V2':'تعديل التكلفة','QA-BD':'بيانات التجربة','abc':'حروف بدل رقم',
 'DUPLICATE-SAVE:':'تكرار الحفظ:','LINKED-LOCK:':'منع تعديل المستند المرتبط:',
 'NEGATIVE-QTY:':'كمية سالبة:','PRECISION:':'الكسور والتقريب:','ZERO-COST:':'تكلفة صفرية:','ZERO-QTY:':'كمية صفرية:'}
PLAIN={
 'دومين التست العادي':'عنوان برنامج التجربة','السياق الرقابيين':'البيانات الأخرى',
 'السياق الرقابي':'البيانات الأخرى','صنفًا رقابيًا مستقلًا':'صنفًا آخر للمقارنة',
 'الصنف والسياق الرقابيين':'الصنف الآخر وبياناته','السياق':'الفرع والمخزن والصنف',
 'الرفض الذري':'رفض الحفظ من غير تغيير أي رصيد','التبعيات':'المستندات المرتبطة',
 'المصادر التابعة':'المستندات المرتبطة','الهويات':'أرقام السجلات','هوية':'رقم',
 'توليفة':'مجموعة إعدادات','توليفات':'مجموعات إعدادات','أبعاد':'اختيارات',
 'دليل الفشل':'تفاصيل الخطأ','لقطة بداية قابلة للمراجعة':'الأرصدة قبل التجربة',
 'النتيجة المستقلة':'النتيجة المحسوبة قبل التجربة','سجل الاسترجاع':'سجل البيانات المحفوظ',
 'المملوكة':'التي أنشأها الاختبار','مملوكة':'خاصة بالتجربة','بادئة بيانات التجربة':'أسماء خاصة بالتجربة',
 'الترحيل التلقائي':'تسجيل القيود المحاسبية تلقائيًا','التحقق':'التأكد','تحقق':'تأكد',
 'إن مسموح':'إذا كان التغيير متاحًا','التقرير المرتبط':'التقرير الخاص بالحركة',
 'دون ضرب اختيارات لا تؤثر في الحالة':'مع اختيار الإعدادات المطلوبة للحالة فقط',
 'إعادة تقييم':'إعادة حساب التكلفة'}
def plain(value):
    value=re.sub(r'CV2-(\d+)',lambda m:'الحالة '+str(int(m[1])),value)
    for old,new in sorted(WORDS.items(),key=lambda pair:-len(pair[0])):value=value.replace(old,new)
    for old,new in sorted(PLAIN.items(),key=lambda pair:-len(pair[0])):value=value.replace(old,new)
    value=value.replace('إلىآخر','إلى آخر').replace('متوسط إلىآخر','متوسط التكلفة إلى آخر')
    value=re.sub(r'\s+',' ',value).strip(' ؛')
    if re.search('[A-Za-z]',value):raise AssertionError('Untranslated visible explanation: '+value)
    return value


def build():
    manual=json.loads((ROOT/'manual-cases.json').read_text(encoding='utf-8-sig'))
    refs=json.loads((ROOT/'catalog.json').read_text(encoding='utf-8'))['entries'][0]['methods']
    linked={ref:[] for ref in refs}
    for case in manual['cases']:
        for ref in case['automationMethods']:
            cls,method=ref.replace('#','.').rsplit('.',1)
            matches=[key for key in refs if key.endswith(cls+'#'+method)]
            if len(matches)!=1:raise AssertionError('Ambiguous Arabic explanation reference: '+ref)
            if case not in linked[matches[0]]:linked[matches[0]].append(case)
    descriptions={}
    for ref,cases in linked.items():
        if not cases:raise AssertionError('Missing cost case design: '+ref)
        titles=[c['title'] for c in cases]
        title=titles[0] if len(titles)==1 else titles[0]+' — وحالات مرتبطة ('+str(len(cases))+')'
        if ref=='Purches.CostV2PurchaseLifecycle#createEditItemsDatesAndDelete':title='رحلة الشراء والتعديل والحذف — تتكرر بطرق الضريبة الثلاثة'
        descriptions[ref]=dict(title=plain(title),
            objective='؛ '.join(dict.fromkeys(plain(c['objective']) for c in cases)),
            preconditions='؛ '.join(dict.fromkeys(plain(p) for c in cases for p in c['preconditions'])),
            data='؛ '.join(plain(c['id']+' — '+c['title'])+': '+plain(c['testData']) for c in cases),
            steps=[plain(c['id']+' — '+c['title'])+' || '+plain(step['action'])+' || '+plain(step['expected'])
                   for c in cases for step in c['steps']],
            expected='؛ '.join(plain(c['id'])+': '+plain(c['expectedResult']) for c in cases))
    for p in (ROOT.parent/'src/test/resources').glob('allure-case-descriptions-*.json'):
        existing=json.loads(p.read_text(encoding='utf-8-sig'))
        if set(existing)&set(descriptions):raise AssertionError('Duplicate shared/cost explanation in '+str(p))
    target=ROOT/'resources/allure-case-descriptions-cost-v2.json';target.parent.mkdir(exist_ok=True)
    target.write_text(json.dumps(descriptions,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps(dict(arabicMethods=len(descriptions),sourceManualCases=len(manual['cases']),executed=False)))
if __name__=='__main__':build()
