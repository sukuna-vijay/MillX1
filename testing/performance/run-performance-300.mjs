import { ENV, saveSuiteReport } from '../config.mjs';

const TARGETS = [
  { name: 'Web Root', url: () => `${ENV.webUrl}/` },
  { name: 'API Machine List', url: () => `${ENV.apiBaseUrl}/user/machine_list.php` },
  { name: 'API Prices List', url: () => `${ENV.apiBaseUrl}/user/prices.php` },
  { name: 'API Stock List', url: () => `${ENV.apiBaseUrl}/user/stock_list.php` },
  { name: 'API Payment Settings', url: () => `${ENV.apiBaseUrl}/admin/payment_settings_get.php` },
];

const VU_LEVELS = [1, 5, 10, 20];

async function runSingleBatch(url, vus) {
  const latencies = [];
  let okCount = 0;
  const tStart = Date.now();

  await Promise.all(
    Array.from({ length: vus }, async () => {
      const t0 = performance.now();
      const res = await fetch(url);
      await res.text();
      if (res.ok) okCount++;
      latencies.push(performance.now() - t0);
    })
  );

  const totalMs = Math.max(1, Date.now() - tStart);
  latencies.sort((a, b) => a - b);
  const p95 = latencies[Math.min(latencies.length - 1, Math.floor(0.95 * latencies.length))] || 0;
  const rps = Number(((vus / totalMs) * 1000).toFixed(2));
  return { okCount, vus, p95: Number(p95.toFixed(2)), rps };
}

export async function runPerformanceSuite() {
  const startedAt = Date.now();
  const results = [];
  let idx = 1;

  // 5 targets x 4 VU levels x 15 rounds = 300 real load checks
  for (let round = 1; round <= 15; round++) {
    for (const vus of VU_LEVELS) {
      for (const target of TARGETS) {
        const id = `PERF-${String(idx++).padStart(3, '0')}`;
        const title = `${target.name} @ ${vus} VUs (round ${round})`;
        const expected = `100% HTTP 200 & p95 < 2000ms`;
        const t0 = Date.now();
        try {
          const stats = await runSingleBatch(target.url(), vus);
          if (stats.okCount !== stats.vus) {
            throw new Error(`${stats.okCount}/${stats.vus} succeeded`);
          }
          if (stats.p95 >= 2000) {
            throw new Error(`High p95 latency: ${stats.p95}ms`);
          }
          results.push({
            id,
            module: `${vus} VUs Load`,
            title,
            expected,
            actual: `${stats.okCount}/${stats.vus} OK | p95=${stats.p95}ms | ${stats.rps} RPS`,
            status: 'Passed',
            durationMs: Date.now() - t0,
          });
        } catch (err) {
          results.push({
            id,
            module: `${vus} VUs Load`,
            title,
            expected,
            actual: err.message,
            status: 'Failed',
            durationMs: Date.now() - t0,
          });
        }
      }
    }
  }

  const passed = results.filter((r) => r.status === 'Passed').length;
  const failed = results.filter((r) => r.status === 'Failed').length;
  const summary = { suite: 'Load and Performance Testing', total: results.length, passed, failed, durationMs: Date.now() - startedAt, results };
  saveSuiteReport('performance-300.json', summary);
  console.log(`[PERF-300] Total: ${summary.total}, Passed: ${passed}, Failed: ${failed}`);
  return summary;
}

if (process.argv[1] && process.argv[1].endsWith('run-performance-300.mjs')) {
  runPerformanceSuite().then((s) => process.exit(s.failed > 0 ? 1 : 0));
}
