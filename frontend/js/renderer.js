const SAFE_DATA_IMAGE_RE = /^data:image\/(?:png|jpeg|webp);base64,[A-Za-z0-9+/=]+$/;
const ALLOWED_SVG_TAGS = new Set([
  'svg', 'defs', 'linearGradient', 'radialGradient', 'stop', 'pattern', 'g', 'rect',
  'circle', 'ellipse', 'line', 'polygon', 'polyline', 'path', 'text', 'animate', 'animateTransform'
]);
const ALLOWED_ANIMATE_ATTRS = new Set([
  'transform', 'opacity', 'r', 'cx', 'cy', 'x', 'y', 'stroke-dashoffset'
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
        } else if ((child.tagName === 'animate' || child.tagName === 'animateTransform')
          && name === 'attributename' && !ALLOWED_ANIMATE_ATTRS.has(val)) {
          child.remove();
          break;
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

function createArtLayer(panel) {
  const artContainer = document.createElement('div');
  artContainer.className = 'comic-bg-layer';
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
  return artContainer;
}

export function buildPanelElement(panel, isFocused = false) {
  const num = Number(panel.panelNumber || 1);
  const isWide = num === 1 || num >= 6;
  const isCloseUp = num === 4;

  const card = document.createElement('article');
  card.className = `comic-spread-panel${isWide ? ' md:col-span-2 is-wide-banner' : ''}${isCloseUp ? ' is-closeup-panel' : ''}${isFocused ? ' ring-4 ring-rose-500' : ''}`;
  card.tabIndex = 0;

  if (!isWide) {
    const stepBar = document.createElement('div');
    stepBar.className = 'comic-step-bar flex items-center justify-between gap-2';
    const titleSpan = document.createElement('span');
    titleSpan.className = 'truncate';
    titleSpan.textContent = panel.sceneTitle;
    const tagSpan = document.createElement('span');
    tagSpan.className = 'text-[10px] font-mono opacity-80 shrink-0';
    tagSpan.textContent = panel.chapterLabel;
    stepBar.append(titleSpan, tagSpan);
    card.appendChild(stepBar);
  }

  const artWrapper = document.createElement('div');
  artWrapper.className = 'relative flex-1 flex flex-col justify-between';
  artWrapper.appendChild(createArtLayer(panel));

  const overlay = document.createElement('div');
  overlay.className = 'comic-overlay-layer';

  const makeBubble = (speakerName, speakerRole, text, isSecondary = false) => {
    const bubble = document.createElement('div');
    bubble.className = `speech-bubble-comic${isSecondary ? ' is-secondary' : ''}`;
    const spk = document.createElement('strong');
    spk.className = 'block text-[10px] uppercase tracking-wider text-rose-700 mb-0.5';
    spk.textContent = speakerRole ? `${speakerName} (${speakerRole})` : speakerName;
    const body = document.createElement('span');
    body.textContent = text;
    bubble.append(spk, body);
    return bubble;
  };

  if (num === 1) {
    const topFlex = document.createElement('div');
    topFlex.className = 'flex flex-col sm:flex-row sm:items-center justify-between gap-2';

    const parchment = document.createElement('div');
    parchment.className = 'parchment-box sm:max-w-[48%]';
    parchment.textContent = panel.narratorCaption;

    const sfx = document.createElement('div');
    sfx.className = 'comic-sfx-stamp shrink-0 self-end sm:self-center px-1';
    sfx.textContent = panel.sfxText;

    topFlex.append(parchment, sfx);
    overlay.appendChild(topFlex);

    const bubbleRow = document.createElement('div');
    bubbleRow.className = panel.secondaryCharacterName && panel.secondaryDialogue ? 'dual-bubble-row' : '';
    bubbleRow.appendChild(makeBubble(panel.characterName, panel.characterRole, panel.dialogue, false));
    if (panel.secondaryCharacterName && panel.secondaryDialogue) {
      bubbleRow.appendChild(makeBubble(panel.secondaryCharacterName, 'Response', panel.secondaryDialogue, true));
    }
    overlay.appendChild(bubbleRow);
  } else if (num >= 7) {
    const finaleWrap = document.createElement('div');
    finaleWrap.className = 'flex flex-col sm:flex-row items-center justify-center gap-3 px-2 py-1';

    const scrollBox = document.createElement('div');
    scrollBox.className = 'parchment-scroll-finale max-w-2xl';
    const scrollTitle = document.createElement('div');
    scrollTitle.className = 'font-display text-lg sm:text-xl tracking-wide text-amber-950 mb-0.5';
    scrollTitle.textContent = panel.sceneTitle;
    const scrollMoral = document.createElement('p');
    scrollMoral.className = 'text-xs sm:text-sm font-bold leading-snug text-stone-900';
    scrollMoral.textContent = panel.dialogue;
    scrollBox.append(scrollTitle, scrollMoral);

    if (panel.secondaryCharacterName && panel.secondaryDialogue) {
      const replyLine = document.createElement('p');
      replyLine.className = 'text-[11px] font-bold text-rose-700 mt-1';
      replyLine.textContent = `${panel.secondaryCharacterName}: "${panel.secondaryDialogue}"`;
      scrollBox.appendChild(replyLine);
    }

    const scrollSub = document.createElement('p');
    scrollSub.className = 'text-[11px] font-medium text-stone-700 mt-1';
    scrollSub.textContent = panel.narratorCaption;
    scrollBox.appendChild(scrollSub);

    const sfx = document.createElement('div');
    sfx.className = 'comic-sfx-stamp shrink-0';
    sfx.textContent = panel.sfxText;

    finaleWrap.append(scrollBox, sfx);
    overlay.appendChild(finaleWrap);
  } else {
    const midTop = document.createElement('div');
    midTop.className = 'flex items-start justify-between gap-2';

    const bubbleGroup = document.createElement('div');
    bubbleGroup.className = `flex-1 ${panel.secondaryCharacterName && panel.secondaryDialogue ? 'dual-bubble-row' : ''}`;
    bubbleGroup.appendChild(makeBubble(panel.characterName, panel.characterRole, panel.dialogue, false));
    if (panel.secondaryCharacterName && panel.secondaryDialogue) {
      bubbleGroup.appendChild(makeBubble(panel.secondaryCharacterName, 'Reaction', panel.secondaryDialogue, true));
    }

    const sfx = document.createElement('div');
    sfx.className = `comic-sfx-stamp shrink-0 pt-1${num === 5 || num === 6 ? ' is-danger' : ''}`;
    sfx.textContent = panel.sfxText;

    midTop.append(bubbleGroup, sfx);

    if (num === 6) {
      const splitBadges = document.createElement('div');
      splitBadges.className = 'grid grid-cols-2 gap-1.5 text-[10px] font-bold text-center';
      const leftWarn = document.createElement('div');
      leftWarn.className = 'px-2 py-1 rounded bg-red-700 text-white border border-amber-300/60';
      leftWarn.textContent = 'Challenge / Edge Alert';
      const rightWarn = document.createElement('div');
      rightWarn.className = 'px-2 py-1 rounded bg-emerald-700 text-white border border-amber-300/60';
      rightWarn.textContent = panel.codeOverlay || 'Verified Guard';
      splitBadges.append(leftWarn, rightWarn);
      overlay.append(midTop, splitBadges);
    } else {
      overlay.appendChild(midTop);
    }

    const bottomParchment = document.createElement('div');
    bottomParchment.className = 'parchment-box';
    bottomParchment.textContent = panel.narratorCaption;
    overlay.appendChild(bottomParchment);
  }

  artWrapper.appendChild(overlay);
  card.appendChild(artWrapper);
  return card;
}

export function buildExportHtml(result) {
  const safeTitle = escapeHtml(result.comicTitle);
  const safeConcept = escapeHtml(`${result.logicConceptTitle}: ${result.logicConceptExplanation}`);
  const serializer = new XMLSerializer();

  const panelsMarkup = (result.panels || []).map((p) => {
    const num = Number(p.panelNumber || 1);
    const wideStyle = (num === 1 || num >= 6) ? 'grid-column:1 / -1;' : '';
    let artHtml = '';
    if (isSafeImageDataUrl(p.aiImageDataUrl)) {
      artHtml = `<img src="${escapeHtml(p.aiImageDataUrl)}" alt="${escapeHtml(p.sceneTitle)}" style="width:100%;display:block;max-height:260px;object-fit:cover;"/>`;
    } else {
      const sanitizedSvg = sanitizeSvgToDocumentFragment(p.svgArtwork);
      if (sanitizedSvg) {
        const svgStr = serializer.serializeToString(sanitizedSvg);
        const dataUri = `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svgStr)}`;
        artHtml = `<img src="${dataUri}" alt="${escapeHtml(p.sceneTitle)}" style="width:100%;display:block;max-height:260px;object-fit:cover;"/>`;
      }
    }
    const secondaryHtml = (p.secondaryCharacterName && p.secondaryDialogue)
      ? `<div style="background:#fef9c3;color:#110c08;border:2px solid #78350f;border-radius:12px;padding:7px 10px;font-size:13px;"><strong>${escapeHtml(p.secondaryCharacterName)}:</strong> "${escapeHtml(p.secondaryDialogue)}"</div>`
      : '';
    return `
    <div style="${wideStyle}border:3px solid #2b180b;border-radius:10px;overflow:hidden;background:#1a120d;color:#f8fafc;">
      <div style="background:#1b1109;color:#fde68a;border-bottom:2px solid #d4a64a;padding:6px 10px;font-weight:800;font-size:13px;">${escapeHtml(p.sceneTitle)}</div>
      <div>${artHtml}</div>
      <div style="padding:10px;background:#1a120d;display:flex;flex-direction:column;gap:6px;">
        <div style="background:#fffdf8;color:#110c08;border:2px solid #110c08;border-radius:12px;padding:7px 10px;font-size:13px;">
          <strong>${escapeHtml(p.characterName)}:</strong> "${escapeHtml(p.dialogue)}"
        </div>
        ${secondaryHtml}
        <div style="background:#f3dfb4;color:#1c1005;border:2px solid #2b180b;border-radius:6px;padding:6px 9px;font-size:12px;font-weight:600;">
          ${escapeHtml(p.narratorCaption)} <span style="float:right;color:#b45309;font-weight:900;">${escapeHtml(p.sfxText)}</span>
        </div>
      </div>
    </div>`;
  }).join('');

  return `<!DOCTYPE html>
<html lang="${escapeHtml(result.spokenLanguage || 'en')}">
<head><meta charset="utf-8"><title>${safeTitle}</title></head>
<body style="font-family:system-ui,sans-serif;max-width:1040px;margin:24px auto;padding:0 16px;background:#f8f6f0;color:#0f172a;">
  <h1>${safeTitle}</h1>
  <p><strong>Mode:</strong> ${escapeHtml(result.detectedLanguage)} | <strong>Focus:</strong> ${escapeHtml(result.errorType)}</p>
  <p>${safeConcept}</p>
  <div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;background:#14100d;padding:12px;border-radius:12px;">${panelsMarkup}</div>
  <h2>Notes / Fixed Code</h2>
  <pre style="background:#0f172a;color:#6ee7b7;padding:16px;border-radius:8px;overflow:auto;">${escapeHtml(result.fixedCode)}</pre>
</body></html>`;
}
