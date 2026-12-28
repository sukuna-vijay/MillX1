import { runMobileSuite } from './mobile/run-mobile-300.mjs';
import { runWebsiteSuite } from './website/run-website-300.mjs';
import { runSecuritySuite } from './security/run-security-300.mjs';
import { runPerformanceSuite } from './performance/run-performance-300.mjs';
import { generateMasterWorkbook } from './test-cases/generate-excel.mjs';

async function main() {
  const m = await runMobileSuite();
  const w = await runWebsiteSuite();
  const s = await runSecuritySuite();
  const p = await runPerformanceSuite();
  await generateMasterWorkbook();

  const totalFailed = m.failed + w.failed + s.failed + p.failed;
  console.log(`\n=== GRAND TOTAL: ${m.total + w.total + s.total + p.total} checks | Failed: ${totalFailed} ===`);
  if (totalFailed > 0) process.exit(1);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
