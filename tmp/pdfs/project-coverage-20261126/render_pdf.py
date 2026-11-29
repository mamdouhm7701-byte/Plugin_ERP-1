from pathlib import Path
from playwright.sync_api import sync_playwright
root=Path.cwd()
src=root/'tmp/pdfs/project-coverage-20261126/coverage.html'
out=root/'output/pdf/ERP_Project_Coverage_AR_2026-11-26.pdf'
with sync_playwright() as p:
 b=p.chromium.launch(executable_path='C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',headless=True)
 page=b.new_page()
 page.goto(src.as_uri(),wait_until='load')
 page.evaluate('document.fonts.ready')
 page.pdf(path=str(out),format='A4',print_background=True,prefer_css_page_size=True,display_header_footer=True,header_template='<span></span>',footer_template='<div style="width:100%;text-align:center;font-size:8px;color:#64748b;font-family:Tahoma"><span class="pageNumber"></span> / <span class="totalPages"></span></div>',outline=True,tagged=True)
 b.close()
import fitz
pdf=fitz.open(out)
print({'pages':len(pdf),'bytes':out.stat().st_size,'blank_pages':[i+1 for i,p in enumerate(pdf) if not p.get_text().strip()]})
for n in sorted(set([0,1,2,5,15,len(pdf)//2,len(pdf)-10,len(pdf)-2,len(pdf)-1])):
 pdf[n].get_pixmap(matrix=fitz.Matrix(1,1)).save(str(src.parent/f'page-{n+1}.png'))
