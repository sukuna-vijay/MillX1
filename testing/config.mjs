import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

function resolveFirstExisting(candidates) {
  for (const c of candidates) {
    const abs = path.resolve(__dirname, c);
    if (fs.existsSync(abs)) return abs;
  }
  return path.resolve(__dirname, candidates[0]);
}

export const PATHS = {
  testingRoot: __dirname,
  reportsDir: path.resolve(__dirname, 'reports'),
  testCasesDir: path.resolve(__dirname, 'test-cases'),
  webRoot: resolveFirstExisting(['..', '../web']),
  androidRoot: resolveFirstExisting(['../../MillX/froentend', '../froentend']),
  backendRoot: resolveFirstExisting(['../../MillX/backend/millx_api', '../backend/millx_api']),
};

export const ENV = {
  webUrl: process.env.MILLX_WEB_URL || 'http://127.0.0.1:5173',
  apiBaseUrl: process.env.MILLX_API_URL || 'http://127.0.0.1/millx_api',
  chromeBinary: process.env.CHROME_BINARY || '',
  chromedriverPath: process.env.CHROMEDRIVER_PATH || '',
};

export function saveSuiteReport(filename, report) {
  fs.mkdirSync(PATHS.reportsDir, { recursive: true });
  const target = path.join(PATHS.reportsDir, filename);
  fs.writeFileSync(target, JSON.stringify(report, null, 2), 'utf8');
  return target;
}

export function loadSuiteReport(filename) {
  const target = path.join(PATHS.reportsDir, filename);
  if (!fs.existsSync(target)) return null;
  return JSON.parse(fs.readFileSync(target, 'utf8'));
}
