import { getOrCreateSessionToken, getSessionCustomLlm, getSessionGeminiKey, getSessionImageKeys } from './state.js';

const API_BASE = window.CODECOMIC_API_BASE || '';

function buildHeaders(path, extra = {}) {
  const headers = {
    'Content-Type': 'application/json',
    'X-Session-Token': getOrCreateSessionToken(),
    ...extra
  };
  if (path.startsWith('/api/v1/analyze') || path.startsWith('/api/health')) {
    const geminiKey = getSessionGeminiKey();
    if (geminiKey) {
      headers['X-Gemini-Api-Key'] = geminiKey;
    }
    const imgKeys = getSessionImageKeys();
    if (imgKeys.cfAccountId) headers['X-Cloudflare-Account-Id'] = imgKeys.cfAccountId;
    if (imgKeys.cfToken) headers['X-Cloudflare-Api-Token'] = imgKeys.cfToken;
    if (imgKeys.hfToken) headers['X-Hf-Api-Key'] = imgKeys.hfToken;
    if (imgKeys.pollinationsKey) headers['X-Pollinations-Api-Key'] = imgKeys.pollinationsKey;
    const customLlm = getSessionCustomLlm();
    if (customLlm.key) {
      headers['X-Custom-Llm-Key'] = customLlm.key;
    }
    if (path.startsWith('/api/v1/analyze')) {
      if (customLlm.url) {
        headers['X-Custom-Llm-Url'] = customLlm.url;
      }
      if (customLlm.model) {
        headers['X-Custom-Llm-Model'] = customLlm.model;
      }
    }
  }
  return headers;
}

async function requestJson(path, options = {}) {
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: buildHeaders(path, options.headers || {})
  });
  if (response.status === 204) {
    return null;
  }
  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = null;
    }
  }
  if (!response.ok) {
    const msg = data?.error?.message || `Request failed with status ${response.status}`;
    const err = new Error(msg);
    err.status = response.status;
    err.details = data?.error?.details || null;
    throw err;
  }
  return data;
}

export async function fetchHealth() {
  return requestJson('/api/health', { method: 'GET' });
}

export async function fetchPreferences() {
  return requestJson('/api/v1/preferences', { method: 'GET' });
}

export async function savePreferences(prefs) {
  return requestJson('/api/v1/preferences', {
    method: 'PUT',
    body: JSON.stringify(prefs)
  });
}

export async function analyzeCode(payload, signal) {
  return requestJson('/api/v1/analyze', {
    method: 'POST',
    body: JSON.stringify(payload),
    signal
  });
}

export async function fetchHistory(limit = 15) {
  return requestJson(`/api/v1/history?limit=${encodeURIComponent(limit)}`, { method: 'GET' });
}

export async function fetchSharedComic(slug) {
  return requestJson(`/api/v1/share/${encodeURIComponent(slug)}`, { method: 'GET' });
}

export async function deleteHistoryRun(id) {
  return requestJson(`/api/v1/history/${encodeURIComponent(id)}`, { method: 'DELETE' });
}
