import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));

export const CONFIG = {
  webUrl: process.env.MILLX_WEB_URL || 'http://localhost:5173',
  apiBaseUrl: process.env.MILLX_API_URL || 'http://localhost:5173/millx_api',
  appiumUrl: process.env.APPIUM_URL || 'http://127.0.0.1:4723',
  androidApkPath:
    process.env.ANDROID_APK_PATH ||
    path.resolve(__dirname, '../../MillX/froentend/app/build/outputs/apk/debug/app-debug.apk'),
  androidPackage: 'com.example.millx',
  androidActivity: 'com.example.millx.SplashActivity',
  artifactsDir: path.resolve(__dirname, 'artifacts'),
  userCreds: {
    email: process.env.MILLX_USER_EMAIL || 'senku2450@gmail.com',
    password: process.env.MILLX_USER_PASSWORD || '',
  },
  adminCreds: {
    email: process.env.MILLX_ADMIN_EMAIL || 'vijayjk182005@gmail.com',
    password: process.env.MILLX_ADMIN_PASSWORD || '',
  },
};

export function ensureArtifactsDir() {
  fs.mkdirSync(CONFIG.artifactsDir, { recursive: true });
}

export function writeArtifact(filename, data) {
  ensureArtifactsDir();
  const target = path.join(CONFIG.artifactsDir, filename);
  const content = typeof data === 'string' ? data : JSON.stringify(data, null, 2);
  fs.writeFileSync(target, content, 'utf8');
  return target;
}
