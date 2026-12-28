import { runWeb400 } from './web/run-web-400.mjs';
import { runAndroid400 } from './android/run-android-400.mjs';
import { runVulnerabilityScan } from './security/vulnerability-scan.mjs';
import { runLoadTest } from './load/load-test.mjs';
import { writeArtifact } from './config.mjs';

function buildHtmlReport(summary) {
  const { web, android, security, load, generatedAt } = summary;
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <title>MillX E2E, Vulnerability & Load Test Report</title>
  <style>
    body { font-family: system-ui, -apple-system, sans-serif; background: #f8fafc; color: #0f172a; margin: 0; padding: 32px; }
    .wrap { max-width: 1100px; margin: 0 auto; }
    h1 { color: #166534; margin-bottom: 4px; }
    .meta { color: #64748b; margin-bottom: 24px; }
    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; margin-bottom: 28px; }
    .card { background: #fff; border-radius: 16px; padding: 20px; box-shadow: 0 2px 10px rgba(0,0,0,0.06); }
    .num { font-size: 30px; font-weight: 800; margin: 8px 0 4px; }
    .pass { color: #16a34a; }
    .fail { color: #dc2626; }
    .skip { color: #d97706; }
    table { width: 100%; border-collapse: collapse; background: #fff; border-radius: 14px; overflow: hidden; box-shadow: 0 2px 10px rgba(0,0,0,0.05); margin-bottom: 28px; }
    th, td { padding: 12px 14px; text-align: left; border-bottom: 1px solid #e2e8f0; font-size: 14px; }
    th { background: #f1f5f9; font-weight: 700; }
  </style>
</head>
<body>
  <div class="wrap">
    <h1>MillX Complete Test Report</h1>
    <div class="meta">Generated: ${generatedAt}</div>

    <div class="grid">
      <div class="card">
        <div>Web E2E (Selenium)</div>
        <div class="num pass">${web.passed} / ${web.total}</div>
        <div>Failed: <span class="fail">${web.failed}</span> • ${web.durationMs}ms</div>
      </div>
      <div class="card">
        <div>Android E2E (Appium)</div>
        <div class="num ${android.skipped ? 'skip' : 'pass'}">${android.passed} / ${android.total}</div>
        <div>Failed: ${android.failed} • Skipped: ${android.skipped || 0}</div>
      </div>
      <div class="card">
        <div>Vulnerability Scan</div>
        <div class="num ${security.failed ? 'fail' : 'pass'}">${security.passed} / ${security.total}</div>
        <div>Failed: ${security.failed} • ${security.durationMs}ms</div>
      </div>
      <div class="card">
        <div>Load Test</div>
        <div class="num ${load.totalErrors ? 'fail' : 'pass'}">${load.totalRequests} reqs</div>
        <div>Errors: ${load.totalErrors} • ${load.durationMs}ms</div>
      </div>
    </div>

    <h2>Vulnerability Scan Findings</h2>
    <table>
      <thead><tr><th>Check</th><th>Category</th><th>Status</th><th>Detail</th></tr></thead>
      <tbody>
        ${security.findings.map((f) => `<tr><td>${f.name}</td><td>${f.category}</td><td class="${f.status === 'PASS' ? 'pass' : 'fail'}">${f.status}</td><td>${f.detail}</td></tr>`).join('')}
      </tbody>
    </table>

    <h2>Load Test Results</h2>
    <table>
      <thead><tr><th>Target</th><th>Requests</th><th>Errors</th><th>RPS</th><th>p50 (ms)</th><th>p95 (ms)</th></tr></thead>
      <tbody>
        ${load.results.map((r) => `<tr><td>${r.name}</td><td>${r.totalRequests}</td><td>${r.errors}</td><td>${r.rps}</td><td>${r.latencyMs.p50}</td><td>${r.latencyMs.p95}</td></tr>`).join('')}
      </tbody>
    </table>
  </div>
</body>
</html>`;
}

async function main() {
  const web = await runWeb400();
  const android = await runAndroid400();
  const security = await runVulnerabilityScan();
  const load = await runLoadTest();

  const summary = {
    generatedAt: new Date().toISOString(),
    web: { ...web, results: undefined },
    android: { ...android, results: undefined },
    security,
    load,
  };

  writeArtifact('millx-test-summary.json', summary);
  const htmlPath = writeArtifact('millx-test-report.html', buildHtmlReport(summary));
  console.log(`\nArtifacts generated in: ${htmlPath}`);

  if (web.failed > 0 || android.failed > 0 || security.failed > 0) {
    process.exit(1);
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
