const SAFE_DATA_IMAGE_RE = /^data:image\/(?:png|jpeg|webp);base64,[A-Za-z0-9+/=]+$/;
const ALLOWED_SVG_TAGS = new Set([
  'svg', 'defs', 'linearGradient', 'stop', 'pattern', 'g', 'rect',
  'circle', 'ellipse', 'line', 'polygon', 'polyline', 'path', 'text'
]);

export function escapeHtml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function severityStyle(severity) {
  switch (severity) {
    case 'COMPILE_ERROR':
      return { text: 'Compile Error', cls: 'bg-red-600 text-white' };
    case 'RUNTIME_RISK':
      return { text: 'Runtime Risk', cls: 'bg-amber-500 text-slate-950' };
    case 'LOGIC_BUG':
      return { text: 'Logic Bug', cls: 'bg-violet-600 text-white' };
    default:
      return { text: 'Clean Code', cls: 'bg-emerald-600 text-white' };
  }
}

function sanitizeSvgToDocumentFragment(svgText) {
  if (!svgText || typeof svgText !== 'string' || !svgText.trimStart().startsWith('<svg')) {
    return null;
  }
  const parser = new DOMParser();
  const doc = parser.parseFromString(svgText, 'image/svg+xml');
  const root = doc.documentElement;
  if (!root || root.nodeName.toLowerCase() !== 'svg' || doc.querySelector('parsererror')) {
    return null;
  }

  const cleanNode = (node) => {
    const children = Array.from(node.children);
    for (const child of children) {
      if (!ALLOWED_SVG_TAGS.has(child.tagName)) {
        child.remove();
        continue;
      }
      for (const attr of Array.from(child.attributes)) {
        const name = attr.name.toLowerCase();
        const val = attr.value.trim();
        if (name.startsWith('on') || name === 'href' || name === 'xlink:href') {
          child.removeAttribute(attr.name);
        } else if (val.toLowerCase().includes('javascript:')) {
          child.removeAttribute(attr.name);
        }
      }
      cleanNode(child);
    }
  };

  for (const attr of Array.from(root.attributes)) {
    const name = attr.name.toLowerCase();
    if (name.startsWith('on') || name === 'href' || name === 'xlink:href') {
      root.removeAttribute(attr.name);
    }
  }
  cleanNode(root);
  return root;
}

function isSafeImageDataUrl(url) {
  return typeof url === 'string' && SAFE_DATA_IMAGE_RE.test(url);
}

export function renderDiagnosticsList(container, diagnostics) {
  container.innerHTML = '';
  if (!diagnostics || diagnostics.length === 0) {
    const okItem = document.createElement('li');
    okItem.className = 'p-3 rounded-lg border border-emerald-500/40 bg-emerald-500/10 text-xs sm:text-sm';
    okItem.textContent = 'No bugs detected! Your comic walks through the core execution logic step by step.';
    container.appendChild(okItem);
    return;
  }

  for (const diag of diagnostics) {
    const li = document.createElement('li');
    li.className = 'p-3 rounded-lg border border-slate-500/25 bg-slate-900/5 dark:bg-white/5 text-xs space-y-1';

    const topRow = document.createElement('div');
    topRow.className = 'flex items-center justify-between gap-2 font-bold';

    const titleSpan = document.createElement('span');
    titleSpan.textContent = `Line ${diag.line}: ${diag.title}`;

    const typeSpan = document.createElement('span');
    typeSpan.className = 'font-mono text-[11px] px-2 py-0.5 rounded bg-rose-600/15 text-rose-600';
    typeSpan.textContent = diag.errorType;

    topRow.append(titleSpan, typeSpan);

    const exp = document.createElement('p');
    exp.className = 'opacity-85 leading-relaxed';
    exp.textContent = diag.explanation;

    const hint = document.createElement('p');
    hint.className = 'font-mono text-[11px] text-emerald-700 dark:text-emerald-400';
    hint.textContent = `Fix: ${diag.fixHint}`;

    li.append(topRow, exp, hint);
    container.appendChild(li);
  }
}

export function buildPanelElement(panel, isFocused = false) {
  const card = document.createElement('article');
  card.className = `comic-panel flex flex-col${isFocused ? ' ring-4 ring-rose-500' : ''}`;
  card.tabIndex = 0;

  const header = document.createElement('div');
  header.className = 'px-3 py-2 border-b border-slate-500/25 flex flex-col gap-0.5 text-xs bg-slate-900/5';

  const leftTag = document.createElement('span');
  leftTag.className = 'font-mono text-[11px] font-bold uppercase tracking-wider opacity-75 truncate';
  leftTag.textContent = `${panel.chapterLabel} · ${panel.shotType}`;

  const sceneTitle = document.createElement('span');
  sceneTitle.className = 'font-bold text-xs sm:text-sm truncate';
  sceneTitle.textContent = panel.sceneTitle;

  header.append(leftTag, sceneTitle);

  const artContainer = document.createElement('div');
  artContainer.className = 'comic-art-frame bg-slate-950';
  if (isSafeImageDataUrl(panel.aiImageDataUrl)) {
    const img = document.createElement('img');
    img.src = panel.aiImageDataUrl;
    img.alt = `${panel.sceneTitle} artwork`;
    img.loading = 'lazy';
    artContainer.appendChild(img);
  } else {
    const sanitizedSvg = sanitizeSvgToDocumentFragment(panel.svgArtwork);
    if (sanitizedSvg) {
      artContainer.appendChild(document.importNode(sanitizedSvg, true));
    }
  }

  const body = document.createElement('div');
  body.className = 'p-3 space-y-2 flex-1 flex flex-col justify-between';

  const bubble = document.createElement('div');
  bubble.className = 'speech-bubble text-xs sm:text-sm';

  const speaker = document.createElement('div');
  speaker.className = 'text-[11px] font-bold uppercase tracking-wide text-rose-600 mb-0.5';
  speaker.textContent = `${panel.characterName} (${panel.characterRole})`;

  const line = document.createElement('p');
  line.className = 'font-medium leading-snug';
  line.textContent = panel.dialogue;

  bubble.append(speaker, line);

  const caption = document.createElement('p');
  caption.className = 'text-xs opacity-80 leading-relaxed border-l-2 border-amber-500 pl-2';
  caption.textContent = panel.narratorCaption;

  body.append(bubble, caption);
  card.append(header, artContainer, body);
  return card;
}

export function buildExportHtml(result) {
  const safeTitle = escapeHtml(result.comicTitle);
  const safeConcept = escapeHtml(`${result.logicConceptTitle}: ${result.logicConceptExplanation}`);
  const serializer = new XMLSerializer();

  const panelsMarkup = (result.panels || []).map((p) => {
    let artHtml = '';
    if (isSafeImageDataUrl(p.aiImageDataUrl)) {
      artHtml = `<img src="${escapeHtml(p.aiImageDataUrl)}" alt="${escapeHtml(p.sceneTitle)}" style="width:100%"/>`;
    } else {
      const sanitizedSvg = sanitizeSvgToDocumentFragment(p.svgArtwork);
      if (sanitizedSvg) {
        const svgStr = serializer.serializeToString(sanitizedSvg);
        const dataUri = `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svgStr)}`;
        artHtml = `<img src="${dataUri}" alt="${escapeHtml(p.sceneTitle)}" style="width:100%"/>`;
      }
    }
    return `
    <div style="border:3px solid #111;border-radius:12px;overflow:hidden;background:#fff;padding:12px;">
      <div style="font-weight:700;margin-bottom:8px;">${escapeHtml(p.chapterLabel)} — ${escapeHtml(p.sceneTitle)}</div>
      <div>${artHtml}</div>
      <p style="margin:10px 0 4px;font-weight:700;">${escapeHtml(p.characterName)}: "${escapeHtml(p.dialogue)}"</p>
      <p style="margin:0;color:#475569;font-size:13px;">${escapeHtml(p.narratorCaption)}</p>
    </div>`;
  }).join('');

  return `<!DOCTYPE html>
<html lang="${escapeHtml(result.spokenLanguage || 'en')}">
<head><meta charset="utf-8"><title>${safeTitle}</title></head>
<body style="font-family:system-ui,sans-serif;max-width:1000px;margin:24px auto;padding:0 16px;background:#f8fafc;color:#0f172a;">
  <h1>${safeTitle}</h1>
  <p><strong>Detected:</strong> ${escapeHtml(result.detectedLanguage)} | <strong>Error:</strong> ${escapeHtml(result.errorType)}</p>
  <p>${safeConcept}</p>
  <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(320px,1fr));gap:16px;">${panelsMarkup}</div>
  <h2>Fixed Code</h2>
  <pre style="background:#0f172a;color:#6ee7b7;padding:16px;border-radius:8px;overflow:auto;">${escapeHtml(result.fixedCode)}</pre>
</body></html>`;
}
