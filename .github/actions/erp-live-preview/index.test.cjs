const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs/promises');
const os = require('node:os');
const path = require('node:path');
const {snapshot, javaArguments} = require('./index.cjs');

test('snapshot copies only the preview state, frames and frame timestamps', async t => {
  const root = await fs.mkdtemp(path.join(os.tmpdir(), 'erp-preview-test-'));
  t.after(async () => {
    assert.equal(path.dirname(root), path.resolve(os.tmpdir()));
    await fs.rm(root, {recursive: true, force: true});
  });
  const source = path.join(root, 'source'), destination = path.join(root, 'snapshot');
  await fs.mkdir(source);
  await fs.writeFile(path.join(source, 'state.json'), '{"passed":1}');
  await fs.writeFile(path.join(source, 'browser-17.jpg'), 'image');
  await fs.writeFile(path.join(source, 'browser-17.json'), '{"capturedAt":"now"}');
  await fs.writeFile(path.join(source, 'Login.local.properties'), 'secret');
  await fs.writeFile(path.join(source, 'state.tmp'), 'incomplete');
  await fs.mkdir(path.join(source, 'other'));
  assert.equal(await snapshot(source, destination), true);
  assert.deepEqual((await fs.readdir(destination)).sort(), ['browser-17.jpg', 'browser-17.json', 'state.json']);
  assert.equal(await snapshot(path.join(root, 'missing'), destination), false);
});

test('Java entry keeps platform classpath separation and existing cleanup orchestration', () => {
  const args = javaArguments(path.resolve('workspace'), 'dependency-one' + path.delimiter + 'dependency-two');
  assert.equal(args.at(-1), 'SuiteSupport.GitHubBusinessRun');
  assert.ok(args[args.indexOf('-cp') + 1].includes(path.delimiter + 'dependency-one'));
  assert.ok(args.includes('-Dreport.mail.enabled=false'));
});
