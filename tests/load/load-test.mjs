import { CONFIG, writeArtifact } from '../config.mjs';

function percentile(sorted, p) {
  if (sorted.length === 0) return 0;
  const idx = Math.min(sorted.length - 1, Math.floor((p / 100) * sorted.length));
  return sorted[idx];
}

async function runTargetLoad(name, url, concurrency, totalRequests) {
  const latencies = [];
  let success = 0;
  let errors = 0;
  let completed = 0;
  const tStart = Date.now();

  async function worker() {
    while (true) {
      const i = completed++;
      if (i >= totalRequests) break;
      const t0 = performance.now();
      try {
        const res = await fetch(url);
        await res.text();
        if (res.ok) success++;
        else errors++;
      } catch {
        errors++;
      } finally {
        latencies.push(performance.now() - t0);
      }
    }
  }

  await Promise.all(Array.from({ length: concurrency }, () => worker()));
  const totalMs = Math.max(1, Date.now() - tStart);
  latencies.sort((a, b) => a - b);

  return {
    name,
    url,
    concurrency,
    totalRequests,
    success,
    errors,
    errorRatePct: Number(((errors / totalRequests) * 100).toFixed(2)),
    rps: Number(((totalRequests / totalMs) * 1000).toFixed(2)),
    durationMs: totalMs,
    latencyMs: {
      min: Number((latencies[0] || 0).toFixed(2)),
      p50: Number(percentile(latencies, 50).toFixed(2)),
      p95: Number(percentile(latencies, 95).toFixed(2)),
      p99: Number(percentile(latencies, 99).toFixed(2)),
      max: Number((latencies[latencies.length - 1] || 0).toFixed(2)),
    },
  };
}

export async function runLoadTest() {
  const concurrency = Number(process.env.LOAD_CONCURRENCY || 20);
  const requestsPerEndpoint = Number(process.env.LOAD_REQUESTS || 200);
  const startedAt = Date.now();

  const targets = [
    { name: 'Web Frontend Root', url: `${CONFIG.webUrl}/` },
    { name: 'API: Machine List', url: `${CONFIG.apiBaseUrl}/user/machine_list.php` },
    { name: 'API: Product Prices', url: `${CONFIG.apiBaseUrl}/user/prices.php` },
    { name: 'API: Stock List', url: `${CONFIG.apiBaseUrl}/user/stock_list.php` },
  ];

  const results = [];
  for (const t of targets) {
    results.push(await runTargetLoad(t.name, t.url, concurrency, requestsPerEndpoint));
  }

  const totalErrors = results.reduce((acc, r) => acc + r.errors, 0);
  const summary = {
    suite: 'MillX Load & Performance Test',
    concurrency,
    requestsPerEndpoint,
    totalRequests: results.length * requestsPerEndpoint,
    totalErrors,
    durationMs: Date.now() - startedAt,
    status: totalErrors === 0 ? 'PASS' : 'WARN',
    results,
  };

  writeArtifact('load-test-report.json', summary);
  console.log(`[LOAD] Total Requests: ${summary.totalRequests}, Errors: ${totalErrors}, Duration: ${summary.durationMs}ms`);
  return summary;
}

if (process.argv[1] && process.argv[1].endsWith('load-test.mjs')) {
  runLoadTest()
    .then(() => process.exit(0))
    .catch((e) => {
      console.error(e);
      process.exit(1);
    });
}
