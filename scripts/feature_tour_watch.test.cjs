// Exercise the exact browser watcher with a deterministic DOM/event loop, without ERP access.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const script = fs.readFileSync(path.join(__dirname,
  '../src/main/resources/browser/feature-tour-watch.js'), 'utf8');
const selector = '.introjs-tooltip.plugin-tour-tooltip';

function fixture() {
  let now = 0, serial = 0, callback, tour = null;
  const timers = new Map(), clicks = [];
  const state = {observers: 0, locked: false, businessClicks: 0};
  const root = {nodeType: 1, matches: () => false, closest: () => null,
    querySelector: s => s === selector ? tour : null};
  const document = {documentElement: root,
    querySelectorAll: s => {assert.equal(s, selector); return tour ? [tour] : [];}};
  const context = vm.createContext({window: {}, document,
    getComputedStyle: element => element.style,
    performance: {now: () => now},
    setTimeout: (fn, delay) => {const id = ++serial; timers.set(id, {fn, at: now + delay}); return id;},
    clearTimeout: id => timers.delete(id),
    MutationObserver: class {
      constructor(fn) { callback = fn; state.observers++; }
      observe(target, options) {
        assert.equal(target, root); assert.equal(options.subtree, true);
      }
    }});
  const install = () => vm.runInContext('(function(){' + script + '})()', context);
  const notify = (target, addedNodes = [], removedNodes = []) =>
    callback?.([{target, addedNodes, removedNodes}]);
  const advance = milliseconds => {
    const end = now + milliseconds;
    let runs = 0;
    while (true) {
      const due = [...timers].filter(([, value]) => value.at <= end)
        .sort((a, b) => a[1].at - b[1].at)[0];
      if (!due) break;
      assert.ok(++runs < 1000, 'watcher did not settle');
      now = due[1].at; timers.delete(due[0]); due[1].fn();
    }
    now = end;
  };
  function show({steps = 2, transition = 0, hidden = false, stuck = false, offscreen = false} = {}) {
    let step = 1;
    const current = {nodeType: 1, isConnected: true,
      style: {display: hidden ? 'none' : 'block', visibility: 'visible'},
      getClientRects: () => hidden ? [] : [{top: offscreen ? -5000 : 10}],
      matches: s => s === selector, closest: s => s === selector ? current : null,
      querySelector: s => s === '.introjs-tooltiptext' ? {textContent: 'feature ' + step} : null,
      querySelectorAll: s => {
        if (s === '.introjs-skipbutton') return [close];
        assert.equal(s, '.introjs-nextbutton:not(.introjs-hidden):not(.introjs-disabled)');
        return step < steps ? [next] : [];
      }};
    function button(name, available, action) {
      return {isConnected: true, disabled: false,
        style: {get display() { return available() ? 'block' : 'none'; }, visibility: 'visible'},
        getClientRects: () => available() ? [{top: offscreen ? -5000 : 10}] : [],
        getAttribute: () => null,
        click: () => {clicks.push(name); action();}};
    }
    const close = button('close', () => step === steps, () => {
      if (stuck) return;
      current.isConnected = false; tour = null; state.locked = false;
      notify(root, [], [current]);
    });
    const next = button('next', () => step < steps, () => {
      if (stuck) return;
      const change = () => {step++; notify(current);};
      if (transition) context.setTimeout(change, transition); else change();
    });
    tour = current; state.locked = true; notify(root, [current]);
    return {reveal: () => {hidden = false; current.style.display = 'block'; notify(current);}};
  }
  return {install, show, advance, state, clicks, timers,
    active: () => !!tour,
    ordinaryMutation: () => notify({nodeType: 1, matches: () => false,
      closest: () => null, querySelector: () => null})};
}

test('absence does not start a timer; repeated installation keeps one document observer', () => {
  const f = fixture();
  assert.equal(f.install(), false);
  assert.equal(f.install(), false);
  assert.equal(f.state.observers, 1);
  assert.equal(f.timers.size, 0);
  f.ordinaryMutation();
  assert.equal(f.timers.size, 0);
});

test('a tour appearing later closes while no further WebDriver command is issued', () => {
  const f = fixture(); f.install(); f.advance(2000); f.show(); f.advance(300);
  assert.deepEqual(f.clicks, ['next', 'close']);
  assert.equal(f.active(), false); assert.equal(f.state.locked, false);
});

test('one-step tour closes directly', () => {
  const f = fixture(); f.install(); f.show({steps: 1}); f.advance(100);
  assert.deepEqual(f.clicks, ['close']);
});

test('a slow UI transition is awaited without duplicate Next clicks', () => {
  const f = fixture(); f.install(); f.show({transition: 600}); f.advance(500);
  assert.deepEqual(f.clicks, ['next']);
  f.advance(500);
  assert.deepEqual(f.clicks, ['next', 'close']); assert.equal(f.active(), false);
});

test('offscreen tour controls close through their own handlers without scrolling', () => {
  const f = fixture(); f.install(); f.show({offscreen: true}); f.advance(300);
  assert.deepEqual(f.clicks, ['next', 'close']); assert.equal(f.state.locked, false);
});

test('hidden tour is observed when its style later becomes visible', () => {
  const f = fixture(); f.install(); const tour = f.show({hidden: true}); f.advance(100);
  assert.deepEqual(f.clicks, []);
  tour.reveal(); f.advance(300);
  assert.deepEqual(f.clicks, ['next', 'close']);
});

test('same-content tours on later SPA screens are independently closed', () => {
  const f = fixture(); f.install();
  for (let i = 0; i < 3; i++) {f.show(); f.advance(300);}
  assert.deepEqual(f.clicks, ['next', 'close', 'next', 'close', 'next', 'close']);
  assert.equal(f.state.observers, 1);
});

test('a replaced route tooltip is reacquired', () => {
  const f = fixture(); f.install(); f.show({stuck: true}); f.advance(100);
  f.show(); f.advance(300);
  assert.deepEqual(f.clicks, ['next', 'next', 'close']); assert.equal(f.active(), false);
});

test('a stuck tour retains evidence and stops timers at the five-second bound', () => {
  const f = fixture(); f.install(); f.show({stuck: true}); f.advance(6000);
  assert.deepEqual(f.clicks, ['next']); assert.equal(f.active(), true);
  assert.equal(f.timers.size, 0); assert.equal(f.install(), true);
  assert.deepEqual(f.clicks, ['next']);
});

test('ordinary dialogs and preferences are untouched', () => {
  const f = fixture(); f.install(); f.show(); f.advance(300); f.ordinaryMutation();
  assert.equal(f.state.businessClicks, 0);
  // The context intentionally provides no storage or private application/tour API.
  assert.equal(f.state.locked, false);
});
