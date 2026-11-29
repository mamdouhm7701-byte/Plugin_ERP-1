import { spawn, type ChildProcessWithoutNullStreams } from 'node:child_process';
import { createInterface } from 'node:readline';
import { readFileSync } from 'node:fs';
import { resolve, delimiter } from 'node:path';
import { fileURLToPath } from 'node:url';
import { randomUUID } from 'node:crypto';

export const repoRoot = resolve(fileURLToPath(new URL('../..', import.meta.url)));
export class WorkerError extends Error {
  constructor(readonly stage: string, readonly failureClass: string, message: string) { super(message); }
}

export class Worker {
  private process: ChildProcessWithoutNullStreams;
  private pending = new Map<string, { resolve: (result: unknown) => void; reject: (error: Error) => void }>();
  private queue: Promise<unknown> = Promise.resolve();
  private closed = false;

  constructor() {
    const dependencies = readFileSync(resolve(repoRoot, 'mcp/build/classpath.txt'), 'utf8').trim();
    const classpath = [resolve(repoRoot, 'mcp/build'), resolve(repoRoot, 'target/classes'), dependencies].join(delimiter);
    this.process = spawn(process.env.JAVA ?? 'java', ['-cp', classpath, 'ErpWorker'], {
      cwd: repoRoot, windowsHide: true, stdio: 'pipe',
    });
    // Driver and ERP diagnostics can contain credentials. Never forward or persist them.
    this.process.stderr.resume();
    createInterface({ input: this.process.stdout }).on('line', line => {
      try {
        const response = JSON.parse(line);
        const pending = this.pending.get(response.id);
        if (!pending) return;
        this.pending.delete(response.id);
        if (response.error) pending.reject(new WorkerError(response.stage, response.failureClass, response.error));
        else pending.resolve(response.result);
      } catch { /* Non-protocol library output is intentionally discarded. */ }
    });
    this.process.on('error', () => this.close());
    this.process.on('exit', () => this.close());
  }

  call(action: string, values: Record<string, unknown> = {}): Promise<unknown> {
    const operation = this.queue.then(() => this.send(action, values));
    this.queue = operation.catch(() => undefined);
    return operation;
  }

  private send(action: string, values: Record<string, unknown>): Promise<unknown> {
    if (this.closed) return Promise.reject(new Error('ERP session ended. Reconnect the account.'));
    const id = randomUUID();
    return new Promise((resolveResult, reject) => {
      const timer = setTimeout(() => {
        // A timed-out write is uncertain. End the worker and require a fresh inspection after reconnect.
        this.close();
      }, 120_000);
      this.pending.set(id, {
        resolve: result => { clearTimeout(timer); resolveResult(result); },
        reject: error => { clearTimeout(timer); reject(error); },
      });
      this.process.stdin.write(JSON.stringify({ id, action, ...values }) + '\n');
    });
  }

  close() {
    if (this.closed) return;
    this.closed = true;
    this.process.stdin.end();
    const killTimer = setTimeout(() => this.process.kill(), 125_000);
    killTimer.unref();
    this.process.once('exit', () => clearTimeout(killTimer));
    for (const request of this.pending.values()) request.reject(new Error('ERP session ended. Reconnect and inspect before retrying any write.'));
    this.pending.clear();
  }
}
