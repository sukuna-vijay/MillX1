import fs from 'node:fs';
import path from 'node:path';
import ExcelJS from 'exceljs';
import { PATHS, loadSuiteReport } from '../config.mjs';

const SHEETS = [
  { name: 'Mobile Application Testing', file: 'mobile-300.json' },
  { name: 'Website Testing', file: 'website-300.json' },
  { name: 'Security Testing', file: 'security-300.json' },
  { name: 'Load and Performance Testing', file: 'performance-300.json' },
];

export async function generateMasterWorkbook() {
  fs.mkdirSync(PATHS.testCasesDir, { recursive: true });
  const wb = new ExcelJS.Workbook();
  wb.creator = 'MillX QA Automation';
  wb.created = new Date();

  const summarySheet = wb.addWorksheet('Summary Dashboard');
  summarySheet.views = [{ state: 'frozen', ySplit: 1 }];

  for (const s of SHEETS) {
    const ws = wb.addWorksheet(s.name);
    ws.views = [{ state: 'frozen', ySplit: 1 }];

    ws.columns = [
      { header: 'Test Case ID', key: 'id', width: 15 },
      { header: 'Module', key: 'module', width: 24 },
      { header: 'Test Case Title', key: 'title', width: 52 },
      { header: 'Expected Result', key: 'expected', width: 32 },
      { header: 'Actual Result', key: 'actual', width: 42 },
      { header: 'Status', key: 'status', width: 16 },
      { header: 'Duration (ms)', key: 'durationMs', width: 15 },
    ];

    const headerRow = ws.getRow(1);
    headerRow.font = { bold: true, color: { argb: 'FFFFFFFF' } };
    headerRow.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF2E7D22' } };

    const report = loadSuiteReport(s.file);
    const rows = report?.results || [];
    for (const r of rows) {
      ws.addRow({
        id: r.id,
        module: r.module,
        title: r.title,
        expected: r.expected,
        actual: r.actual,
        status: r.status || 'Not Executed',
        durationMs: r.durationMs ?? 0,
      });
    }

    const lastRow = Math.max(2, rows.length + 1);
    ws.autoFilter = `A1:G${lastRow}`;

    for (let rowIdx = 2; rowIdx <= lastRow; rowIdx++) {
      ws.getCell(`F${rowIdx}`).dataValidation = {
        type: 'list',
        allowBlank: false,
        formulae: ['"Passed,Failed,Blocked,Not Executed"'],
      };
    }

    ws.addConditionalFormatting({
      ref: `F2:F${lastRow}`,
      rules: [
        {
          type: 'cellIs',
          operator: 'equal',
          formulae: ['"Passed"'],
          style: { fill: { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFDCFCE7' } }, font: { color: { argb: 'FF16A34A' }, bold: true } },
        },
        {
          type: 'cellIs',
          operator: 'equal',
          formulae: ['"Failed"'],
          style: { fill: { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FFFEE2E2' } }, font: { color: { argb: 'FFDC2626' }, bold: true } },
        },
      ],
    });
  }

  // Build formula-driven Summary Dashboard
  summarySheet.columns = [
    { header: 'Test Suite', key: 'suite', width: 32 },
    { header: 'Total Cases', key: 'total', width: 14 },
    { header: 'Executed', key: 'executed', width: 14 },
    { header: 'Passed', key: 'passed', width: 14 },
    { header: 'Failed', key: 'failed', width: 14 },
    { header: 'Blocked', key: 'blocked', width: 14 },
    { header: 'Not Executed', key: 'notExec', width: 15 },
    { header: 'Pass %', key: 'passPct', width: 12 },
    { header: 'Execution Progress %', key: 'execPct', width: 22 },
  ];

  const sumHeader = summarySheet.getRow(1);
  sumHeader.font = { bold: true, color: { argb: 'FFFFFFFF' } };
  sumHeader.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF1E6F1D' } };

  SHEETS.forEach((s, i) => {
    const rowNum = i + 2;
    const ref = `'${s.name}'!F2:F301`;
    summarySheet.addRow({
      suite: s.name,
      total: { formula: `COUNTA('${s.name}'!A2:A301)` },
      executed: { formula: `COUNTIF(${ref},"Passed")+COUNTIF(${ref},"Failed")+COUNTIF(${ref},"Blocked")` },
      passed: { formula: `COUNTIF(${ref},"Passed")` },
      failed: { formula: `COUNTIF(${ref},"Failed")` },
      blocked: { formula: `COUNTIF(${ref},"Blocked")` },
      notExec: { formula: `COUNTIF(${ref},"Not Executed")` },
      passPct: { formula: `IF(C${rowNum}=0,0,D${rowNum}/C${rowNum})` },
      execPct: { formula: `IF(B${rowNum}=0,0,C${rowNum}/B${rowNum})` },
    });
    summarySheet.getCell(`H${rowNum}`).numFmt = '0.0%';
    summarySheet.getCell(`I${rowNum}`).numFmt = '0.0%';
  });

  const totalRow = summarySheet.addRow({
    suite: 'TOTAL (ALL SUITES)',
    total: { formula: 'SUM(B2:B5)' },
    executed: { formula: 'SUM(C2:C5)' },
    passed: { formula: 'SUM(D2:D5)' },
    failed: { formula: 'SUM(E2:E5)' },
    blocked: { formula: 'SUM(F2:F5)' },
    notExec: { formula: 'SUM(G2:G5)' },
    passPct: { formula: 'IF(C6=0,0,D6/C6)' },
    execPct: { formula: 'IF(B6=0,0,C6/B6)' },
  });
  totalRow.font = { bold: true };
  summarySheet.getCell('H6').numFmt = '0.0%';
  summarySheet.getCell('I6').numFmt = '0.0%';

  const outPath = path.join(PATHS.testCasesDir, 'Complete_Software_Testing_Suite.xlsx');
  await wb.xlsx.writeFile(outPath);
  console.log(`[EXCEL] Generated 5-sheet workbook: ${outPath}`);
  return outPath;
}

if (process.argv[1] && process.argv[1].endsWith('generate-excel.mjs')) {
  generateMasterWorkbook().catch((e) => {
    console.error(e);
    process.exit(1);
  });
}
