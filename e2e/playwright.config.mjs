import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: '.',
  timeout: 180000,
  expect: {
    timeout: 30000
  },
  retries: 0,
  use: {
    headless: true,
    screenshot: 'only-on-failure'
  }
});
