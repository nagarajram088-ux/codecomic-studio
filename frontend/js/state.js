const SESSION_KEY = 'codecomic_session_token';
const PREFS_KEY = 'codecomic_preferences_v1';
const GEMINI_KEY = 'codecomic_gemini_api_key';
const CUSTOM_LLM_KEY = 'codecomic_custom_llm_key';
const CUSTOM_LLM_URL = 'codecomic_custom_llm_url';
const CUSTOM_LLM_MODEL = 'codecomic_custom_llm_model';

function generateSecureToken() {
  if (crypto.randomUUID) {
    return `cc-${crypto.randomUUID().replace(/-/g, '')}`;
  }
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
  return `cc-${hex}`;
}

export function getOrCreateSessionToken() {
  let token = localStorage.getItem(SESSION_KEY);
  if (!token || !/^[A-Za-z0-9_-]{16,128}$/.test(token)) {
    token = generateSecureToken();
    localStorage.setItem(SESSION_KEY, token);
  }
  return token;
}

export function loadLocalPreferences() {
  try {
    const raw = localStorage.getItem(PREFS_KEY);
    if (!raw) return null;
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

export function saveLocalPreferences(prefs) {
  localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
}

export function getSessionGeminiKey() {
  return sessionStorage.getItem(GEMINI_KEY) || '';
}

export function setSessionGeminiKey(key) {
  const cleaned = (key || '').trim();
  if (cleaned) {
    sessionStorage.setItem(GEMINI_KEY, cleaned);
  } else {
    sessionStorage.removeItem(GEMINI_KEY);
  }
}

export function getSessionCustomLlm() {
  return {
    key: sessionStorage.getItem(CUSTOM_LLM_KEY) || '',
    url: sessionStorage.getItem(CUSTOM_LLM_URL) || '',
    model: sessionStorage.getItem(CUSTOM_LLM_MODEL) || ''
  };
}

export function setSessionCustomLlm({ key, url, model } = {}) {
  const k = (key || '').trim();
  const u = (url || '').trim();
  const m = (model || '').trim();
  if (k) sessionStorage.setItem(CUSTOM_LLM_KEY, k);
  else sessionStorage.removeItem(CUSTOM_LLM_KEY);
  if (u) sessionStorage.setItem(CUSTOM_LLM_URL, u);
  else sessionStorage.removeItem(CUSTOM_LLM_URL);
  if (m) sessionStorage.setItem(CUSTOM_LLM_MODEL, m);
  else sessionStorage.removeItem(CUSTOM_LLM_MODEL);
}

export const defaultPreferences = {
  spokenLanguage: 'en',
  preferredCodeLanguage: 'auto',
  storyFormat: 'anime_manga',
  favoriteGenre: 'shonen_battle',
  storyUniverse: 'auto',
  displayName: 'Code Hero'
};
