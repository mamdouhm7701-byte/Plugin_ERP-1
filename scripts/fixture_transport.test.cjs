// Verify the actual embedded ERP fixture scripts without a browser or external requests.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const root = path.resolve(__dirname, '..');
const sources = ['DealerModelTest/DealerFixtureApi', 'FinancialMovementsTest/FinancialFixtureApi',
  'Invoice/SalesFixtureApi', 'ProductsTest/ProductsFixtureApi', 'Purches/PurchaseFixtureApi',
  'SpecialSalesTest/SpecialSalesFixtureApi', 'StoreTest/StoreFixtureApi', 'TestSupport/BasicDataFixturesApi'];
for (const source of sources) {
  const text = fs.readFileSync(path.join(root, 'src/test/java', source + '.java'), 'utf8');
  const script = text.split('"""')[1];
  const context = script.includes('expectedOrigin');
  async function execute(action, dispatch, foreign = false) {
    let traversals = 0;
    const vm = {$store: {getters: {'app/currentBranch': {id: foreign ? 'foreign' : 'owned'}}, dispatch},
      get currentBranch() { traversals++; return {id: 'owned'}; }};
    const erpVue = {root: () => vm, children: () => []};
    const factory = new Function('erpVue', 'performance', 'location', 'window', 'return function(){' + script + '}');
    // Each offline invocation gets its own browser-like timing store; no global window leaks.
    const command = factory(erpVue, {now: () => 123}, {origin: 'https://offline.invalid'}, {});
    const values = ['get', 'delete'].includes(action) ? {id: 'record'} : {arabicName: 'QA-owned'};
    const args = [action, 'Items', values];
    if (context) args.push('https://offline.invalid', 'owned');
    const result = await new Promise(resolve => command(...args, resolve));
    return {result, traversals};
  }
  test(source + ': cleanup avoids create-only traversal and preserves request identity', async () => {
    const calls = [];
    const dispatch = async (action, args) => {calls.push({action, args}); return {data: {id: 'record'}};};
    for (const action of ['get', 'delete']) {
      const {result, traversals} = await execute(action, dispatch);
      assert.equal(traversals, 0);
      assert.equal(result._fixtureDispatchMs, 0);
    }
    assert.equal(calls[0].action, 'app/get');
    assert.equal(calls[1].action, 'app/delete');
    assert.equal(calls[1].args.id, 'record');
  });
  test(source + ': creates still bind the selected branch and failures retain status', async () => {
    let created;
    const create = await execute('create', async (action, args) => {created = args.data; return {data: {id: 'record'}};});
    assert.equal(created.branchId, 'owned');
    assert.ok(create.traversals > 0);
    const failed = await execute('delete', async () => {throw {response: {status: 403, data: {message: 'forbidden'}}};});
    assert.equal(failed.result.status, 403);
    assert.match(failed.result.error, /forbidden/);
    assert.equal(failed.result._fixtureDispatchMs, 0);
    const applicationFailure = await execute('delete', async () => {throw {status: 400, data: {message: 'record in use'}};});
    assert.equal(applicationFailure.result.status, 400);
    assert.match(applicationFailure.result.error, /record in use/);
  });
  if (context) test(source + ': foreign branch prevents dispatch', async () => {
    let calls = 0;
    const {result} = await execute('delete', async () => {calls++;}, true);
    assert.equal(calls, 0);
    assert.match(result.error, /branch changed/);
    assert.equal(result._fixtureDispatchMs, null);
  });
}
