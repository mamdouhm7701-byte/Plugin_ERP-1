// Offline tests of the ACTUAL embedded interception code. No browser, ERP session or network.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const source = fs.readFileSync(path.join(__dirname, 'java/Purches/CostV2InterruptedPurchaseTest.java'), 'utf8');
const scripts = [...source.matchAll(/"""([\s\S]*?)"""/g)].map(m => new Function(m[1]));
assert.equal(scripts.length, 2, 'Installation and restoration scripts must be reviewed if changed');
const [install, restore] = scripts;
const native = {url:'Purchases', data:{notes:'COST_V2_TEST-owned', storeId:'store', lines:[{itemId:'item'}]}};
let passed = 0;
function setup(boundary, reject) {
  const calls = [];
  const store = {getters:{'app/currentBranch':{id:'branch'}}, dispatch(action, payload) {
    calls.push({action,payload});
    return reject ? Promise.reject({status:403}) : Promise.resolve({id:'owned-created'});
  }};
  global.window = {};
  global.erpVue = {root:()=>({$store:store})};
  install('COST_V2_TEST-owned','store','item','branch',boundary);
  return {store,calls};
}
async function check(label, run) { await run(); passed++; process.stdout.write('PASS '+label+'\n'); }
(async()=>{
  await check('before-dispatch loss sends no request', async()=>{
    const {store,calls}=setup('BEFORE_DISPATCH');
    await assert.rejects(store.dispatch('app/create',native),/before dispatch/);
    assert.equal(calls.length,0);assert.equal(window.__costInterrupted.matched,1);
    assert.equal(window.__costInterrupted.committed,0);restore();
  });
  await check('after-commit loss hides success but sends exactly once', async()=>{
    const {store,calls}=setup('AFTER_COMMIT');
    await assert.rejects(store.dispatch('app/create',native),/after commit/);
    assert.equal(calls.length,1);assert.equal(window.__costInterrupted.dispatched,1);
    assert.equal(window.__costInterrupted.committed,1);restore();
  });
  await check('a second owned submission never reaches backend', async()=>{
    const {store,calls}=setup('AFTER_COMMIT');
    await assert.rejects(store.dispatch('app/create',native));
    await assert.rejects(store.dispatch('app/create',native),/resubmission blocked/);
    assert.equal(calls.length,1);assert.equal(window.__costInterrupted.matched,2);restore();
  });
  await check('foreign requests pass through untouched', async()=>{
    const {store,calls}=setup('BEFORE_DISPATCH');
    const foreign={url:'Purchases',data:{...native.data,notes:'not-owned'}};
    assert.deepEqual(await store.dispatch('app/create',foreign),{id:'owned-created'});
    assert.equal(calls[0].payload,foreign);assert.equal(window.__costInterrupted.matched,0);restore();
  });
  await check('owned marker with wrong master identity fails closed', async()=>{
    const {store,calls}=setup('AFTER_COMMIT');
    await assert.rejects(store.dispatch('app/create',{...native,data:{...native.data,storeId:'foreign'}}),/scope differs/);
    assert.equal(calls.length,0);restore();
  });
  await check('wrong branch cannot install a hook', async()=>{
    const {store}=setup('AFTER_COMMIT');restore();
    assert.throws(()=>install('COST_V2_TEST-owned','store','item','foreign','AFTER_COMMIT'),/branch differs/);
    assert.equal(store.__costInterruptedOriginal,undefined);
  });
  await check('branch drift after installation cannot dispatch an owned write', async()=>{
    const {store,calls}=setup('AFTER_COMMIT');store.getters['app/currentBranch'].id='foreign';
    await assert.rejects(store.dispatch('app/create',native),/branch changed/);
    assert.equal(calls.length,0);restore();
  });
  await check('server denial never becomes a committed response-loss case', async()=>{
    const {store,calls}=setup('AFTER_COMMIT',true);
    await assert.rejects(store.dispatch('app/create',native),e=>e.status===403);
    assert.equal(calls.length,1);assert.equal(window.__costInterrupted.committed,0);restore();
  });
  await check('restoration removes interception before reconciliation reads', async()=>{
    const {store,calls}=setup('BEFORE_DISPATCH');restore();
    assert.equal(store.__costInterruptedOriginal,undefined);
    await store.dispatch('app/create',native);assert.equal(calls.length,1);
  });
  process.stdout.write('Offline hook contracts passed: '+passed+'\n');
})().catch(error=>{process.stderr.write(String(error.stack)+'\n');process.exitCode=1;});
