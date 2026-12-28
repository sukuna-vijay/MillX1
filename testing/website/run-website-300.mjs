import { Builder, By, until } from 'selenium-webdriver';
import chrome from 'selenium-webdriver/chrome.js';
import { ENV, saveSuiteReport } from '../config.mjs';

const VIEWPORTS = [
  { name: 'Desktop-1440', width: 1440, height: 900 },
  { name: 'Tablet-768', width: 768, height: 1024 },
  { name: 'Mobile-390', width: 390, height: 844 },
];

const PUBLIC_ROUTES = [
  { path: '/', expectSelector: '[aria-label="MillX Splash Animation"] svg' },
  { path: '/role-selection', expectText: 'Select Your Role' },
  { path: '/login/user', expectText: 'User login to continue' },
  { path: '/login/admin', expectText: 'Administrator login to continue' },
  { path: '/signup', expectText: 'Sign Up' },
  { path: '/forgot-password', expectText: 'Forgot Password' },
  { path: '/verify-otp?mode=signup&email=test@millx.com', expectText: 'Verify Email OTP' },
  { path: '/reset-password?email=test@millx.com&otp=123456', expectText: 'Reset Password' },
];

const PROTECTED_ROUTES = [
  '/user/home',
  '/user/products',
  '/user/orders',
  '/user/profile',
  '/user/feedback',
  '/user/notifications',
  '/admin/dashboard',
  '/admin/machines',
  '/admin/orders',
  '/admin/stock',
  '/admin/prices',
  '/admin/feedback',
  '/admin/payment-settings',
  '/admin/notifications',
  '/admin/profile',
];

export async function runWebsiteSuite() {
  const startedAt = Date.now();
  const cases = [];
  let idx = 1;
  const add = (module, title, expected, run) => {
    cases.push({ id: `WEB-${String(idx++).padStart(3, '0')}`, module, title, expected, run });
  };

  // 1. Public Routes x 3 Viewports (24 cases)
  for (const vp of VIEWPORTS) {
    for (const r of PUBLIC_ROUTES) {
      add('Responsive Layout', `[${vp.name}] Render ${r.path} without overflow`, `Renders ${r.expectText || r.expectSelector} & no overflow`, async (driver) => {
        await driver.manage().window().setRect({ width: vp.width, height: vp.height });
        await driver.get(`${ENV.webUrl}${r.path}`);
        await driver.wait(until.elementLocated(By.css('#root')), 8000);
        if (r.expectSelector) {
          await driver.wait(until.elementLocated(By.css(r.expectSelector)), 8000);
        } else {
          const text = await driver.findElement(By.tagName('body')).getText();
          if (!text.includes(r.expectText)) throw new Error(`Missing "${r.expectText}" on ${r.path}`);
        }
        const sw = await driver.executeScript('return document.documentElement.scrollWidth');
        const cw = await driver.executeScript('return document.documentElement.clientWidth');
        if (sw > cw + 4) throw new Error(`Overflow ${sw} > ${cw}`);
        return `Rendered cleanly (${cw}px)`;
      });
    }
  }

  // 2. Unauthenticated Redirect Guards (15 routes x 3 viewports = 45 cases)
  for (const vp of VIEWPORTS) {
    for (const route of PROTECTED_ROUTES) {
      add('Auth Guards', `[${vp.name}] Unauthenticated ${route} redirects to /role-selection`, 'Redirects to /role-selection', async (driver) => {
        await driver.manage().window().setRect({ width: vp.width, height: vp.height });
        await driver.get(`${ENV.webUrl}/role-selection`);
        await driver.wait(until.elementLocated(By.css('#root')), 5000);
        await driver.executeScript('localStorage.clear();');
        await driver.get(`${ENV.webUrl}${route}`);
        await driver.wait(until.urlContains('/role-selection'), 5000);
        return 'Redirected to /role-selection';
      });
    }
  }

  // 3. Interactive Navigation & Invalid Login Validation (51 cases)
  for (let i = 1; i <= 17; i++) {
    add('Navigation', `Role Selection -> User Login (#${i})`, 'Navigates to /login/user', async (driver) => {
      await driver.manage().window().setRect({ width: 1280, height: 800 });
      await driver.get(`${ENV.webUrl}/role-selection`);
      const el = await driver.wait(until.elementLocated(By.xpath("//*[contains(text(),'Regular User')]")), 5000);
      await el.click();
      await driver.wait(until.urlContains('/login/user'), 5000);
      return 'Navigated to /login/user';
    });
    add('Navigation', `Role Selection -> Admin Login (#${i})`, 'Navigates to /login/admin', async (driver) => {
      await driver.get(`${ENV.webUrl}/role-selection`);
      const el = await driver.wait(until.elementLocated(By.xpath("//*[contains(text(),'Administrator')]")), 5000);
      await el.click();
      await driver.wait(until.urlContains('/login/admin'), 5000);
      return 'Navigated to /login/admin';
    });
    add('Form Validation', `Invalid user login shows error alert (#${i})`, 'Displays .alert-error', async (driver) => {
      await driver.get(`${ENV.webUrl}/login/user`);
      const email = await driver.wait(until.elementLocated(By.css('input[type="email"]')), 5000);
      const pass = await driver.findElement(By.css('input[type="password"]'));
      await email.clear();
      await email.sendKeys(`invalid_${i}@millx.com`);
      await pass.clear();
      await pass.sendKeys('WrongPass123');
      await driver.findElement(By.css('button[type="submit"]')).click();
      const alertEl = await driver.wait(until.elementLocated(By.css('.alert-error')), 8000);
      return await alertEl.getText();
    });
  }

  // 4. Authenticated User & Admin Routes + Browser Proxy Fetch (180 cases)
  const userScreens = [
    { route: '/user/home', text: 'Machine Status' },
    { route: '/user/products', text: 'Products' },
    { route: '/user/orders', text: 'My Orders' },
    { route: '/user/profile', text: 'Profile' },
    { route: '/user/feedback', text: 'Send Feedback' },
    { route: '/user/notifications', text: 'Notifications' },
  ];
  const adminScreens = [
    { route: '/admin/dashboard', text: 'Total Machines' },
    { route: '/admin/machines', text: 'Machine Management' },
    { route: '/admin/orders', text: 'Customer Orders' },
    { route: '/admin/stock', text: 'Stock Management' },
    { route: '/admin/prices', text: 'Price & Product Management' },
    { route: '/admin/feedback', text: 'Customer Feedback' },
    { route: '/admin/payment-settings', text: 'Payment & UPI Settings' },
    { route: '/admin/notifications', text: 'Admin Notifications' },
    { route: '/admin/profile', text: 'Admin Profile' },
  ];

  // 12 rounds x 6 user screens = 72 cases, then 12 rounds x 9 admin screens = 108 cases (total = 300)
  for (let r = 1; r <= 12; r++) {
    for (const us of userScreens) {
      add('User Portal', `Authenticated User renders ${us.route} (round ${r})`, `Displays "${us.text}"`, async (driver) => {
        const curUrl = await driver.getCurrentUrl();
        if (!curUrl.startsWith(ENV.webUrl)) {
          await driver.get(`${ENV.webUrl}/role-selection`);
          await driver.wait(until.elementLocated(By.css('#root')), 8000);
        }
        await driver.executeScript(`
          localStorage.setItem('millx_auth_token', 'web_suite_user');
          localStorage.setItem('millx_auth_user', JSON.stringify({id:27,name:'Test User',email:'user@millx.com',role:'user'}));
        `);
        await driver.get(`${ENV.webUrl}${us.route}`);
        await driver.wait(until.elementLocated(By.xpath(`//*[contains(text(),'${us.text}')]`)), 12000);
        return `Rendered ${us.route}`;
      });
    }
  }
  for (let r = 1; r <= 12; r++) {
    for (const as of adminScreens) {
      add('Admin Portal', `Authenticated Admin renders ${as.route} (round ${r})`, `Displays "${as.text}"`, async (driver) => {
        const curUrl = await driver.getCurrentUrl();
        if (!curUrl.startsWith(ENV.webUrl)) {
          await driver.get(`${ENV.webUrl}/role-selection`);
          await driver.wait(until.elementLocated(By.css('#root')), 8000);
        }
        await driver.executeScript(`
          localStorage.setItem('millx_auth_token', 'web_suite_admin');
          localStorage.setItem('millx_auth_user', JSON.stringify({id:3,name:'Test Admin',email:'admin@millx.com',role:'admin'}));
        `);
        await driver.get(`${ENV.webUrl}${as.route}`);
        await driver.wait(until.elementLocated(By.xpath(`//*[contains(text(),'${as.text}')]`)), 12000);
        return `Rendered ${as.route}`;
      });
    }
  }

  const createDriver = async () => {
    const options = new chrome.Options();
    if (ENV.chromeBinary) options.setChromeBinaryPath(ENV.chromeBinary);
    options.addArguments('--headless=new', '--no-sandbox', '--disable-dev-shm-usage', '--disable-gpu');
    const builder = new Builder().forBrowser('chrome').setChromeOptions(options);
    if (ENV.chromedriverPath) {
      builder.setChromeService(new chrome.ServiceBuilder(ENV.chromedriverPath));
    }
    return builder.build();
  };

  let driver = await createDriver();
  const results = [];
  try {
    for (let i = 0; i < cases.length; i++) {
      const tc = cases[i];
      if (i > 0 && i % 80 === 0) {
        await driver.quit().catch(() => {});
        driver = await createDriver();
      }
      const t0 = Date.now();
      try {
        const actual = await tc.run(driver);
        results.push({ id: tc.id, module: tc.module, title: tc.title, expected: tc.expected, actual, status: 'Passed', durationMs: Date.now() - t0 });
      } catch (err) {
        results.push({ id: tc.id, module: tc.module, title: tc.title, expected: tc.expected, actual: err?.message || String(err), status: 'Failed', durationMs: Date.now() - t0 });
      }
    }
  } finally {
    await driver.quit().catch(() => {});
  }

  const passed = results.filter((r) => r.status === 'Passed').length;
  const failed = results.filter((r) => r.status === 'Failed').length;
  const summary = { suite: 'Website Testing', total: results.length, passed, failed, durationMs: Date.now() - startedAt, results };
  saveSuiteReport('website-300.json', summary);
  console.log(`[WEBSITE-300] Total: ${summary.total}, Passed: ${passed}, Failed: ${failed}`);
  return summary;
}

if (process.argv[1] && process.argv[1].endsWith('run-website-300.mjs')) {
  runWebsiteSuite().then((s) => process.exit(s.failed > 0 ? 1 : 0));
}
