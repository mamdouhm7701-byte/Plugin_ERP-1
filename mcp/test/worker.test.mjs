import { test } from 'node:test';
import assert from 'node:assert/strict';
import { Worker, WorkerError } from '../dist/worker.js';

test('real Java worker frames success and error replies as single JSON lines', { timeout: 15_000 }, async t => {
  const worker = new Worker();
  t.after(() => worker.close());
  const result = await worker.call('health');
  assert.equal(result.status, 'ready');
  assert.equal(result.sample, 'السطر الأول\nالسطر الثاني');
  await assert.rejects(worker.call('inspect'), error => {
    assert.ok(error instanceof WorkerError);
    assert.equal(error.stage, 'starting');
    assert.equal(error.failureClass, 'IllegalStateException');
    return true;
  });
});
