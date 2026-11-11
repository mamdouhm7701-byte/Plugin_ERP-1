// Runs the ERP process and reuses the workflow's pinned upload-artifact action.
const fs = require('node:fs/promises');
const path = require('node:path');
const {spawn} = require('node:child_process');
const UPLOADER = 'b7c566a772e6b6bfb58ed0dc250532a479d7789f';

function javaArguments(workspace, classpath) {
  return ['-Xmx1536m', '-Dfile.encoding=UTF-8', '-Dreport.mail.enabled=false',
    '-Dallure.report.generate=true', '-Dallure.report.open=false',
    '-cp', [path.join(workspace, 'target/test-classes'), path.join(workspace, 'target/classes'), classpath.trim()].join(path.delimiter),
    'SuiteSupport.GitHubBusinessRun'];
}

async function snapshot(source, destination) {
  await fs.mkdir(destination, {recursive: true});
  for (const name of await fs.readdir(destination)) await fs.unlink(path.join(destination, name));
  let files;
  try { files = await fs.readdir(source, {withFileTypes: true}); }
  catch (error) { if (error.code === 'ENOENT') return false; throw error; }
  const recent = await Promise.all(files.filter(file => file.isFile() && /^browser-\d+\.jpg$/.test(file.name))
    .map(async file => ({name: file.name, time: (await fs.stat(path.join(source, file.name))).mtimeMs})));
  const names = new Set(['state.json']);
  for (const frame of recent.sort((a, b) => b.time - a.time).slice(0, 8)) {
    names.add(frame.name);
    names.add(frame.name.replace('.jpg', '.json'));
  }
  for (const file of files) {
    if (!file.isFile() || !names.has(file.name)) continue;
    await fs.copyFile(path.join(source, file.name), path.join(destination, file.name));
  }
  return (await fs.readdir(destination)).includes('state.json');
}

function run(command, args, env, timeout = 0) {
  return new Promise((resolve, reject) => {
    const child = spawn(command, args, {env, stdio: 'inherit'});
    const timer = timeout ? setTimeout(() => child.kill('SIGKILL'), timeout) : null;
    child.once('error', error => {clearTimeout(timer); reject(error);});
    child.once('close', code => {clearTimeout(timer); resolve(code ?? 1);});
  });
}

async function main() {
  const workspace = process.env.GITHUB_WORKSPACE;
  const runId = process.env.GITHUB_RUN_ID;
  const attempt = process.env.GITHUB_RUN_ATTEMPT;
  if (!workspace || !/^\d+$/.test(runId || '') || !/^\d+$/.test(attempt || '')) throw Error('Missing workflow identity');
  const source = path.join(workspace, 'target/github-live-preview');
  const staging = path.join(process.env.RUNNER_TEMP, `erp-preview-${runId}-${attempt}`);
  // GitHub pre-downloads the upload action used by the final preservation step.
  const uploader = path.join(path.dirname(process.env.RUNNER_WORKSPACE || path.dirname(workspace)), '_actions/actions/upload-artifact', UPLOADER, 'dist/upload/index.js');
  let available = process.env.ERP_PRIVATE_REPOSITORY === 'true';
  try { await fs.access(uploader); }
  catch { available = false; console.log('::warning::Visual upload action unavailable. Final artifacts will preserve the preview.'); }
  const uploadEnvironment = {...process.env,
    INPUT_NAME: `erp-live-preview-${runId}-${attempt}`, INPUT_PATH: staging,
    'INPUT_RETENTION-DAYS': '1', INPUT_OVERWRITE: 'true',
    'INPUT_IF-NO-FILES-FOUND': 'ignore', 'INPUT_COMPRESSION-LEVEL': '1',
    'INPUT_INCLUDE-HIDDEN-FILES': 'false'};
  for (const name of Object.keys(uploadEnvironment)) {
    if (name.startsWith('REPORT_MAIL_') || name.startsWith('REPORT_DRIVE_')) delete uploadEnvironment[name];
  }
  const publish = async () => {
    if (!available) return;
    try {
      if (await snapshot(source, staging)) {
        const code = await run(process.execPath, [uploader], uploadEnvironment, 45000);
        if (code !== 0) console.log('::warning::Visual snapshot upload failed. Tests continue.');
      }
    } catch { console.log('::warning::Visual snapshot is temporarily unavailable.'); }
  };
  let publishing = false;
  const timer = setInterval(async () => {
    if (publishing) return;
    publishing = true;
    try { await publish(); } finally { publishing = false; }
  }, 15000);
  let code = 1;
  try {
    const classpath = await fs.readFile(path.join(workspace, 'target/github-classpath.txt'), 'utf8');
    code = await run('java', javaArguments(workspace, classpath), {...process.env, ERP_LIVE_PREVIEW_DIR: available ? source : ''});
  } finally {
    clearInterval(timer);
    while (publishing) await new Promise(resolve => setTimeout(resolve, 100));
    await publish();
  }
  process.exitCode = code;
}

module.exports = {javaArguments, snapshot};
if (require.main === module) main().catch(() => {
  console.error('::error::ERP visual runner could not start. Review workflow setup.');
  process.exitCode = 1;
});
