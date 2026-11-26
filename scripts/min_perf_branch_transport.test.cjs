// MIN-PERF-D1: execute the actual embedded branch cleanup command with an in-memory service.
const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const source = fs.readFileSync(path.join(__dirname, '../src/test/java/SuiteSupport/BusinessBranchCleanup.java'), 'utf8');
const script = source.split('"""')[1];

async function execute(mode) {
  const calls = [];
  let stored = {id: 'owned', arabicName: 'QA-owner', englishName: 'QA-owner', isMaster: false};
  if (mode === 'foreign') stored.arabicName = 'foreign';
  const dispatch = async (action, payload) => {
    calls.push({action, payload});
    if (mode === 'read-failure') throw {status: 403, message: 'read forbidden'};
    if (action === 'app/delete') {
      if (mode === 'delete-failure') throw {status: 500, message: 'delete failed'};
      stored = null;
    } else if (!stored && mode === 'absent-404') throw {status: 404};
    return stored;
  };
  let tick = 0;
  const command = new Function('erpVue', 'performance', 'return function(){' + script + '}')(
    {root: () => ({$store: {dispatch}})}, {now: () => tick++});
  const result = await new Promise(resolve => command('owned', 'QA-owner', resolve));
  return {calls, result};
}

for (const mode of ['normal', 'absent-404']) {
  test('timing preserves exact get/delete/readback sequence: ' + mode, async () => {
    const {calls, result} = await execute(mode);
    assert.equal(result.status, 'DELETED');
    assert.deepEqual(calls.map(call => call.action), ['app/get', 'app/delete', 'app/get']);
    assert.deepEqual(result._performanceRequests.map(row => row.action), ['get', 'delete', 'get']);
    assert.ok(result._performanceRequests.every(row => row.milliseconds >= 0));
    assert.equal(result._performanceRequests[2].failed, mode === 'absent-404');
  });
}
for (const [mode, expected, requests] of [
  ['foreign', 'OWNERSHIP_REFUSED', 1],
  ['read-failure', 'READ_REFUSED', 1],
  ['delete-failure', 'DELETE_REFUSED', 2],
]) {
  test('timing retains refusal and never adds mutations: ' + mode, async () => {
    const {calls, result} = await execute(mode);
    assert.equal(result.status, expected);
    assert.equal(calls.length, requests);
    assert.equal(result._performanceRequests.length, requests);
    assert.equal(calls.filter(call => call.action === 'app/delete').length, mode === 'delete-failure' ? 1 : 0);
    if (mode !== 'foreign') assert.equal(result._performanceRequests.at(-1).failed, true);
  });
}

const preparation = fs.readFileSync(path.join(__dirname, '../src/test/java/SuiteSupport/BusinessBranchPreparation.java'), 'utf8');
for (const action of ['create', 'get']) {
  const commandSource = preparation.split('"""').find(block => block.includes('_performanceRequests') && block.includes("action:'" + action + "'"));
  for (const failed of [false, true]) {
    test('branch preparation dispatch sample: ' + action + ', failed=' + failed, async () => {
      const calls = [];
      const dispatch = async (method, payload) => {
        calls.push({method, payload});
        if (failed) throw {response: {status: 500, data: {message: 'failure'}}};
        return {data: {id: 'owned'}};
      };
      let tick = 0;
      const command = new Function('erpVue', 'performance', 'return function(){' + commandSource + '}')(
        {root: () => ({$store: {dispatch}})}, {now: () => tick++});
      const result = await new Promise(resolve => command(action === 'create' ? {arabicName: 'QA-owner'} : 'owned', resolve));
      assert.equal(calls.length, 1);
      assert.equal(calls[0].method, 'app/' + action);
      assert.equal(result._performanceRequests.length, 1);
      assert.equal(result._performanceRequests[0].action, action);
      assert.equal(result._performanceRequests[0].failed, failed);
      if (failed) assert.ok(result.error);
      else if (action === 'create') assert.equal(result.id, 'owned');
      else assert.equal(result.value.id, 'owned');
    });
  }
}
