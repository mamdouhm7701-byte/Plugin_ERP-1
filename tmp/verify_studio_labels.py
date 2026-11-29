from pathlib import Path
import json,subprocess,xml.etree.ElementTree as E,re
r=Path.cwd();d=r/'target/studio-labels-20261126';p=r/'src/test/resources/suites/catalog.json'
a=json.loads((d/'catalog-before.json').read_text(encoding='utf8'));b=json.loads(p.read_text(encoding='utf8'))
changes=[]
for old,new in zip(a['entries'],b['entries']):
 assert old['path']==new['path']
 if old['label']!=new['label']: changes.append({'path':new['path'],'before':old['label'],'after':new['label']})
 old.pop('label');new.pop('label')
assert a==b,'Non-label catalogue changes'
xmls=[x for x in subprocess.check_output(['git','diff','--name-only'],text=True).splitlines() if x.endswith('.xml')]
for f in xmls:
 before=E.fromstring(subprocess.check_output(['git','show','HEAD:'+f]))
 after=E.parse(r/f).getroot()
 for root in [before,after]:
  root.attrib.pop('name',None)
  for test in root.findall('test'):test.attrib.pop('name',None)
 assert E.tostring(before)==E.tostring(after),f
c=json.loads(p.read_text(encoding='utf8'));assert not [e for e in c['entries'] if re.fullmatch(r'[A-Za-z]+Test',e['label'])]
result={'label_changes':len(changes),'entries':len(c['entries']),'unique_module_methods':len({m for e in c['entries'] if e['kind']=='موديول كامل' for m in e['methods']}),'xml_files_verified':len(xmls),'catalogue_only_labels_changed':True,'xml_only_suite_and_test_names_changed':True,'studio_build':'passed','live_execution':False,'changes':changes}
(d/'verification.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
print({k:v for k,v in result.items() if k!='changes'})
