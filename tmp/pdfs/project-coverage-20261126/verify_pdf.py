from pathlib import Path
import json,hashlib,re
import fitz
r=Path.cwd(); out=r/'output/pdf/ERP_Project_Coverage_AR_2026-11-26.pdf'
pdf=fitz.open(out); text=''.join(p.get_text() for p in pdf); compact=re.sub(r'\s+','',text)
cat=json.loads((r/'src/test/resources/suites/catalog.json').read_text(encoding='utf-8-sig'))
keys={k for e in cat['entries'] if e['kind']=='موديول كامل' for k in e['methods']}
missing=[k for k in keys if k not in compact]
print('Missing PDF method identifiers:',len(missing))
assert not missing,missing[:5]
meta=json.loads((r/'tmp/pdfs/project-coverage-20261126/coverage-data.json').read_text(encoding='utf8'))
meta.update(pdf=str(out.relative_to(r)).replace('\\','/'),pages=len(pdf),sha256=hashlib.sha256(out.read_bytes()).hexdigest(),verified_pdf_method_identifiers=len(keys),live_execution=False,baseline_advanced=False)
(r/'output/pdf/ERP_Project_Coverage_AR_2026-11-26.manifest.json').write_text(json.dumps(meta,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
p=r/'docs/project/SYNC_STATE.json'; sync=json.loads(p.read_text(encoding='utf-8-sig'))
sync['coverage_pdf_20261126']={k:meta[k] for k in ['pdf','pages','sha256','head','branch','modules','screens','levels','uniqueMethods','verified_pdf_method_identifiers','live_execution','baseline_advanced']}
p.write_text(json.dumps(sync,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
for file,heading,body in [
 ('CHANGELOG.md','Arabic project coverage PDF','Created a 174-page Arabic RTL PDF inventory of 119 screens, 16 module/activity aggregates, four levels and all 1,506 unique catalogued method families. Includes technical coverage, retained run evidence, registered issues and pending/unimplemented scope. Verified all method identifiers in the rendered PDF and visually sampled layout. No tests or live execution were started. Source fingerprints and document hash are retained in the adjacent manifest; the general analysis baseline is unchanged.'),
 ('DECISION_LOG.md','Coverage inventory is distinct from execution evidence','For the requested complete PDF, count distinct Class#method identities from current module selections. Parameterized invocations and repeated screen membership do not create additional unique families. Present retained execution results separately and mark pending features explicitly; the catalogue is implementation coverage evidence, not a claim that every case passed.')]:
 p=r/'docs/project'/file;s=p.read_text(encoding='utf-8-sig');a,b=s.split('\n',1);p.write_text(a+'\n\n## 2026-11-26 — '+heading+'\n\n'+body+'\n'+b,encoding='utf8')
print('Verified',len(pdf),'pages;',len(keys),'identifiers; metadata recorded.')
