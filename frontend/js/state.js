const SESSION_KEY = 'codecomic_session_token';
const PREFS_KEY = 'codecomic_preferences_v1';
const GEMINI_KEY = 'codecomic_gemini_api_key';
const CUSTOM_LLM_KEY = 'codecomic_custom_llm_key';
const CUSTOM_LLM_URL = 'codecomic_custom_llm_url';
const CUSTOM_LLM_MODEL = 'codecomic_custom_llm_model';
const CF_ACCOUNT_ID = 'codecomic_cf_account_id';
const CF_API_TOKEN = 'codecomic_cf_api_token';
const HF_TOKEN = 'codecomic_hf_token';
const POLLINATIONS_KEY = 'codecomic_pollinations_key';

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

export function getSessionImageKeys() {
  return {
    cfAccountId: sessionStorage.getItem(CF_ACCOUNT_ID) || '',
    cfToken: sessionStorage.getItem(CF_API_TOKEN) || '',
    hfToken: sessionStorage.getItem(HF_TOKEN) || '',
    pollinationsKey: sessionStorage.getItem(POLLINATIONS_KEY) || ''
  };
}

export function setSessionImageKeys({ cfAccountId, cfToken, hfToken, pollinationsKey } = {}) {
  const acc = (cfAccountId || '').trim();
  const tok = (cfToken || '').trim();
  const hf = (hfToken || '').trim();
  const pol = (pollinationsKey || '').trim();
  if (acc) sessionStorage.setItem(CF_ACCOUNT_ID, acc);
  else sessionStorage.removeItem(CF_ACCOUNT_ID);
  if (tok) sessionStorage.setItem(CF_API_TOKEN, tok);
  else sessionStorage.removeItem(CF_API_TOKEN);
  if (hf) sessionStorage.setItem(HF_TOKEN, hf);
  else sessionStorage.removeItem(HF_TOKEN);
  if (pol) sessionStorage.setItem(POLLINATIONS_KEY, pol);
  else sessionStorage.removeItem(POLLINATIONS_KEY);
}

export function hasAnySessionImageKey() {
  const imgs = getSessionImageKeys();
  const custom = getSessionCustomLlm();
  return Boolean(
    getSessionGeminiKey()
    || (imgs.cfAccountId && imgs.cfToken)
    || imgs.hfToken
    || imgs.pollinationsKey
    || (custom.key && custom.key.startsWith('nvapi-'))
  );
}

export const defaultPreferences = {
  spokenLanguage: 'en',
  preferredCodeLanguage: 'auto',
  storyFormat: 'anime_manga',
  favoriteGenre: 'shonen_battle',
  storyUniverse: 'auto',
  displayName: 'Code Hero'
};
