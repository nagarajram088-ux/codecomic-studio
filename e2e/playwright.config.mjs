import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: '.',
  timeout: 120000,
  expect: {
    timeout: 15000
  },
  retries: 0,
  use: {
    headless: true,
    screenshot: 'only-on-failure'
  }
});
