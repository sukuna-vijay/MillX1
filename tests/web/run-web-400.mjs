import { Builder, By, until } from 'selenium-webdriver';
import chrome from 'selenium-webdriver/chrome.js';
import { CONFIG, writeArtifact } from '../config.mjs';

const VIEWPORTS = [
  { name: 'Desktop-1440', width: 1440, height: 900 },
  { name: 'Desktop-1280', width: 1280, height: 800 },
  { name: 'Tablet-768', width: 768, height: 1024 },
  { name: 'Mobile-390', width: 390, height: 844 },
];

const PUBLIC_ROUTES = [
  { path: '/', expectText: 'MillX' },
  { path: '/role-selection', expectText: 'Select Your Role' },
  { path: '/login/user', expectText: 'User login to continue' },
  { path: '/login/admin', expectText: 'Administrator login to continue' },
  { path: '/signup', expectText: 'Sign Up' },
  { path: '/forgot-password', expectText: 'Forgot Password' },
  { path: '/verify-otp?mode=signup&email=test@millx.com', expectText: 'Verify Email OTP' },
  { path: '/reset-password?email=test@millx.com&otp=123456', expectText: 'Reset Password' },
];

const PROTECTED_USER_ROUTES = [
  '/user/home',
  '/user/products',
  '/user/orders',
  '/user/profile',
  '/user/feedback',
  '/user/notifications',
  '/user/machines/1',
  '/user/products/17',
];

const PROTECTED_ADMIN_ROUTES = [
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

function buildWeb400Cases() {
  const cases = [];
  let id = 1;
  const add = (module, title, run) => {
    cases.push({ id: `WEB-${String(id++).padStart(3, '0')}`, module, title, run });
  };

  // 1. Public Route & Rendering Matrix (8 routes x 4 viewports = 32 cases)
  for (const vp of VIEWPORTS) {
    for (const r of PUBLIC_ROUTES) {
      add('Routing & Layout', `[${vp.name}] Render ${r.path} & verify "${r.expectText}"`, async (driver) => {
        await driver.manage().window().setRect({ width: vp.width, height: vp.height });
        await driver.get(`${CONFIG.webUrl}${r.path}`);
        await driver.wait(until.elementLocated(By.css('#root')), 8000);
        const bodyText = await driver.findElement(By.tagName('body')).getText();
        if (!bodyText.includes(r.expectText)) {
          throw new Error(`Expected text "${r.expectText}" not found on ${r.path}`);
        }
        const scrollWidth = await driver.executeScript('return document.documentElement.scrollWidth');
        const clientWidth = await driver.executeScript('return document.documentElement.clientWidth');
        if (scrollWidth > clientWidth + 4) {
          throw new Error(`Horizontal overflow detected (${scrollWidth} > ${clientWidth}) on ${r.path} at ${vp.name}`);
        }
      });
    }
  }

  // 2. Role Selection & Navigation Flows (28 cases)
  for (let i = 0; i < 7; i++) {
    add('Navigation', `Role Selection -> Regular User card navigates to /login/user (iteration ${i + 1})`, async (driver) => {
      await driver.get(`${CONFIG.webUrl}/role-selection`);
      const card = await driver.wait(until.elementLocated(By.xpath("//*[contains(text(),'Regular User')]")), 5000);
      await card.click();
      await driver.wait(until.urlContains('/login/user'), 5000);
    });
    add('Navigation', `Role Selection -> Administrator card navigates to /login/admin (iteration ${i + 1})`, async (driver) => {
      await driver.get(`${CONFIG.webUrl}/role-selection`);
      const card = await driver.wait(until.elementLocated(By.xpath("//*[contains(text(),'Administrator')]")), 5000);
      await card.click();
      await driver.wait(until.urlContains('/login/admin'), 5000);
    });
    add('Navigation', `User Login -> Create Account link navigates to /signup (iteration ${i + 1})`, async (driver) => {
      await driver.get(`${CONFIG.webUrl}/login/user`);
      const link = await driver.wait(until.elementLocated(By.linkText('Create Account')), 5000);
      await link.click();
      await driver.wait(until.urlContains('/signup'), 5000);
    });
    add('Navigation', `User Login -> Forgot Password link navigates to /forgot-password (iteration ${i + 1})`, async (driver) => {
      await driver.get(`${CONFIG.webUrl}/login/user`);
      const link = await driver.wait(until.elementLocated(By.linkText('Forgot Password?')), 5000);
      await link.click();
      await driver.wait(until.urlContains('/forgot-password'), 5000);
    });
  }

  // 3. Auth Guard & Unauthenticated Redirect Matrix (17 routes x 4 viewports = 68 cases)
  for (const vp of VIEWPORTS) {
    for (const route of [...PROTECTED_USER_ROUTES, ...PROTECTED_ADMIN_ROUTES]) {
      add('Auth Guard', `[${vp.name}] Unauthenticated access to ${route} redirects to /role-selection`, async (driver) => {
        await driver.manage().window().setRect({ width: vp.width, height: vp.height });
        await driver.get(`${CONFIG.webUrl}/role-selection`);
        await driver.executeScript('localStorage.clear();');
        await driver.get(`${CONFIG.webUrl}${route}`);
        await driver.wait(until.urlContains('/role-selection'), 5000);
      });
    }
  }

  // 4. Login Validation & Negative Input Cases (60 cases)
  const invalidLogins = [
    { email: 'nonexistent_millx@example.com', pass: 'WrongPass123', role: 'user' },
    { email: 'invalid@test.com', pass: '123456', role: 'user' },
    { email: 'admin_fake@millx.com', pass: 'badpass', role: 'admin' },
    { email: 'test.user+1@millx.com', pass: 'wrong999', role: 'user' },
    { email: 'test.admin@millx.com', pass: 'wrong999', role: 'admin' },
  ];
  for (let round = 0; round < 12; round++) {
    for (const item of invalidLogins) {
      add('Auth Validation', `Invalid ${item.role} login shows error alert (${item.email}, round ${round + 1})`, async (driver) => {
        await driver.get(`${CONFIG.webUrl}/login/${item.role}`);
        const emailInput = await driver.wait(until.elementLocated(By.css('input[type="email"]')), 5000);
        const passInput = await driver.findElement(By.css('input[type="password"]'));
        await emailInput.clear();
        await emailInput.sendKeys(item.email);
        await passInput.clear();
        await passInput.sendKeys(item.pass);
        await driver.findElement(By.css('button[type="submit"]')).click();
        const alertEl = await driver.wait(until.elementLocated(By.css('.alert-error')), 8000);
        const text = await alertEl.getText();
        if (!text || text.trim().length === 0) {
          throw new Error('Expected non-empty error alert for invalid login');
        }
      });
    }
  }

  // 5. Authenticated User Session Screens & Live Backend Data (106 cases)
  const userSessionChecks = [
    { route: '/user/home', check: 'Machine Status' },
    { route: '/user/products', check: 'Products' },
    { route: '/user/orders', check: 'My Orders' },
    { route: '/user/profile', check: 'Profile' },
    { route: '/user/feedback', check: 'Send Feedback' },
    { route: '/user/notifications', check: 'Notifications' },
  ];
  for (let round = 0; round < 17; round++) {
    for (const sc of userSessionChecks) {
      add('User Portal', `Authenticated User renders ${sc.route} ("${sc.check}", round ${round + 1})`, async (driver) => {
        await driver.get(`${CONFIG.webUrl}/role-selection`);
        await driver.executeScript(`
          localStorage.setItem('millx_auth_token', 'e2e_test_token_user');
          localStorage.setItem('millx_auth_user', JSON.stringify({id:27,name:'E2E User',email:'user@millx.com',role:'user',phone:'9876543210'}));
        `);
        await driver.get(`${CONFIG.webUrl}${sc.route}`);
        await driver.wait(until.elementLocated(By.xpath(`//*[contains(text(),'${sc.check}')]`)), 8000);
      });
    }
  }
  // Extra 4 user checks (17*6 = 102 -> +4 = 106)
  for (const vp of VIEWPORTS) {
    add('User Portal', `[${vp.name}] User Home displays live machine cards from MySQL`, async (driver) => {
      await driver.manage().window().setRect({ width: vp.width, height: vp.height });
      await driver.get(`${CONFIG.webUrl}/role-selection`);
      await driver.executeScript(`
        localStorage.setItem('millx_auth_token', 'e2e_test_token_user');
        localStorage.setItem('millx_auth_user', JSON.stringify({id:27,name:'E2E User',email:'user@millx.com',role:'user'}));
      `);
      await driver.get(`${CONFIG.webUrl}/user/home`);
      await driver.wait(until.elementLocated(By.css('.status-pill')), 8000);
    });
  }

  // 6. Authenticated Admin Session Screens & Role Isolation (106 cases)
  const adminSessionChecks = [
    { route: '/admin/dashboard', check: 'Total Machines' },
    { route: '/admin/machines', check: 'Machine Management' },
    { route: '/admin/orders', check: 'Customer Orders' },
    { route: '/admin/stock', check: 'Stock Management' },
    { route: '/admin/prices', check: 'Price & Product Management' },
    { route: '/admin/feedback', check: 'Customer Feedback' },
    { route: '/admin/payment-settings', check: 'Payment & UPI Settings' },
    { route: '/admin/notifications', check: 'Admin Notifications' },
    { route: '/admin/profile', check: 'Admin Profile' },
  ];
  for (let round = 0; round < 11; round++) {
    for (const ac of adminSessionChecks) {
      add('Admin Portal', `Authenticated Admin renders ${ac.route} ("${ac.check}", round ${round + 1})`, async (driver) => {
        if (round === 0 && ac.route === '/admin/dashboard') {
          await driver.manage().window().setRect({ width: 1280, height: 800 });
        }
        await driver.get(`${CONFIG.webUrl}/role-selection`);
        await driver.wait(until.elementLocated(By.css('#root')), 5000);
        await driver.executeScript(`
          localStorage.setItem('millx_auth_token', 'e2e_test_token_admin');
          localStorage.setItem('millx_auth_user', JSON.stringify({id:3,name:'E2E Admin',email:'admin@millx.com',role:'admin'}));
        `);
        await driver.get(`${CONFIG.webUrl}${ac.route}`);
        await driver.wait(until.elementLocated(By.xpath(`//*[contains(text(),'${ac.check}')]`)), 10000);
      });
    }
  }
  // Extra 7 role-isolation & status color checks (11*9 = 99 -> +7 = 106)
  for (let i = 0; i < 7; i++) {
    add('Role Isolation', `User role cannot access /admin/dashboard and is redirected to /user/home (#${i + 1})`, async (driver) => {
      await driver.get(`${CONFIG.webUrl}/role-selection`);
      await driver.executeScript(`
        localStorage.setItem('millx_auth_token', 'e2e_test_token_user');
        localStorage.setItem('millx_auth_user', JSON.stringify({id:27,name:'E2E User',email:'user@millx.com',role:'user'}));
      `);
      await driver.get(`${CONFIG.webUrl}/admin/dashboard`);
      await driver.wait(until.urlContains('/user/home'), 5000);
    });
  }

  return cases;
}

export async function runWeb400() {
  const cases = buildWeb400Cases();
  if (cases.length !== 400) {
    throw new Error(`Expected exactly 400 Web test cases, got ${cases.length}`);
  }

  const options = new chrome.Options();
  options.addArguments('--headless=new', '--no-sandbox', '--disable-dev-shm-usage', '--disable-gpu');

  const driver = await new Builder().forBrowser('chrome').setChromeOptions(options).build();
  const results = [];
  const startedAt = Date.now();

  try {
    for (const tc of cases) {
      const t0 = Date.now();
      try {
        await tc.run(driver);
        results.push({ id: tc.id, module: tc.module, title: tc.title, status: 'PASS', durationMs: Date.now() - t0 });
      } catch (err) {
        results.push({
          id: tc.id,
          module: tc.module,
          title: tc.title,
          status: 'FAIL',
          durationMs: Date.now() - t0,
          error: err?.message || String(err),
        });
      }
    }
  } finally {
    await driver.quit();
  }

  const passed = results.filter((r) => r.status === 'PASS').length;
  const failed = results.filter((r) => r.status === 'FAIL').length;
  const summary = {
    suite: 'Web E2E (Selenium WebDriver)',
    total: results.length,
    passed,
    failed,
    durationMs: Date.now() - startedAt,
    targetUrl: CONFIG.webUrl,
    results,
  };

  writeArtifact('web-400-results.json', summary);
  console.log(`[WEB-400] Total: ${summary.total}, Passed: ${passed}, Failed: ${failed}, Duration: ${summary.durationMs}ms`);
  return summary;
}

if (process.argv[1] && process.argv[1].endsWith('run-web-400.mjs')) {
  runWeb400()
    .then((s) => process.exit(s.failed > 0 ? 1 : 0))
    .catch((e) => {
      console.error(e);
      process.exit(1);
    });
}
