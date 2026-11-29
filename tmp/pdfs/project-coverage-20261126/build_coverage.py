from pathlib import Path
import json,re,hashlib,subprocess,collections,html,xml.etree.ElementTree as ET
from datetime import datetime
ROOT=Path.cwd()
OUT=ROOT/'tmp/pdfs/project-coverage-20261126'
def read(p):return json.loads(Path(p).read_text(encoding='utf-8-sig'))
def esc(s):return html.escape(str(s))
def code(s):return '<span class="code" dir="ltr">'+esc(s)+'</span>'
catpath=ROOT/'src/test/resources/suites/catalog.json'
cat=read(catpath)
entries=cat['entries']
modules=[e for e in entries if e['kind']=='موديول كامل']
screens=[e for e in entries if e['kind']=='شاشة']
levels=[e for e in entries if e['kind']=='مستوى تشغيل']
keys={k for e in modules for k in e['methods']}
descriptions={}
descpaths=[]
for p in sorted((ROOT/'src/main/resources').glob('allure-case-descriptions-*.json')):
 descpaths.append(p)
 for k,v in read(p).items():descriptions.setdefault(k,v)
sources={}
for p in (ROOT/'src/test/java').rglob('*.java'):
 s=p.read_text(encoding='utf-8-sig');m=re.search(r'package\s+([\w.]+);',s)
 if m:sources[m[1]+'.'+p.stem]=(p,s)
missing=[]
def narrative(key):
 d=descriptions.get(key,{})
 if d.get('title'):return d['title'],'كتالوج الوصف'
 cls,m=key.split('#');source=sources.get(cls)
 if source:
  match=re.search(r'\b(?:public|protected)\s+(?:final\s+)?\w+(?:<[^>]+>)?\s+'+re.escape(m)+r'\s*\(',source[1])
  if match:
   before=source[1][max(0,match.start()-1400):match.start()]
   a=re.findall(r'@Story\(\s*"([^"]+)"\s*\)',before)
   if a:return a[-1],'وسم الحالة في الكود'
 missing.append(key)
 return 'اختبار '+m,'معرّف المصدر؛ وصف عربي يحتاج مراجعة'
labels={
 'concrete-operational-report-testng.xml':'تقرير تشغيل الخرسانة',
 'concrete-report-request-testng.xml':'طلبات تقارير الخرسانة',
 'concrete-reservation-report-testng.xml':'تقرير حجوزات الخرسانة',
 'concrete-stock-journey-testng.xml':'إذن تسليم الخرسانة',
 'restaurant-additional-tax-order-testng.xml':'ضريبة أوامر المطعم الإضافية',
 'restaurant-additional-tax-return-testng.xml':'ضريبة مرتجعات المطعم الإضافية',
 'hr-master-lifecycle-testng.xml':'تعريفات شؤون الموظفين',
}
def label(e):return labels.get(Path(e['path']).name,e['label'])
def row(title,ref=None,detail=None):
 return '<tr><td><div class="case-title">'+esc(title)+'</div>'+('<div class="ref">'+code(ref)+'</div>' if ref else '')+('<p>'+esc(detail)+'</p>' if detail else '')+'</td></tr>'
def table(headers,rows,widths=None):
 return '<table><thead><tr>'+''.join('<th>'+esc(x)+'</th>' for x in headers)+'</tr></thead><tbody>'+''.join(rows)+'</tbody></table>'
ci=ET.parse(ROOT/'src/test/resources/ci-testng.xml')
ci_classes=[x.get('name') for x in ci.findall('.//class')]
issues=read(ROOT/'src/main/resources/issue-register.json')
openissues=[x for x in issues if x.get('state')=='OPEN']
head=subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip()
branch=subprocess.check_output(['git','branch','--show-current'],text=True).strip()
css=r"""
@font-face{font-family:Tahoma;src:url('file:///C:/Windows/Fonts/tahoma.ttf')}
@font-face{font-family:Tahoma;src:url('file:///C:/Windows/Fonts/tahomabd.ttf');font-weight:700}
@page{size:A4;margin:17mm 16mm 18mm}
*{box-sizing:border-box}html{direction:rtl}body{font-family:Tahoma,Arial,sans-serif;font-size:10.5pt;line-height:1.65;color:#192b3d;margin:0;background:white}
h1{font-size:31pt;line-height:1.5;margin:0 0 12mm;color:#103e50}h2{font-size:20pt;color:#103e50;line-height:1.6;margin:0 0 5mm}h3{font-size:14pt;color:#103e50;line-height:1.6;margin:8mm 0 2mm;break-after:avoid}h4{font-size:11pt;margin:0;color:#103e50}
p{margin:2mm 0 4mm}.cover{height:248mm;display:flex;flex-direction:column;justify-content:space-between;break-after:page;padding:4mm 1mm}
.eyebrow{font-size:10pt;letter-spacing:.15px;color:#56717c}.rule{height:3px;width:65px;background:#197b81;margin:8mm 0}
.lead{font-size:14pt;line-height:1.9;max-width:155mm}.subtle{color:#51636f;font-size:9pt}
.stats{display:flex;gap:5mm;margin:7mm 0}.stat{flex:1;border-top:2px solid #197b81;background:#eff5f5;padding:4mm 2mm}.stat strong{display:block;font-size:24pt;line-height:1.4;color:#103e50}.stat span{font-size:9pt}
.page{break-before:page}.note{background:#eff5f5;border-right:3px solid #197b81;padding:4mm 5mm;margin:5mm 0}
table{width:100%;border-collapse:collapse;margin:3mm 0 5mm;table-layout:fixed}thead{display:table-header-group}th{background:#103e50;color:white;text-align:right;font-size:9pt;padding:2.3mm 2.5mm;font-weight:700}
td{border-bottom:1px solid #d9e2e5;vertical-align:top;padding:2mm 2.5mm;font-size:9.3pt;overflow-wrap:anywhere;word-break:normal}tr{break-inside:avoid}tr:nth-child(even) td{background:#f5f8f8}
td p{font-size:9pt;margin:1mm 0}.case-title{font-size:10.1pt;line-height:1.7}.ref{font-size:7.5pt;color:#576d78;line-height:1.65;margin-top:1mm;text-align:left}
.code{font-family:Tahoma,Arial,sans-serif;unicode-bidi:isolate;font-size:.88em;overflow-wrap:anywhere;word-break:break-word}.case-title+.ref .code{font-size:1em}
a{color:#12666d;text-decoration:none}.toc{column-count:2;column-gap:9mm}.toc a{display:block;padding:1.5mm 0;border-bottom:1px solid #d9e2e5;font-size:10pt;break-inside:avoid}
.section-meta{font-size:9pt;color:#576d78;margin-bottom:4mm}.screen-summary{font-size:9pt;background:#f1f5f6;padding:2.7mm 3mm;margin-bottom:3mm}
.keep{break-inside:avoid}.screen{margin-top:7mm}.screen h3{margin-top:0}.summary-table td:nth-child(2),.summary-table td:nth-child(3){text-align:center}
.list{padding-right:5mm;margin:3mm 0}.list li{margin-bottom:2mm}.tight td{font-size:8.7pt}
.path{direction:ltr;text-align:left;font-size:7.8pt;color:#5d6b74;overflow-wrap:anywhere;line-height:1.55}
.small{font-size:8.8pt}.issue-id{font-weight:bold;font-size:9pt;direction:ltr;display:inline-block}
"""
parts=['<!doctype html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><title>دليل تغطية اختبارات Plugin ERP</title><style>'+css+'</style></head><body>']
parts.append('''<section class="cover"><div><div class="eyebrow">PLUGIN ERP · QUALITY ASSURANCE</div><div class="rule"></div><h1>دليل تغطية<br>المشروع</h1><p class="lead">الموديولات والشاشات وحالات الاختبار<br>والتقارير وقواعد العمل المشمولة بالأتمتة</p><div class="stats"><div class="stat"><strong>119</strong><span>شاشة أو اختيار شاشة</span></div><div class="stat"><strong>16</strong><span>موديول ومجموعة نشاط</span></div><div class="stat"><strong>1506</strong><span>حالة وعائلة حالات مميزة</span></div></div></div><div><p><b>نسخة الحصر في 26 نوفمبر 2026</b></p><p class="subtle">يعرض هذا الدليل التغطية المبرمجة والمفهرسة في نسخة المشروع الحالية. تُعرض نتائج التشغيل المحفوظة بتاريخها ونطاقها في قسم مستقل.</p><div class="path">TestCodeex · '''+head+'''</div></div></section>''')
parts.append('<section><h2>قراءة الدليل وحدود الأرقام</h2><p>يقصد بالتغطية هنا وجود اختبار مبرمج ومحدد ضمن حزم المشروع الحالية. يرتبط كل بند بمعرّف الكلاس والطريقة لتيسير المراجعة والتتبع.</p><ul class="list"><li>الحالة ذات مصدر البيانات قد تُنفّذ عدة مرات. عدد العائلات لا يساوي عدد استدعاءات التشغيل.</li><li>تُطبّق قواعد النشاط والضريبة والخصم والجرد عند التخطيط، فتُستبعد الحالات غير المناسبة مع تسجيلها.</li><li>نجاح فحص محلي للبنية أو الحسابات، ونجاح تشغيل حي على بيئة معينة، دليلان لهما نطاقان مختلفان.</li><li>تتكرر بعض عائلات الاختبار تحت أكثر من شاشة عند مشاركة كلاس اختبارات؛ الرقم الإجمالي في هذا الدليل يزيل هذا التكرار.</li><li>الحصر يعكس الملفات الحالية مع تعديلات محلية غير ملتزم بها. لم يُنفّذ تشغيل اختبارات جديد لإنتاج هذا المستند.</li></ul><div class="note"><b>الأرقام الأساسية</b><br>1354 عائلة لحالات ERP و152 عائلة لشؤون الموظفين. يتكون الكتالوج العام من 139 حزمة، موزعة على 119 شاشة و16 موديول و4 مستويات تشغيل.</div><h3>ترتيب المحتوى</h3><div class="toc"><a href="#overview">ملخص الموديولات</a><a href="#levels">مستويات التشغيل</a><a href="#policies">قواعد العمل والتغطية المشتركة</a>')
for i,m in enumerate(modules,1):parts.append(f'<a href="#module-{i}">{esc(m["module"])}</a>')
parts.append('<a href="#technical">التغطية التقنية ومكونات التشغيل</a><a href="#runs">أدلة التشغيل المحفوظة</a><a href="#issues">المشكلات المسجلة وحدود التغطية</a><a href="#trace">المراجع وبصمة الحصر</a></div></section>')
parts.append('<section class="page" id="overview"><h2>ملخص الموديولات</h2><p>لكل موديول ملف شامل يجمع عائلات الاختبارات التابعة له. قد يتضمن الملف الشامل رحلات مشتركة أو فحوصًا مساندة لا تظهر كشاشة مستقلة.</p><div class="summary-table">')
rows=[]
for i,m in enumerate(modules,1):
 ss=[e for e in screens if e['module']==m['module']]
 rows.append(f'<tr><td><a href="#module-{i}">{esc(m["module"])}</a></td><td>{len(ss)}</td><td>{m["count"]}</td></tr>')
parts.append(table(['الموديول أو النشاط','الشاشات','عائلات الاختبار'],rows))
parts.append('</div><p class="subtle">عدد الشاشات الوارد هو عدد اختيارات الشاشة في الكتالوج؛ اسم الشاشة قد يجمع وظائف متقاربة مثل حركات الموظفين والتصدير والطباعة.</p></section>')
parts.append('<section class="page" id="levels"><h2>مستويات التشغيل</h2>')
purpose={'smoke':'فحص سريع للوظائف الأساسية المناسبة للنشاط المختار.','sanity':'مراجعة مركزة للوظائف المهمة والحالات السلبية.','e2e':'رحلات مترابطة بين الشاشات تشمل إنشاء البيانات وأثرها وتنظيفها.','regression':'الحزمة الشاملة لحالات ERP الوظيفية المفهرسة.'}
for e in sorted(levels,key=lambda e:['smoke','sanity','e2e','regression'].index(Path(e['path']).name.split('-')[0])):
 n=Path(e['path']).name.split('-')[0]
 parts.append('<h3>'+esc({'smoke':'Smoke','sanity':'Sanity','e2e':'End to End','regression':'Regression'}[n])+'</h3><p>'+esc(purpose[n])+f' يضم ملف المستوى {e["count"]} عائلة حالة قبل تطبيق قواعد الملاءمة.</p><div class="path">'+esc(e['path'])+'</div>')
parts.append('<div class="note">يحافظ HR على ملفاته ودورة بياناته الخاصة. قد يضيف المشغّل الموحّد حزمة HR المصاحبة للمستوى. أرقام ملفات ERP أعلاه لا تشمل تلك الإضافة الديناميكية.</div><p>تتضمن الحزم المركبة فروع تجربة وبيانات مملوكة، مع مراجعة الفرع الفعلي قبل بدء السيناريو والتنظيف حسب الاعتماد بين السجلات.</p></section>')
parts.append('<section class="page" id="policies"><h2>قواعد العمل والتغطية المشتركة</h2>')
policysections=[
('الأنشطة وسياسات الفروع','تشمل قواعد التخطيط النشاط العام، والمطاعم، والمقاولات، والخرسانة، ومعارض السيارات. توثّق ملفات القواعد ملاءمة الكلاسات للنشاط واشتراط وجود ملف إعدادات فرع.'),
('الضريبة والخصم والجرد','يشمل التخطيط ضريبة الصافي، وضريبة الأصناف، والأسعار الشاملة للضريبة، والخصم على الحركة أو الأصناف، والجرد الدوري والمستمر. بعض السيناريوهات مقيدة بسياسة محددة وفق القواعد المسجلة؛ إدراج السياسة ضمن الإعدادات لا يثبت تنفيذ كل تركيباتها.'),
('المستندات والأرصدة','تتضمن عائلات الاختبار الإنشاء والتحقق من الحقول المطلوبة، والحفظ وإعادة الفتح، والتعديل أو منعه، والإلغاء والحذف أو منعه، والنقدي والآجل والجزئي حيث توجد حالة مبرمجة، وأثر المستند في المخزون أو رصيد المتعامل.'),
('الاستعراض والتقارير','تشمل البيانات المعروضة، والفلاتر المطابقة وغير المطابقة ومسحها، ودمج الشروط، والترتيب والتنقل بين الصفحات، والتصدير والطباعة. توجد حالات لمقارنة المحتوى والأرقام، وحالات أخرى مخصصة لفتح الروابط فقط.'),
('دقة الحسابات','تستخدم الحسابات المالية توقعات مستقلة وقواعد التقريب المحددة بالسيناريو. تشمل الحالات كسور الكميات والأسعار والخصومات والضريبة الإضافية للمطاعم وحدها الأدنى وبعض الإعفاءات والمرتجعات.'),
('عزل البيانات والاسترجاع','تستخدم السيناريوهات هويات وأسماء مملوكة للتجربة، وحواجز للفرع والبيئة، وسجلات استرجاع دائمة، وتنظيفًا بترتيب الاعتماد. يتوقف الحذف العام عند وجود بيانات تحتاج مراجعة أو استرجاع.'),
('الصلاحيات والوصول','تشمل الحالات مسارات محددة للوصول المرفوض وطلبات API والجلسة غير المصادق عليها وبعض انتقالات المستخدم والفرع. لا توجد شهادة تغطية شاملة لكل الأدوار والإجراءات والفروع.'),
('التكرار المكلف المستبعد','تسجل سياسة الكتالوج حالة PreviousIsDisabledOnFirstInvoicePage باعتبارها مستبعدة افتراضيًا بقرار تكلفة Pagination، مع إمكانية استعادتها عبر tests.pagination.enabled. تبقى هوية الحالة ضمن الحصر، وحالة التنفيذ الفعلية تسجلها الجولة.')]
for h,t in policysections:parts.append('<h3>'+h+'</h3><p>'+esc(t)+'</p>')
parts.append('</section>')
listed=set();occurrences=0
for i,m in enumerate(modules,1):
 ss=[e for e in screens if e['module']==m['module']]
 parts.append(f'<section class="page" id="module-{i}"><div class="eyebrow">دليل الموديولات · {i:02d} / {len(modules)}</div><h2>{esc(m["module"])}</h2><div class="section-meta">{len(ss)} شاشة · {m["count"]} عائلة اختبار مميزة داخل الموديول</div><div class="path">{esc(m["path"])}</div>')
 parts.append('<h3>الشاشات المشمولة</h3>')
 if ss:
  parts.append(table(['الشاشة','عائلات الحالات'],[f'<tr><td><a href="#screen-{i}-{j}">{esc(label(e))}</a></td><td style="width:18%">{e["count"]}</td></tr>' for j,e in enumerate(ss,1)]))
 else:parts.append('<p>تجميع قواعد وفحوص مشتركة بين الأنشطة؛ يتاح من ملف الموديول.</p>')
 screenkeys=set()
 for j,e in enumerate(ss,1):
  screenkeys.update(e['methods'])
  parts.append(f'<div class="screen" id="screen-{i}-{j}"><div class="keep"><h3>{esc(label(e))}</h3><div class="screen-summary">التغطية المبرمجة · {e["count"]} عائلة حالة قبل تطبيق إعدادات النشاط</div><div class="path">{esc(e["path"])}</div></div>')
  case_rows=[]
  for key in sorted(set(e['methods'])):
   title,origin=narrative(key);listed.add(key);occurrences+=1
   case_rows.append(row(title,key))
  parts.append(table(['نطاق حالات الاختبار ومراجع الأتمتة'],case_rows))
  parts.append('</div>')
 extra=sorted(set(m['methods'])-screenkeys)
 if extra:
  parts.append('<h3>رحلات وفحوص مشتركة داخل الموديول</h3><p class="small">تدخل العائلات التالية في الملف الشامل للموديول. تشمل رحلة تمتد عبر شاشات أو تجهيزًا أو تحققًا مشتركًا.</p>')
  parts.append(table(['نطاق الرحلات والفحوص المشتركة'],[row(narrative(k)[0],k) for k in extra]))
  listed.update(extra);occurrences+=len(extra)
 parts.append('</section>')
assert listed==keys,(len(listed),len(keys),keys-listed)
parts.append('<section class="page" id="technical"><h2>التغطية التقنية والتشغيل</h2><p>يحدد ملف الفحوص المحلية '+str(len(ci_classes))+' مدخل كلاس. قد يحتوي الكلاس على أكثر من طريقة أو مصدر بيانات؛ هذا العدد يصف الاختيار في XML.</p>')
tech=[
('بيئة التنفيذ','Java 21 وMaven وSelenium وTestNG وAllure. يستخدم المشروع Page Objects ومكونات مشتركة للتفاعل والتحقق.'),
('الدخول والجلسات','إدارة المتصفح لكل مالك، وفحص صحة جلسة المتصفح، وتحديد انتهاء الجلسة أو تعطل renderer، والتحقق من هوية الفرع والبيئة.'),
('الجولات والتخطيط','قراءة XML وكتالوج الشاشات، وإزالة تكرار طرق الاختبار في التجميعات، وتطبيق قواعد الأنشطة، وإدارة التوازي المسموح والحدود القصوى للمتصفحات.'),
('Studio','اختيار شاشة أو موديول أو مستوى، وحفظ الإعدادات والسجل، وإعادة الحالات المتعثرة ضمن النطاق المسجل، وعرض التقدم والتقارير، وطلب الإيقاف ومراجعة التنظيف.'),
('GitHub','التحقق من المستودع والفرع والـworkflow، وتمرير مدخلات التشغيل المدعومة، ومتابعة هوية الجولة المحددة، واسترجاع تقاريرها. اكتمال الربط يتطلب إعداد حساب وأسرار البيئة المختارة.'),
('التقارير والأدلة','تصنيف نتائج الحالات وأسباب التعطل، وصور الفشل والفيديو الاختياري، ونتائج Allure، وإرسال التقارير الاختياري وفق إعدادات المستخدم.'),
('البيانات والحسابات','اختبارات محلية للمعادلات والحسابات، ومحاكيات نقل API، وحماية الملكية، والتحقق من سجلات الاسترجاع، وسياسات مشاركة بيانات الاستعراض المسموح بها.'),
('جولة المميزات الجديدة','مراقبة ظهور الجولة داخل الصفحة وإغلاقها من عناصرها، مع تغطية الظهور المتأخر واستمرار التفاعل بعد الإغلاق. يوجد تحقق محدود محفوظ على Test؛ لا يعمم على المتصفحات المنفصلة التي تتجاوز المسار المشترك.')]
for h,t in tech:parts.append('<h3>'+h+'</h3><p>'+t+'</p>')
parts.append('<h3>فهرس كلاسات الفحوص المحلية</h3><p class="small">هذه المراجع تساعد فريق التطوير على مراجعة تغطية البنية. نتيجة التنفيذ ترتبط بسجل الجولة المحلية المحددة.</p>')
parts.append(table(['كلاس التحقق المحلي'],[row('',x) for x in ci_classes]))
parts.append('</section>')
parts.append('<section class="page" id="runs"><h2>أدلة تشغيل محفوظة</h2><p>الملخص التالي لأحدث خمس جولات محلية مكتملة متاحة وقت إعداد الدليل. كل صف يخص إعدادات وجولة محفوظة؛ لا تمثل هذه النتائج اعتمادًا شاملًا للموديول.</p>')
runs=[]
rroot=ROOT/'target/react-studio-runs'
for p in sorted([x for x in rroot.iterdir() if x.is_dir()],key=lambda x:x.stat().st_mtime,reverse=True):
 f=p/'testng/testng-results.xml';comp=p/'round-completion.json';req=p/'request.json'
 if not(f.exists() and comp.exists() and req.exists()):continue
 try:
  xml=ET.parse(f).getroot();c=read(comp);q=read(req)
  configfail=sum(t.get('is-config') is not None and t.get('status')=='FAIL' for t in xml.findall('.//test-method'))
  dates=[s.get('started-at','') for s in xml.findall('suite') if s.get('started-at')]
  level=q.get('level','');actual=level.removeprefix('XML:')
  aliases=read(ROOT/'src/test/resources/suites/path-aliases.json');actual=aliases.get(actual,actual)
  scope=next((label(e) for e in entries if e['path']==actual),Path(actual).name)
  runs.append({'id':p.name,'scope':scope,'environment':q.get('environment',''),'date':min(dates) if dates else 'غير مسجل','passed':int(xml.get('passed',0)),'failed':int(xml.get('failed',0)),'skipped':int(xml.get('skipped',0)),'configurationFailures':configfail,'cleaned':bool(c.get('cleaned')),'stopped':bool(c.get('stopped'))})
 except (ValueError,ET.ParseError):continue
 if len(runs)==5:break
for x in runs:
 parts.append('<div class="keep"><h3>'+esc(x['scope'])+'</h3><p class="small">البيئة '+esc(x['environment'])+' · '+code(x['date'])+'</p>'+table(['نجح','فشل','لم ينفذ','إخفاقات التجهيز أو الإنهاء'],[f'<tr><td>{x["passed"]}</td><td>{x["failed"]}</td><td>{x["skipped"]}</td><td>{x["configurationFailures"]}</td></tr>'])+'<p class="small">حالة التنظيف '+('مؤكد' if x['cleaned'] else 'غير مؤكد أو يحتاج استرجاع')+(' · مسجل طلب إيقاف' if x['stopped'] else '')+'</p><div class="path">target/react-studio-runs/'+x['id']+'/testng/testng-results.xml</div></div>')
parts.append('<h3>آخر تحقق محلي للتنظيم</h3><p>سجل التحقق الخاص بتبسيط الحزم يوضح نجاح 42 اختبارًا محليًا للتخطيط والكتالوج واختيارات Studio وHR وعميل GitHub. نجح بناء Studio والتحقق من المراجع وثبات التوليد. هذه الأدلة مرتبطة بتنظيم ملفات التشغيل.</p><div class="path">target/suite-simplification-20261126/verified-contracts.log</div></section>')
parts.append('<section class="page" id="issues"><h2>المشكلات المسجلة وحدود التغطية</h2><div class="note">يحتوي سجل المشكلات على '+str(len(issues))+' سجلًا، منها '+str(len(openissues))+' بحالة مفتوحة وسجل واحد بحالة إصلاح جاهز. قد تشترك عدة سجلات في سبب واحد. الحالات المسجلة لا تعني إعادة تحقق حي حديث في تاريخ هذا الدليل.</div>')
for issue in issues:
 method=issue.get('method','');key=method.rsplit('.',1)[0]+'#'+method.rsplit('.',1)[-1] if '.' in method else method
 title=descriptions.get(key,{}).get('title')
 if not title and key in keys:title=narrative(key)[0]
 kind={'APPLICATION_DEFECT':'عيب تطبيق مسجل','TEST_DEFECT':'مشكلة في الاختبار','ENVIRONMENT':'مشكلة بيئة','COVERAGE_GAP':'فجوة تغطية'}.get(issue.get('kind'),'تصنيف يحتاج مراجعة')
 status='مفتوح' if issue.get('state')=='OPEN' else 'إصلاح جاهز للتحقق'
 rule=issue.get('rule','')
 body=rule if re.search(r'[\u0600-\u06ff]',rule) else ''
 parts.append('<div class="keep"><h3>'+code(issue['id'])+'</h3><p class="small">'+kind+' · '+status+(' · مثبت بحسب السجل' if issue.get('confirmed') else '')+'</p>'+('<p>'+esc(title)+'</p>' if title else '')+('<p class="small">'+esc(body)+'</p>' if body else '')+'<div class="path">'+esc(method)+'</div></div>')
parts.append('<h3>اختيارات مستبعدة من التغطية العامة</h3>')
for e in cat['excluded']:
 parts.append('<p>'+code(e['class'])+'<br>'+esc(e['reason'])+f' عدد العائلات المستبعدة {len(e["methods"])}.</p>')
parts.append('<h3>أعمال قيد المراجعة</h3><ul class="list"><li>استيراد فواتير المبيعات SALES-IMPORT-001. المستندات والقالب في مرحلة مراجعة المتطلبات؛ لا تُحسب كتغطية آلية منفذة.</li><li>تجميع البوكيه داخل فاتورة نقاط البيع POS-BOUQUET-001. القصة معتمدة، وتصميم الواجهة المقترح ينتظر المراجعة؛ لا توجد أتمتة منفذة للميزة ضمن الحصر.</li></ul><h3>حدود عامة</h3><p>لا تتوافر مصفوفة اعتماد شاملة لكل دور وإجراء وفرع وتننت، أو لكل تركيبات السياسات. بعض اختبارات التقارير تختبر التنقل فقط. مشاركة البيانات والتوازي تعتمد على قائمة حالات محروسة. تبقى بيانات التغطية والمشكلات وتاريخ التشغيل ثلاثة أبعاد مستقلة عند تقييم الجاهزية.</p></section>')
hashpaths=[catpath,ROOT/'src/test/resources/ci-testng.xml',ROOT/'src/main/resources/issue-register.json',*descpaths]
fingerprints=[{'path':p.relative_to(ROOT).as_posix(),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()} for p in hashpaths]
parts.append('<section class="page" id="trace"><h2>المراجع وبصمة الحصر</h2><p>المرجع الرئيسي للشاشات والموديولات هو كتالوج التشغيل الحالي، والوصف التفصيلي للحالات مستمد من كتالوجات Allure ومن وسوم الكود عندما لا يتوافر وصف مباشر.</p><ul class="list"><li>تمت مطابقة جميع عائلات حالات الموديولات في هذا الدليل. إجمالي الهويات المميزة '+str(len(listed))+'، مع '+str(occurrences)+' ظهورًا داخل الأقسام بسبب مشاركة بعض فحوص الشاشات.</li><li>يستخدم التقرير أسماء الوظائف وعائلاتها كما وصفها المصدر. لا يشكل فهرس الحالات بديلًا عن خطوات الاختبار اليدوية وبياناتها.</li><li>الفرع '+code(branch)+' والالتزام '+code(head)+' مع تعديلات شجرة العمل المحلية.</li><li>يبقى خط التحليل التاريخي العام عند '+code('a033c5c843bbc8f592fe04cf4bc7ef3768cc9b1a')+'؛ هذا المستند حصر تغطية حديث محدود بمصادره.</li></ul>')
parts.append('<h3>مصادر المحتوى</h3>'+''.join('<p class="path">'+esc(x)+'</p>' for x in ['src/test/resources/suites/catalog.json','src/test/resources/ci-testng.xml','src/main/resources/allure-case-descriptions-*.json','src/main/resources/issue-register.json','src/test/java/','docs/project/PROJECT_OVERVIEW.md','docs/project/SYNC_STATE.json','docs/project/TEST_COVERAGE.md','docs/features/SALES-IMPORT-001/APPROVAL.md','docs/features/POS-BOUQUET-001/APPROVAL.md']))
parts.append('<h3>بصمات المصادر الأساسية</h3>')
for f in fingerprints:parts.append('<p class="path">'+esc(f['path'])+'<br>'+f['sha256']+'</p>')
if missing:parts.append('<h3>أوصاف تحتاج استكمالًا</h3>'+''.join('<p class="path">'+esc(k)+'</p>' for k in sorted(set(missing))))
parts.append('</section></body></html>')
(OUT/'coverage.html').write_text(''.join(parts),encoding='utf8')
metadata={'date':'2026-11-26','head':head,'branch':branch,'modules':len(modules),'screens':len(screens),'levels':len(levels),'uniqueMethods':len(keys),'listedMethods':len(listed),'caseOccurrences':occurrences,'missingNarratives':sorted(set(missing)),'ciClassEntries':len(ci_classes),'issueRecords':len(issues),'openIssueRecords':len(openissues),'fingerprints':fingerprints,'retainedRuns':runs}
(OUT/'coverage-data.json').write_text(json.dumps(metadata,ensure_ascii=False,indent=2),encoding='utf8')
print(json.dumps({k:v for k,v in metadata.items() if k not in ['fingerprints','retainedRuns']},ensure_ascii=True))
