"""Merge session evidence without replacing manual execution fields."""
import json
import sys
from collections import Counter, defaultdict
from pathlib import Path
from xml.etree import ElementTree as ET

from openpyxl import load_workbook
from openpyxl.styles import Alignment, Font, PatternFill


def read(p):
    return json.loads(p.read_text(encoding="utf8"))


def results(folder):
    planned=set(read(folder/'selection-manifest.json')['expectedMethods'])
    xml=folder/'testng/testng-results.xml'
    if xml.exists():
        root=ET.parse(xml).getroot()
        for cls in root.iter('class'):
            for m in cls.findall('test-method'):
                if m.get('is-config')=='true':
                    continue
                key=cls.get('name')+'.'+m.get('name')
                yield key,m.get('status'),m.get('started-at'),m.find('exception').get('class') if m.find('exception') is not None else ''
    else:
        for p in sorted((folder/'allure-results').glob('*-result.json')):
            x=read(p)
            name=x['fullName'].split('.')[-1]
            cls=next((a['value'] for a in x['labels'] if a['name']=='testClass'),'')
            key=cls+'.'+name
            if key in planned:
                yield key,x['status'].upper(),x['uuid'],''


out=Path('outputs/ui-sales')
book=load_workbook(out/'Manual-v2.xlsx')
manual={}
for sheet in book.worksheets:
    if sheet.title[:2].isdigit():
        for row in sheet.values:
            if len(row)>20 and row[0] and '#' in str(row[20]):
                manual[str(row[20]).replace('#','.')]=(row[0],row[8],row[9])
for key,v in read(Path('docs/sales/manual-sales-ar.json')).items():
    manual[key]=v['id'],v['steps'],v['expected']
scope=set()
for name in ('sales/all','point-of-sale/all','accounting/bulk-invoice-preview-content'):
    tree=ET.parse('src/test/resources/suites/modules/'+name+'-testng.xml')
    scope.update(c.get('name')+'.'+a.get('name') for c in tree.iter('class') for a in c.iter('include'))
history=defaultdict(dict)
runs=[]
evidence=[]
for arg in sys.argv[1:]:
    folder=Path(arg)
    rows=list(results(folder))
    counts=Counter(x[1] for x in rows)
    done=folder/'round-completion.json'
    cleaned=read(done)['cleaned'] if done.exists() else False
    recovery=''
    if (folder/'branch-lifecycle-source.json').exists():
        source=read(folder/'branch-lifecycle-source.json')['profile']
        for p in Path('target/cleanup').glob('*/summary.json'):
            info=read(p)
            if info.get('profile')==source and info.get('dataCleaned') and info.get('branchDeleted'):
                recovery=p.parent.name
                cleaned=True
    runs.append([folder.name,len(rows),counts['PASS']+counts['PASSED'],counts['FAIL']+counts['FAILED'],counts['BROKEN'],counts['SKIP']+counts['SKIPPED'],'استرداد مؤكد' if recovery else 'مؤكد' if cleaned else 'غير مؤكد',recovery,'TestNG' if (folder/'testng/testng-results.xml').exists() else 'Allure جزئي'])
    for key,status,ref,reason in rows:
        history[key].setdefault(folder.name,Counter())[status]+=1
        evidence.append([folder.name,key,status,ref,reason])
matrix=[]
for key in sorted(scope):
    cid,step,expected=manual.get(key,('غير مرتبط','',''))
    records=history[key]
    latest=next((r for r in reversed(records) if set(records[r])-{'SKIP','SKIPPED'}),None)
    verdict='لم ينفذ'
    if latest:
        statuses=set(records[latest])
        verdict='فشل' if statuses&{'FAIL','FAILED'} else 'تعذّر التحقق' if 'BROKEN' in statuses else 'جزئي' if statuses&{'SKIP','SKIPPED'} else 'اجتاز التحقق الآلي'
    matrix.append([cid,key.split('.')[-2],step,expected,verdict,latest or '',key,' / '.join(r+' '+str(dict(c)) for r,c in records.items())])
summary=Counter(r[4] for r in matrix)
print(runs,summary,len(scope),len(scope-set(manual)),len(set(history)-scope))
for name,header,rows,widths in [
 ('الجولات',['الجولة','عدد النتائج','نجح','فشل','تعذّر','تخطّي','التنظيف','مرجع الاسترداد','المصدر'],runs,[24,14,12,12,12,12,23,44,20]),
 ('التغطية حسب الحالة',['رقم الحالة','الفئة','خطوات التحقق','المتوقع','آخر تحقق آلي غير متخطى','الجولة','مرجع الأتمتة','سجل المحاولات'],matrix,[20,34,66,60,24,24,65,60]),
 ('أدلة التنفيذ',['الجولة','مرجع الأتمتة','النتيجة','وقت البدء أو مرجع الدليل','نوع الاستثناء'],evidence,[24,75,15,46,45])]:
    sheet=book.create_sheet(name,{'الجولات':0,'التغطية حسب الحالة':1,'أدلة التنفيذ':2}[name])
    sheet.sheet_view.rightToLeft=True
    sheet.freeze_panes='B2'
    sheet.append(header)
    for row in rows:sheet.append(row)
    for col,width in zip('ABCDEFGHI',widths):sheet.column_dimensions[col].width=width
    for row in sheet:
        i=row[0].row
        sheet.row_dimensions[i].height=110 if i>1 and name=='التغطية حسب الحالة' else 49
        for cell in row:
            cell.font=Font(name='Arial',size=11,bold=i==1,color='FFFFFF' if i==1 else '17364B')
            cell.fill=PatternFill('solid',fgColor='12575C' if i==1 else 'FFDEDA' if cell.value in ('فشل','FAIL','FAILED') else 'ECF6F8' if i%2==0 else 'FFFFFF')
            cell.alignment=Alignment(vertical='center',wrap_text=True)
    sheet.auto_filter.ref=sheet.dimensions
book.active=0
book.save(out/'Sales-Manual.xlsx')
assert load_workbook(out/'Sales-Manual.xlsx',read_only=True).worksheets[1].max_row==len(scope)+1
(out/'coverage.json').write_text(json.dumps(dict(summary=summary,runs=runs,methods=matrix),ensure_ascii=False,indent=2),encoding='utf8')
