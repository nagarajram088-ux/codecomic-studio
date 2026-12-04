const SESSION_KEY = 'codecomic_session_token';
const PREFS_KEY = 'codecomic_preferences_v1';
const GEMINI_KEY = 'codecomic_gemini_api_key';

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

export const defaultPreferences = {
  spokenLanguage: 'en',
  preferredCodeLanguage: 'auto',
  storyFormat: 'anime_manga',
  favoriteGenre: 'shonen_battle',
  storyUniverse: 'auto',
  displayName: 'Code Hero'
};
