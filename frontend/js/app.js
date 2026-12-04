import {
  analyzeCode,
  deleteHistoryRun,
  fetchHealth,
  fetchHistory,
  fetchPreferences,
  fetchSharedComic,
  savePreferences
} from './api.js';
import { CODE_SAMPLES } from './samples.js';
import {
  buildExportHtml,
  buildPanelElement,
  renderDiagnosticsList,
  severityStyle
} from './renderer.js';
import {
  defaultPreferences,
  getSessionGeminiKey,
  loadLocalPreferences,
  saveLocalPreferences,
  setSessionGeminiKey
} from './state.js';

const SPOKEN_TO_BCP47 = {
  en: 'en-US',
  hi: 'hi-IN',
  ja: 'ja-JP',
  ta: 'ta-IN',
  te: 'te-IN',
  es: 'es-ES',
  fr: 'fr-FR',
  de: 'de-DE'
};

const appState = {
  prefs: { ...defaultPreferences },
  currentResult: null,
  viewMode: 'grid',
  focusIndex: 0,
  autoplayTimer: null,
  isBusy: false,
  abortController: null,
  requestSeq: 0
};

const el = {
  body: document.body,
  engineBadge: document.getElementById('engine-badge'),
  activeProfilePill: document.getElementById('active-profile-pill'),
  historyCountBadge: document.getElementById('history-count-badge'),
  selectSpoken: document.getElementById('select-spoken-lang'),
  selectCode: document.getElementById('select-code-lang'),
  selectGenre: document.getElementById('select-genre'),
  selectUniverse: document.getElementById('select-universe'),
  formatButtons: document.querySelectorAll('.format-pill'),
  codeInput: document.getElementById('code-input'),
  lineNumbers: document.getElementById('line-numbers'),
  editorFilename: document.getElementById('editor-filename'),
  detectedLangBadge: document.getElementById('detected-lang-badge'),
  chkAiArt: document.getElementById('chk-ai-art'),
  btnAnalyze: document.getElementById('btn-analyze'),
  analyzeBtnLabel: document.getElementById('analyze-btn-label'),
  btnClearCode: document.getElementById('btn-clear-code'),
  btnRetryAnalyze: document.getElementById('btn-retry-analyze'),
  btnQuickDemo: document.getElementById('btn-quick-demo'),
  severityBadge: document.getElementById('severity-badge'),
  diagEmpty: document.getElementById('diagnosis-empty'),
  diagLoading: document.getElementById('diagnosis-loading'),
  diagError: document.getElementById('diagnosis-error'),
  diagErrorMsg: document.getElementById('diagnosis-error-msg'),
  diagContent: document.getElementById('diagnosis-content'),
  errorTypeLabel: document.getElementById('error-type-label'),
  latencyLabel: document.getElementById('latency-label'),
  errorSummaryText: document.getElementById('error-summary-text'),
  diagnosticsList: document.getElementById('diagnostics-list'),
  fixedCodeView: document.getElementById('fixed-code-view'),
  diffCodeView: document.getElementById('diff-code-view'),
  diffBefore: document.getElementById('diff-before'),
  diffAfter: document.getElementById('diff-after'),
  codeTabBtns: document.querySelectorAll('.code-tab-btn'),
  btnApplyFix: document.getElementById('btn-apply-fix'),
  btnCopyFix: document.getElementById('btn-copy-fix'),
  comicEditionTag: document.getElementById('comic-edition-tag'),
  comicTitleHeading: document.getElementById('comic-title-heading'),
  conceptSummaryBanner: document.getElementById('concept-summary-banner'),
  comicEmpty: document.getElementById('comic-empty'),
  comicLoading: document.getElementById('comic-loading'),
  conceptLessonCard: document.getElementById('concept-lesson-card'),
  aiModePill: document.getElementById('ai-mode-pill'),
  conceptTitle: document.getElementById('concept-title'),
  conceptExplanation: document.getElementById('concept-explanation'),
  comicGrid: document.getElementById('comic-grid'),
  comicFocus: document.getElementById('comic-focus'),
  focusPanelSlot: document.getElementById('focus-panel-slot'),
  focusCounter: document.getElementById('focus-counter'),
  btnViewGrid: document.getElementById('btn-view-grid'),
  btnViewFocus: document.getElementById('btn-view-focus'),
  btnPrevPanel: document.getElementById('btn-prev-panel'),
  btnNextPanel: document.getElementById('btn-next-panel'),
  btnAutoplay: document.getElementById('btn-autoplay'),
  btnNarrate: document.getElementById('btn-narrate'),
  btnShareComic: document.getElementById('btn-share-comic'),
  btnExportComic: document.getElementById('btn-export-comic'),
  onboardingModal: document.getElementById('onboarding-modal'),
  onboardingForm: document.getElementById('onboarding-form'),
  btnOpenOnboarding: document.getElementById('btn-open-onboarding'),
  btnCloseOnboarding: document.getElementById('btn-close-onboarding'),
  modalDisplayName: document.getElementById('modal-display-name'),
  modalSpokenLang: document.getElementById('modal-spoken-lang'),
  modalCodeLang: document.getElementById('modal-code-lang'),
  modalGenre: document.getElementById('modal-genre'),
  modalUniverse: document.getElementById('modal-universe'),
  settingsModal: document.getElementById('settings-modal'),
  settingsForm: document.getElementById('settings-form'),
  btnOpenSettings: document.getElementById('btn-open-settings'),
  btnCloseSettings: document.getElementById('btn-close-settings'),
  inputGeminiKey: document.getElementById('input-gemini-key'),
  btnSaveKey: document.getElementById('btn-save-key'),
  btnClearKey: document.getElementById('btn-clear-key'),
  historyDrawer: document.getElementById('history-drawer'),
  historyBody: document.getElementById('history-body'),
  btnOpenHistory: document.getElementById('btn-open-history'),
  btnCloseHistory: document.getElementById('btn-close-history'),
  toast: document.getElementById('toast')
};

function showToast(message) {
  el.toast.textContent = message;
  el.toast.classList.remove('hidden');
  clearTimeout(showToast.timer);
  showToast.timer = setTimeout(() => el.toast.classList.add('hidden'), 2800);
}

function updateLineNumbers() {
  const count = Math.max(1, el.codeInput.value.split('\n').length);
  const nums = [];
  for (let i = 1; i <= count; i++) nums.push(i);
  el.lineNumbers.textContent = nums.join('\n');
}

function applyPreferencesToUi(prefs) {
  appState.prefs = { ...defaultPreferences, ...prefs };
  const isMovie = appState.prefs.storyFormat === 'movie_comic';
  el.body.classList.toggle('theme-cinema', isMovie);
  el.body.classList.toggle('theme-manga', !isMovie);

  el.selectSpoken.value = appState.prefs.spokenLanguage;
  el.selectCode.value = appState.prefs.preferredCodeLanguage;
  el.selectGenre.value = appState.prefs.favoriteGenre;
  if (el.selectUniverse) {
    el.selectUniverse.value = appState.prefs.storyUniverse || 'auto';
  }

  el.formatButtons.forEach((btn) => {
    btn.classList.toggle('is-active', btn.dataset.format === appState.prefs.storyFormat);
  });

  const formatLabel = isMovie ? 'Movie Comic' : 'Anime/Manga';
  el.activeProfilePill.textContent = `${formatLabel} • ${appState.prefs.spokenLanguage.toUpperCase()}`;
  el.comicEditionTag.textContent = isMovie ? '6-Panel Cinema Spread' : '6-Panel Manga Spread';
}

async function persistPreferences(prefs) {
  applyPreferencesToUi(prefs);
  saveLocalPreferences(prefs);
  try {
    await savePreferences(prefs);
  } catch {
    // Non-fatal: localStorage retains preferences even if network hiccups
  }
}

function openModal(modalEl) {
  modalEl.classList.remove('hidden');
  modalEl.classList.add('flex');
}

function closeModal(modalEl) {
  modalEl.classList.add('hidden');
  modalEl.classList.remove('flex');
}

function setLoadingState(loading) {
  appState.isBusy = loading;
  el.btnAnalyze.disabled = loading;
  el.analyzeBtnLabel.textContent = loading ? 'Debugging & Drawing...' : 'Debug & Generate Comic';

  if (loading) {
    el.severityBadge.className = 'px-2.5 py-1 rounded-full text-xs font-bold uppercase tracking-wider bg-slate-200 text-slate-800';
    el.severityBadge.textContent = 'Analyzing...';
  }

  el.diagEmpty.classList.add('hidden');
  el.diagError.classList.add('hidden');
  el.diagContent.classList.toggle('hidden', loading);
  el.diagLoading.classList.toggle('hidden', !loading);

  el.comicEmpty.classList.add('hidden');
  el.comicLoading.classList.toggle('hidden', !loading);
  if (loading) {
    el.conceptLessonCard.classList.add('hidden');
    el.comicGrid.classList.add('hidden');
    el.comicFocus.classList.add('hidden');
    el.btnShareComic.classList.add('hidden');
    el.btnExportComic.classList.add('hidden');
  }
}

function renderAnalysisResult(result) {
  appState.currentResult = result;
  appState.focusIndex = 0;
  stopAutoplay();

  el.diagLoading.classList.add('hidden');
  el.diagError.classList.add('hidden');
  el.diagContent.classList.remove('hidden');

  el.detectedLangBadge.textContent = result.detectedLanguage.toUpperCase();
  const sev = severityStyle(result.severity);
  el.severityBadge.className = `px-2.5 py-1 rounded-full text-xs font-bold uppercase tracking-wider ${sev.cls}`;
  el.severityBadge.textContent = sev.text;

  el.errorTypeLabel.textContent = result.errorType;
  el.latencyLabel.textContent = `${result.latencyMs} ms`;
  el.errorSummaryText.textContent = result.errorSummary;
  renderDiagnosticsList(el.diagnosticsList, result.diagnostics);

  el.fixedCodeView.textContent = result.fixedCode;
  el.diffBefore.textContent = `// BEFORE (${result.detectedLanguage})\n${result.originalCode}`;
  el.diffAfter.textContent = `// AFTER (FIXED)\n${result.fixedCode}`;

  el.comicLoading.classList.add('hidden');
  el.comicEmpty.classList.add('hidden');
  el.comicEditionTag.textContent = result.comicSubtitle || el.comicEditionTag.textContent;
  el.comicTitleHeading.textContent = result.comicTitle;
  el.conceptSummaryBanner.textContent = `${result.detectedLanguage.toUpperCase()} • ${result.errorType} → ${result.logicConceptTitle}`;

  el.conceptLessonCard.classList.remove('hidden');
  el.aiModePill.textContent = result.aiPowered
    ? (result.aiArtworkGenerated ? 'Gemini AI + Art' : 'Gemini AI + SVG')
    : 'Java 21 Engine';
  el.conceptTitle.textContent = result.logicConceptTitle;
  el.conceptExplanation.textContent = result.logicConceptExplanation;

  el.btnShareComic.classList.remove('hidden');
  el.btnExportComic.classList.remove('hidden');

  renderComicPanels();
}

function renderComicPanels() {
  const result = appState.currentResult;
  if (!result || !result.panels) return;

  if (appState.viewMode === 'focus') {
    el.comicGrid.classList.add('hidden');
    el.comicFocus.classList.remove('hidden');
    el.focusPanelSlot.innerHTML = '';
    const panel = result.panels[appState.focusIndex] || result.panels[0];
    el.focusPanelSlot.appendChild(buildPanelElement(panel, true));
    el.focusCounter.textContent = `Panel ${appState.focusIndex + 1} / ${result.panels.length}`;
  } else {
    el.comicFocus.classList.add('hidden');
    el.comicGrid.classList.remove('hidden');
    el.comicGrid.innerHTML = '';
    result.panels.forEach((panel, idx) => {
      const card = buildPanelElement(panel, appState.autoplayTimer !== null && idx === appState.focusIndex);
      card.addEventListener('click', () => {
        appState.focusIndex = idx;
        appState.viewMode = 'focus';
        renderComicPanels();
      });
      el.comicGrid.appendChild(card);
    });
  }
}

async function runAnalyze() {
  const code = el.codeInput.value;
  if (!code.trim()) {
    showToast('Please paste a code snippet or click a sample first.');
    el.codeInput.focus();
    return;
  }

  if (appState.abortController) {
    appState.abortController.abort();
  }
  const controller = new AbortController();
  appState.abortController = controller;
  const seq = ++appState.requestSeq;

  setLoadingState(true);
  try {
    const result = await analyzeCode({
      code,
      codeLanguage: appState.prefs.preferredCodeLanguage,
      spokenLanguage: appState.prefs.spokenLanguage,
      storyFormat: appState.prefs.storyFormat,
      favoriteGenre: appState.prefs.favoriteGenre,
      storyUniverse: appState.prefs.storyUniverse || 'auto',
      generateAiArt: el.chkAiArt.checked,
      saveToHistory: true
    }, controller.signal);
    if (seq !== appState.requestSeq) return;
    renderAnalysisResult(result);
    refreshHistoryCount();
  } catch (err) {
    if (err.name === 'AbortError' || seq !== appState.requestSeq) {
      return;
    }
    appState.currentResult = null;
    el.diagLoading.classList.add('hidden');
    el.comicLoading.classList.add('hidden');
    el.diagError.classList.remove('hidden');
    el.diagErrorMsg.textContent = err.message || 'Unable to analyze code.';
    el.comicEmpty.classList.remove('hidden');
    el.btnShareComic.classList.add('hidden');
    el.btnExportComic.classList.add('hidden');
  } finally {
    if (seq === appState.requestSeq) {
      appState.isBusy = false;
      appState.abortController = null;
      el.btnAnalyze.disabled = false;
      el.analyzeBtnLabel.textContent = 'Debug & Generate Comic';
    }
  }
}

function stopAutoplay() {
  if (appState.autoplayTimer) {
    clearInterval(appState.autoplayTimer);
    appState.autoplayTimer = null;
    el.btnAutoplay.innerHTML = '&#9654; Play';
  }
}

function toggleAutoplay() {
  if (!appState.currentResult) return;
  if (appState.autoplayTimer) {
    stopAutoplay();
    renderComicPanels();
    return;
  }
  appState.viewMode = 'focus';
  appState.focusIndex = 0;
  el.btnAutoplay.innerHTML = '&#9724; Stop';
  renderComicPanels();
  appState.autoplayTimer = setInterval(() => {
    const total = appState.currentResult.panels.length;
    appState.focusIndex = (appState.focusIndex + 1) % total;
    renderComicPanels();
  }, 3200);
}

function narrateStory() {
  if (!appState.currentResult || !('speechSynthesis' in window)) {
    showToast('Speech narration is unavailable in this browser.');
    return;
  }
  if (window.speechSynthesis.speaking) {
    window.speechSynthesis.cancel();
    showToast('Narration stopped.');
    return;
  }
  window.speechSynthesis.cancel();
  const lines = appState.currentResult.panels.map(
    (p) => `Panel ${p.panelNumber}. ${p.characterName} says: ${p.dialogue}. ${p.narratorCaption}`
  );
  const utterance = new SpeechSynthesisUtterance(lines.join(' '));
  utterance.lang = SPOKEN_TO_BCP47[appState.prefs.spokenLanguage] || 'en-US';
  window.speechSynthesis.speak(utterance);
  showToast('Narrating comic panels... (click Voice again to stop)');
}

async function refreshHistoryCount() {
  try {
    const items = await fetchHistory(15);
    el.historyCountBadge.textContent = String(items.length);
  } catch {
    // ignore badge count failure
  }
}

async function loadHistoryDrawer() {
  el.historyDrawer.classList.remove('translate-x-full');
  el.historyDrawer.setAttribute('aria-hidden', 'false');
  el.historyBody.innerHTML = '<div class="h-16 rounded-lg bg-slate-400/20 animate-pulse"></div>';

  try {
    const items = await fetchHistory(15);
    el.historyCountBadge.textContent = String(items.length);
    if (items.length === 0) {
      el.historyBody.innerHTML = '<p class="text-sm opacity-75 text-center py-8">No comics saved yet. Debug a code snippet to save your first story!</p>';
      return;
    }
    el.historyBody.innerHTML = '';
    for (const item of items) {
      const card = document.createElement('div');
      card.className = 'p-3 rounded-xl border border-slate-500/25 space-y-1.5';

      const top = document.createElement('div');
      top.className = 'flex items-center justify-between gap-2';
      const title = document.createElement('strong');
      title.className = 'text-sm truncate';
      title.textContent = item.comicTitle;
      const langTag = document.createElement('span');
      langTag.className = 'text-[11px] font-mono px-1.5 py-0.5 rounded bg-slate-800 text-white';
      langTag.textContent = item.sourceLanguage;
      top.append(title, langTag);

      const summary = document.createElement('p');
      summary.className = 'text-xs opacity-75 line-clamp-2';
      summary.textContent = item.errorSummary;

      const actions = document.createElement('div');
      actions.className = 'flex items-center justify-between pt-1';
      const openBtn = document.createElement('button');
      openBtn.type = 'button';
      openBtn.className = 'text-xs font-bold text-rose-500 hover:underline';
      openBtn.textContent = 'Load Comic';
      openBtn.addEventListener('click', async () => {
        try {
          const loaded = await fetchSharedComic(item.shareSlug);
          el.codeInput.value = loaded.originalCode;
          updateLineNumbers();
          renderAnalysisResult(loaded);
          closeHistoryDrawer();
        } catch (err) {
          showToast(err.message || 'Unable to load saved comic.');
        }
      });

      const delBtn = document.createElement('button');
      delBtn.type = 'button';
      delBtn.className = 'text-xs opacity-70 hover:text-red-500';
      delBtn.textContent = 'Delete';
      delBtn.addEventListener('click', async () => {
        try {
          await deleteHistoryRun(item.id);
          await loadHistoryDrawer();
          showToast('Removed from history');
        } catch (err) {
          showToast(err.message || 'Failed to remove item.');
        }
      });

      actions.append(openBtn, delBtn);
      card.append(top, summary, actions);
      el.historyBody.appendChild(card);
    }
  } catch {
    el.historyBody.innerHTML = '<p class="text-sm text-red-500 py-6 text-center">Failed to load history.</p>';
  }
}

function closeHistoryDrawer() {
  el.historyDrawer.classList.add('translate-x-full');
  el.historyDrawer.setAttribute('aria-hidden', 'true');
}

function wireEvents() {
  el.codeInput.addEventListener('input', updateLineNumbers);
  el.codeInput.addEventListener('scroll', () => {
    el.lineNumbers.scrollTop = el.codeInput.scrollTop;
  });
  el.codeInput.addEventListener('keydown', (e) => {
    if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
      e.preventDefault();
      runAnalyze();
    }
  });

  document.querySelectorAll('.sample-chip').forEach((btn) => {
    btn.addEventListener('click', () => {
      const sample = CODE_SAMPLES[btn.dataset.sample];
      if (!sample) return;
      el.codeInput.value = sample.code;
      el.editorFilename.textContent = sample.filename;
      el.selectCode.value = 'auto';
      appState.prefs.preferredCodeLanguage = 'auto';
      updateLineNumbers();
      runAnalyze();
    });
  });

  el.btnAnalyze.addEventListener('click', runAnalyze);
  el.btnRetryAnalyze.addEventListener('click', runAnalyze);
  el.btnQuickDemo.addEventListener('click', () => {
    const sample = CODE_SAMPLES['java-npe'];
    el.codeInput.value = sample.code;
    el.editorFilename.textContent = sample.filename;
    updateLineNumbers();
    runAnalyze();
  });

  el.btnClearCode.addEventListener('click', () => {
    el.codeInput.value = '';
    updateLineNumbers();
    el.codeInput.focus();
  });

  el.selectSpoken.addEventListener('change', () => {
    persistPreferences({ ...appState.prefs, spokenLanguage: el.selectSpoken.value });
    if (appState.currentResult) runAnalyze();
  });

  el.selectCode.addEventListener('change', () => {
    persistPreferences({ ...appState.prefs, preferredCodeLanguage: el.selectCode.value });
  });

  el.selectGenre.addEventListener('change', () => {
    persistPreferences({ ...appState.prefs, favoriteGenre: el.selectGenre.value });
    if (appState.currentResult) runAnalyze();
  });

  if (el.selectUniverse) {
    el.selectUniverse.addEventListener('change', () => {
      persistPreferences({ ...appState.prefs, storyUniverse: el.selectUniverse.value });
      if (el.codeInput.value.trim()) {
        runAnalyze();
      }
    });
  }

  el.formatButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
      persistPreferences({ ...appState.prefs, storyFormat: btn.dataset.format });
      if (el.codeInput.value.trim()) runAnalyze();
    });
  });

  el.codeTabBtns.forEach((tab) => {
    tab.addEventListener('click', () => {
      const target = tab.dataset.codeTab;
      el.codeTabBtns.forEach((b) => {
        const active = b.dataset.codeTab === target;
        b.setAttribute('aria-selected', String(active));
        b.classList.toggle('bg-rose-600', active);
        b.classList.toggle('text-white', active);
        b.classList.toggle('text-slate-300', !active);
      });
      el.fixedCodeView.classList.toggle('hidden', target !== 'fixed');
      el.diffCodeView.classList.toggle('hidden', target !== 'diff');
    });
  });

  el.btnCopyFix.addEventListener('click', async () => {
    if (!appState.currentResult) return;
    try {
      await navigator.clipboard.writeText(appState.currentResult.fixedCode);
      showToast('Fixed code copied!');
    } catch {
      showToast('Clipboard blocked — copy directly from the panel.');
    }
  });

  el.btnApplyFix.addEventListener('click', () => {
    if (!appState.currentResult) return;
    el.codeInput.value = appState.currentResult.fixedCode;
    updateLineNumbers();
    showToast('Applied fixed code to editor!');
  });

  el.btnViewGrid.addEventListener('click', () => {
    stopAutoplay();
    appState.viewMode = 'grid';
    renderComicPanels();
  });

  el.btnViewFocus.addEventListener('click', () => {
    appState.viewMode = 'focus';
    renderComicPanels();
  });

  el.btnPrevPanel.addEventListener('click', () => {
    if (!appState.currentResult) return;
    const total = appState.currentResult.panels.length;
    appState.focusIndex = (appState.focusIndex - 1 + total) % total;
    renderComicPanels();
  });

  el.btnNextPanel.addEventListener('click', () => {
    if (!appState.currentResult) return;
    const total = appState.currentResult.panels.length;
    appState.focusIndex = (appState.focusIndex + 1) % total;
    renderComicPanels();
  });

  el.btnAutoplay.addEventListener('click', toggleAutoplay);
  el.btnNarrate.addEventListener('click', narrateStory);

  el.btnShareComic.addEventListener('click', async () => {
    if (!appState.currentResult) return;
    const url = `${window.location.origin}/?share=${encodeURIComponent(appState.currentResult.shareSlug)}`;
    try {
      await navigator.clipboard.writeText(url);
      showToast('Share link copied to clipboard!');
    } catch {
      showToast(`Share URL ready: ?share=${appState.currentResult.shareSlug}`);
    }
  });

  el.btnExportComic.addEventListener('click', () => {
    if (!appState.currentResult) return;
    const html = buildExportHtml(appState.currentResult);
    const blob = new Blob([html], { type: 'text/html;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `codecomic-${appState.currentResult.shareSlug}.html`;
    a.click();
    URL.revokeObjectURL(url);
    showToast('Comic HTML downloaded!');
  });

  // Onboarding Modal
  el.btnOpenOnboarding.addEventListener('click', () => {
    el.modalDisplayName.value = appState.prefs.displayName || '';
    el.modalSpokenLang.value = appState.prefs.spokenLanguage;
    el.modalCodeLang.value = appState.prefs.preferredCodeLanguage;
    el.modalGenre.value = appState.prefs.favoriteGenre;
    if (el.modalUniverse) {
      el.modalUniverse.value = appState.prefs.storyUniverse || 'auto';
    }
    el.onboardingForm.querySelectorAll('input[name="storyFormat"]').forEach((radio) => {
      radio.checked = radio.value === appState.prefs.storyFormat;
    });
    openModal(el.onboardingModal);
  });

  el.btnCloseOnboarding.addEventListener('click', () => closeModal(el.onboardingModal));

  el.onboardingForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const chosenFormat = el.onboardingForm.querySelector('input[name="storyFormat"]:checked')?.value || 'anime_manga';
    await persistPreferences({
      displayName: el.modalDisplayName.value.trim() || 'Code Hero',
      spokenLanguage: el.modalSpokenLang.value,
      preferredCodeLanguage: el.modalCodeLang.value,
      storyFormat: chosenFormat,
      favoriteGenre: el.modalGenre.value,
      storyUniverse: el.modalUniverse ? el.modalUniverse.value : (appState.prefs.storyUniverse || 'auto')
    });
    closeModal(el.onboardingModal);
    showToast('Studio preferences saved!');
    if (el.codeInput.value.trim()) runAnalyze();
  });

  // Gemini Settings Modal
  el.btnOpenSettings.addEventListener('click', () => {
    el.inputGeminiKey.value = getSessionGeminiKey();
    openModal(el.settingsModal);
  });
  el.btnCloseSettings.addEventListener('click', () => closeModal(el.settingsModal));
  el.settingsForm.addEventListener('submit', (e) => {
    e.preventDefault();
    setSessionGeminiKey(el.inputGeminiKey.value);
    const hasKey = Boolean(getSessionGeminiKey());
    el.chkAiArt.checked = hasKey;
    el.engineBadge.textContent = hasKey ? 'Java 21 + Gemini AI' : 'Java 21 Engine';
    closeModal(el.settingsModal);
    showToast(hasKey ? 'Gemini API key saved — generating AI manga!' : 'Cleared Gemini API key.');
    if (hasKey && el.codeInput.value.trim()) {
      runAnalyze();
    }
  });
  el.btnClearKey.addEventListener('click', () => {
    el.inputGeminiKey.value = '';
    setSessionGeminiKey('');
    el.chkAiArt.checked = false;
    el.engineBadge.textContent = 'Java 21 Engine';
    closeModal(el.settingsModal);
    showToast('Gemini API key cleared.');
  });

  // History Drawer
  el.btnOpenHistory.addEventListener('click', loadHistoryDrawer);
  el.btnCloseHistory.addEventListener('click', closeHistoryDrawer);

  // Keyboard navigation in theater mode
  document.addEventListener('keydown', (e) => {
    if (appState.viewMode === 'focus' && document.activeElement !== el.codeInput) {
      if (e.key === 'ArrowRight') el.btnNextPanel.click();
      if (e.key === 'ArrowLeft') el.btnPrevPanel.click();
    }
    if (e.key === 'Escape') {
      closeModal(el.onboardingModal);
      closeModal(el.settingsModal);
      closeHistoryDrawer();
    }
  });
}

async function init() {
  wireEvents();

  // Preload initial sample in editor so workspace is immediately usable
  el.codeInput.value = CODE_SAMPLES['java-npe'].code;
  el.editorFilename.textContent = CODE_SAMPLES['java-npe'].filename;
  updateLineNumbers();

  const localPrefs = loadLocalPreferences();
  if (localPrefs) {
    applyPreferencesToUi(localPrefs);
  } else {
    try {
      const serverPrefs = await fetchPreferences();
      applyPreferencesToUi(serverPrefs);
    } catch {
      applyPreferencesToUi(defaultPreferences);
    }
    // Ask user preferences on very first visit (unless loading a shared comic link)
    const params = new URLSearchParams(window.location.search);
    if (!params.get('share')) {
      openModal(el.onboardingModal);
    }
  }

  try {
    const health = await fetchHealth();
    const hasGemini = Boolean(health.geminiConfigured || getSessionGeminiKey());
    el.engineBadge.textContent = hasGemini ? 'Java 21 + Gemini AI' : 'Java 21 Engine';
    el.chkAiArt.checked = hasGemini;
  } catch {
    const hasSession = Boolean(getSessionGeminiKey());
    el.engineBadge.textContent = hasSession ? 'Java 21 + Gemini AI' : 'Java 21 Engine';
    el.chkAiArt.checked = hasSession;
  }

  const shareSlug = new URLSearchParams(window.location.search).get('share');
  if (shareSlug) {
    try {
      const shared = await fetchSharedComic(shareSlug);
      el.codeInput.value = shared.originalCode;
      updateLineNumbers();
      renderAnalysisResult(shared);
      closeModal(el.onboardingModal);
    } catch {
      showToast('Shared comic link was not found.');
    }
  }

  refreshHistoryCount();
}

init();
