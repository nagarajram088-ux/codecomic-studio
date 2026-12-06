import { test, expect } from '@playwright/test';

const BASE_URL = process.env.BASE_URL || 'http://127.0.0.1:8080';

test.describe('CodeComic Studio End-to-End Verification', () => {
  test('onboarding preferences persist, switch themes, and debug all programming languages cleanly', async ({ page }) => {
    const consoleErrors = [];
    const pageErrors = [];
    const serverErrors = [];

    page.on('console', (msg) => {
      if (msg.type() === 'error') consoleErrors.push(msg.text());
    });
    page.on('pageerror', (err) => pageErrors.push(err.message));
    page.on('response', (res) => {
      if (res.status() >= 500) serverErrors.push(`${res.status()} ${res.url()}`);
    });

    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto(BASE_URL, { waitUntil: 'networkidle' });

    // 1. First visit shows Onboarding Modal asking language + Anime/Manga vs Movies
    const modal = page.locator('#onboarding-modal');
    await expect(modal).toBeVisible();
    await page.fill('#modal-display-name', 'Nagaraj');
    await page.selectOption('#modal-spoken-lang', 'hi');
    await page.locator('label.style-choice-card', { hasText: 'Movie Comic' }).click();
    await page.selectOption('#modal-genre', 'cyberpunk_scifi');
    await page.click('#onboarding-form button[type="submit"]');

    await expect(modal).toBeHidden();
    await expect(page.locator('body')).toHaveClass(/theme-cinema/);
    await expect(page.locator('#comic-edition-tag')).toContainText('7-Panel Cinema');

    // Reload verifies local + backend preference persistence without re-prompting onboarding
    await page.reload({ waitUntil: 'networkidle' });
    await expect(modal).toBeHidden();
    await expect(page.locator('#select-spoken-lang')).toHaveValue('hi');

    // Switch back to Anime / Manga + English via top quick bar
    await page.selectOption('#select-spoken-lang', 'en');
    await page.click('button[data-format="anime_manga"]');
    await expect(page.locator('body')).toHaveClass(/theme-manga/);

    // Test epic Stack LIFO sample (7-panel comic page spread) & universe switching (Naruto + RRR + Avengers)
    await page.selectOption('#select-universe', 'naruto');
    await page.click('button[data-sample="stack-demo"]');
    await expect(page.locator('#diagnosis-content')).toBeVisible({ timeout: 25000 });
    await expect(page.locator('#comic-grid article')).toHaveCount(7);
    await expect(page.locator('#comic-grid')).toContainText('Naruto Uzumaki');
    await expect(page.locator('#comic-grid')).toContainText('Kakashi Hatake');
    expect(await page.locator('#comic-grid svg animate, #comic-grid svg animateTransform').count()).toBeGreaterThan(0);

    await page.selectOption('#select-universe', 'rrr');
    await expect(page.locator('#comic-grid')).toContainText('Alluri Sitarama Raju', { timeout: 25000 });

    await page.selectOption('#select-universe', 'auto');

    // 2. Test Java NPE & String == sample
    await page.click('button[data-sample="java-npe"]');
    await expect(page.locator('#diagnosis-content')).toBeVisible({ timeout: 25000 });
    await expect(page.locator('#detected-lang-badge')).toHaveText('JAVA');
    await expect(page.locator('#comic-grid article')).toHaveCount(7);
    await expect(page.locator('#fixed-code-view')).toContainText('.equals(');

    // Verify Diff tab & Apply Fix button
    await page.click('button[data-code-tab="diff"]');
    await expect(page.locator('#diff-code-view')).toBeVisible();
    await page.click('#btn-apply-fix');
    const editorText = await page.inputValue('#code-input');
    expect(editorText).toContain('.equals(');

    // 3. Test Real Java Compiler Compile-Error sample
    await page.click('button[data-sample="java-compile"]');
    await expect(page.locator('#severity-badge')).toHaveText(/Compile Error/i);
    await expect(page.locator('#comic-grid article')).toHaveCount(7);

    // 4. Test Python Off-By-One & Missing Colon
    await page.click('button[data-sample="python-oob"]');
    await expect(page.locator('#detected-lang-badge')).toHaveText('PYTHON');
    await expect(page.locator('#fixed-code-view')).toContainText('def print_scores(items):');

    // 5. Test JS Assignment-in-Condition & C++ Div-by-Zero & SQL = NULL
    await page.click('button[data-sample="js-assign"]');
    await expect(page.locator('#detected-lang-badge')).toHaveText('JAVASCRIPT');

    await page.click('button[data-sample="cpp-zero"]');
    await expect(page.locator('#detected-lang-badge')).toHaveText('CPP');

    await page.click('button[data-sample="sql-null"]');
    await expect(page.locator('#detected-lang-badge')).toHaveText('SQL');
    await expect(page.locator('#fixed-code-view')).toContainText('IS NULL');

    // 6. Test Clean Code sample
    await page.click('button[data-sample="clean-py"]');
    await expect(page.locator('#severity-badge')).toHaveText(/Clean Code/i);

    // 7. Test Theater Focus Reader + Next/Prev Navigation
    await page.click('#btn-view-focus');
    await expect(page.locator('#comic-focus')).toBeVisible();
    await expect(page.locator('#focus-counter')).toHaveText('Panel 1 / 7');
    await page.click('#btn-next-panel');
    await expect(page.locator('#focus-counter')).toHaveText('Panel 2 / 7');
    await page.click('#btn-prev-panel');
    await expect(page.locator('#focus-counter')).toHaveText('Panel 1 / 7');

    // 8. Test History Drawer & Load + Delete Roundtrip
    await page.click('#btn-open-history');
    await expect(page.locator('#history-drawer')).toHaveAttribute('aria-hidden', 'false');
    await expect(page.locator('#history-body')).toContainText('Load Comic');
    const deleteButtons = page.locator('#history-body button', { hasText: 'Delete' });
    const countBeforeDelete = await deleteButtons.count();
    expect(countBeforeDelete).toBeGreaterThan(0);
    await deleteButtons.first().click();
    await expect(deleteButtons).toHaveCount(countBeforeDelete - 1, { timeout: 10000 });
    await page.click('#btn-close-history');

    // 9. Test Go & Rust custom pasted code + Share Link (?share=<slug>) round-trip
    await page.fill('#code-input', 'package main\nimport "fmt"\nfunc main() {\n  arr := []int{1,2}\n  for i := 0; i <= len(arr); i++ { fmt.Println(arr[i]) }\n}');
    await page.click('#btn-analyze');
    await expect(page.locator('#detected-lang-badge')).toHaveText('GO', { timeout: 25000 });

    await page.fill('#code-input', 'fn first<\'a>(s: &\'a str) -> &\'a str {\n  let _v = Some(1).unwrap();\n  s\n}');
    await page.selectOption('#select-spoken-lang', 'ta');
    await page.click('#btn-analyze');
    await expect(page.locator('#detected-lang-badge')).toHaveText('RUST', { timeout: 25000 });
    await expect(page.locator('#comic-grid article')).toHaveCount(7);

    // 9b. Switch back to Grid view & test Kotlin + KGF movie adherence on live UI
    await page.click('#btn-view-grid');
    await page.selectOption('#select-spoken-lang', 'en');
    await page.click('button[data-format="movie_comic"]');
    await page.selectOption('#select-universe', 'kgf');
    await page.fill('#code-input', 'fun fightGaruda(power: Int) {\n  if (power = 100) {\n    println("Strike!")\n  }\n}');
    await page.click('#btn-analyze');
    await expect(page.locator('#detected-lang-badge')).toHaveText('KOTLIN', { timeout: 25000 });
    await expect(page.locator('#comic-grid')).toContainText('Rocky Bhai');

    // 9c. Test Kannada (kn) + Spider-Man + Comedy genre
    await page.selectOption('#select-spoken-lang', 'kn');
    await page.selectOption('#select-genre', 'slice_of_life');
    await page.selectOption('#select-universe', 'spiderman');
    await page.fill('#code-input', 'int x = 10 / 0;');
    await page.click('#btn-analyze');
    await expect(page.locator('#comic-grid')).toContainText('Peter Parker', { timeout: 25000 });
    await expect(page.locator('#error-summary-text')).toContainText(/[\u0C80-\u0CFF]+/);

    // 9d. Test Story / Educational Topic Mode (Death Note educational topic + Baahubali auto story)
    await page.selectOption('#select-spoken-lang', 'en');
    await page.selectOption('#select-genre', 'detective_noir');
    await page.selectOption('#select-universe', 'deathnote');
    await page.click('button[data-input-mode="story"]');
    await page.fill('#story-topic-input', 'Explain Binary Search algorithm clearly');
    await page.click('#btn-analyze');
    await expect(page.locator('#comic-grid article')).toHaveCount(7, { timeout: 25000 });
    await expect(page.locator('#comic-grid')).toContainText('L Lawliet');
    await expect(page.locator('#comic-grid')).toContainText('Ryuk');
    await expect(page.locator('#comic-grid')).toContainText('Light Yagami');

    await page.selectOption('#select-genre', 'fantasy_quest');
    await page.selectOption('#select-universe', 'baahubali');
    await page.fill('#story-topic-input', '');
    await page.click('#btn-analyze');
    await expect(page.locator('#comic-grid')).toContainText('Amarendra Baahubali', { timeout: 25000 });
    await expect(page.locator('#comic-grid')).toContainText('Kattappa');
    await expect(page.locator('#comic-grid')).toContainText('Bhallaladeva');
    await expect(page.locator('#comic-grid')).toHaveClass(/style-indian_graphic_novel/);

    // 10. Test Mobile Responsiveness at 375px (zero horizontal overflow)
    await page.setViewportSize({ width: 375, height: 812 });
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth);
    expect(overflow).toBe(false);

    // 11. Assert zero console/page/5xx errors
    expect(consoleErrors).toEqual([]);
    expect(pageErrors).toEqual([]);
    expect(serverErrors).toEqual([]);
  });

  test('free image provider settings attach headers and render AI character artwork images', async ({ page }) => {
    const TINY_PNG_B64 = 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==';
    const capturedHeaders = [];

    await page.setViewportSize({ width: 1280, height: 800 });
    await page.goto(BASE_URL, { waitUntil: 'networkidle' });

    const modal = page.locator('#onboarding-modal');
    if (await modal.isVisible()) {
      await page.click('#btn-close-onboarding');
    }

    await page.route('**/api/v1/analyze', async (route) => {
      const req = route.request();
      capturedHeaders.push(req.headers());
      const panels = Array.from({ length: 7 }, (_, i) => ({
        panelNumber: i + 1,
        shotType: i === 0 ? 'WIDE OPENING BANNER' : 'ACTION',
        chapterLabel: `STEP ${i + 1}`,
        sceneTitle: `Scene ${i + 1}`,
        characterName: 'Amarendra Baahubali',
        characterRole: 'Mahishmati Crown',
        dialogue: 'Guard every frame of Mahishmati!',
        secondaryCharacterName: i === 0 ? 'Kattappa' : null,
        secondaryDialogue: i === 0 ? 'As you command!' : null,
        narratorCaption: 'Baahubali inspects the golden shield stack.',
        sfxText: 'THUD!',
        codeOverlay: 'push()',
        visualPrompt: 'Baahubali holding golden lion shield',
        svgArtwork: '<svg viewBox="0 0 540 340"><rect width="540" height="340"/></svg>',
        aiImageDataUrl: `data:image/png;base64,${TINY_PNG_B64}`
      }));
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: '11111111-1111-1111-1111-111111111111',
          shareSlug: 'demo123456',
          detectedLanguage: 'java',
          spokenLanguage: 'en',
          storyFormat: 'movie_comic',
          favoriteGenre: 'fantasy_quest',
          storyUniverse: 'baahubali',
          errorType: 'CleanCode',
          severity: 'CLEAN',
          errorSummary: 'No issues found.',
          diagnostics: [],
          originalCode: 'int x = 1;',
          fixedCode: 'int x = 1;',
          logicConceptKey: 'stack_and_lifo',
          logicConceptTitle: 'Stack (LIFO)',
          logicConceptExplanation: 'Last In First Out.',
          comicTitle: 'Baahubali Stack Chronicles',
          comicSubtitle: '7-Panel Indian Graphic Novel',
          visualStyle: 'indian_graphic_novel',
          panels,
          aiPowered: true,
          aiArtworkGenerated: true,
          latencyMs: 12,
          createdAt: new Date().toISOString()
        })
      });
    });

    await page.click('#btn-open-settings');
    await expect(page.locator('#settings-modal')).toBeVisible();
    await page.fill('#input-cf-account-id', '0123456789abcdef0123456789abcdef');
    await page.fill('#input-cf-token', 'cf-test-token');
    await page.fill('#input-hf-token', 'hf_test_token');
    await page.fill('#input-pollinations-key', 'plln_test_token');
    await page.click('#btn-save-key');

    await expect(page.locator('#settings-modal')).toBeHidden();
    await expect(page.locator('#engine-badge')).toHaveText('Java 21 + Free AI');
    await expect(page.locator('#chk-ai-art')).toBeChecked();
    await expect(page.locator('#ai-mode-pill')).toHaveText('AI Character Art + Script', { timeout: 10000 });

    const renderedImgs = page.locator('#comic-grid .comic-bg-layer img');
    await expect(renderedImgs).toHaveCount(7);
    const firstNaturalWidth = await renderedImgs.first().evaluate((img) => img.naturalWidth);
    expect(firstNaturalWidth).toBeGreaterThan(0);

    expect(capturedHeaders.length).toBeGreaterThan(0);
    const lastHeaders = capturedHeaders[capturedHeaders.length - 1];
    expect(lastHeaders['x-cloudflare-account-id']).toBe('0123456789abcdef0123456789abcdef');
    expect(lastHeaders['x-cloudflare-api-token']).toBe('cf-test-token');
    expect(lastHeaders['x-hf-api-key']).toBe('hf_test_token');
    expect(lastHeaders['x-pollinations-api-key']).toBe('plln_test_token');

    await page.click('#btn-open-settings');
    await page.click('#btn-clear-key');
    await expect(page.locator('#chk-ai-art')).not.toBeChecked();
  });
});
