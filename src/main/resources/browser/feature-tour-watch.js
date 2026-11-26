// Close only ERP's optional feature tour, including while Selenium is waiting.
return (() => {
  const key = '__erpAutomationFeatureTour';
  if (window[key]?.version === 1) return window[key].tick();
  const selector = '.introjs-tooltip.plugin-tour-tooltip';
  const visible = element => element?.isConnected && element.getClientRects().length > 0
    && getComputedStyle(element).display !== 'none'
    && getComputedStyle(element).visibility !== 'hidden';
  const available = element => visible(element) && !element.disabled
    && element.getAttribute('aria-disabled') !== 'true';
  let timer = null, active = null, started = 0, lastAction = '';
  const tick = () => {
    if (timer !== null) { clearTimeout(timer); timer = null; }
    const tour = [...document.querySelectorAll(selector)].find(visible);
    if (!tour) { active = null; lastAction = ''; return false; }
    if (active !== tour) {
      active = tour; started = performance.now(); lastAction = '';
    }
    // A broken tour stays visible as failure evidence; never spin indefinitely.
    if (performance.now() - started >= 5000) return true;
    const close = [...tour.querySelectorAll('.introjs-skipbutton')].find(available);
    const next = [...tour.querySelectorAll(
      '.introjs-nextbutton:not(.introjs-hidden):not(.introjs-disabled)')].find(available);
    const button = close || next;
    const step = tour.querySelector('.introjs-tooltiptext')?.textContent ?? tour.textContent;
    const action = (close ? 'close:' : 'next:') + step;
    if (button && action !== lastAction) {
      lastAction = action;
      // Fire the tour control's own handler, even when scroll lock puts it off-screen.
      // Intro.js performs its normal exit/complete cleanup; no DOM removal or storage edits.
      button.click();
    }
    timer = setTimeout(tick, 50);
    return [...document.querySelectorAll(selector)].some(visible);
  };
  const touchesTour = node => node?.nodeType === 1
    && (node.matches(selector) || node.closest(selector) || node.querySelector(selector));
  const observer = new MutationObserver(records => {
    if (timer === null && records.some(record => touchesTour(record.target)
      || [...record.addedNodes, ...record.removedNodes].some(touchesTour))) tick();
  });
  observer.observe(document.documentElement || document, {
    subtree: true, childList: true, characterData: true, attributes: true,
    attributeFilter: ['class', 'style', 'disabled', 'aria-disabled']
  });
  window[key] = { version: 1, tick, observer };
  return tick();
})();
