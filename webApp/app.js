import {
  DEFAULT_DECK_ID,
  addReviewLog,
  createDeck,
  deleteCard,
  deleteDeck,
  getAllCards,
  getAllDecks,
  getAllReviewLogs,
  insertCard,
  prefs,
  updateCard
} from './db.js';
import { calculateStudyStats, scheduleReview } from './srs.js';
import { exportAnkiTsv, exportJsonBackup, parseImportText } from './anki.js';

const LINKS = {
  buyMeACoffee: 'https://buymeacoffee.com/aliiiw',
  githubRepo: 'https://github.com/Aliiiw/FlashCard-Learning',
  privacyPolicy: './privacy-policy.html'
};

const CUSTOM_PRESETS = [
  { name: 'Amethyst', color: '#8B5CF6' },
  { name: 'Sunset', color: '#F97316' },
  { name: 'Rose', color: '#EC4899' },
  { name: 'Ocean Blue', color: '#06B6D4' },
  { name: 'Emerald', color: '#10B981' },
  { name: 'Crimson', color: '#DC2626' }
];

const appEl = document.getElementById('app');
const toastEl = document.getElementById('toast');

const state = {
  route: 'dashboard',
  decks: [],
  cards: [],
  logs: [],
  selectedDeckId: prefs.getSelectedDeckId(),
  themeMode: prefs.getThemeMode(),
  customColor: prefs.getCustomColor(),
  algorithm: prefs.getAlgorithm(),
  // Card List filters
  searchQuery: '',
  langFilter: 'ALL',
  boxFilter: null,
  // Add/Edit form
  editingCard: null,
  formDeckId: DEFAULT_DECK_ID,
  formLang: 'EN',
  formType: 'Word',
  formFront: '',
  formBack: '',
  formPhonetic: '',
  formExample: '',
  formNotes: '',
  isLookingUp: false,
  // Review session
  reviewQueue: [],
  reviewIdx: 0,
  reviewRevealed: false,
  // Import
  importLang: 'EN',
  importType: 'Word',
  importText: '',
  importSummary: null
};

let toastTimer = null;
function showToast(msg) {
  toastEl.textContent = msg;
  toastEl.classList.remove('hidden');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.add('hidden'), 2600);
}

function escapeHtml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function hexToRgb(hex) {
  const clean = hex.replace('#', '');
  const n = parseInt(clean, 16);
  return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}

function mixHex(a, b, t) {
  const [r1, g1, b1] = hexToRgb(a);
  const [r2, g2, b2] = hexToRgb(b);
  const r = Math.round(r1 + (r2 - r1) * t);
  const g = Math.round(g1 + (g2 - g1) * t);
  const bl = Math.round(b1 + (b2 - b1) * t);
  return `rgb(${r}, ${g}, ${bl})`;
}

function applyTheme() {
  const root = document.documentElement.style;
  const metaTheme = document.getElementById('meta-theme-color');
  if (state.themeMode === 'Light') {
    root.setProperty('--bg', '#F3F4F6');
    root.setProperty('--surface', '#E5E7EB');
    root.setProperty('--surface-variant', '#FFFFFF');
    root.setProperty('--on-bg', '#1F2937');
    root.setProperty('--on-surface-variant', '#4B5563');
    root.setProperty('--primary', '#6200EE');
    root.setProperty('--secondary', '#059669');
    root.setProperty('--outline', '#D1D5DB');
    if (metaTheme) metaTheme.setAttribute('content', '#F3F4F6');
  } else if (state.themeMode === 'Custom') {
    const p = state.customColor;
    const bg = mixHex('#090B10', p, 0.16);
    root.setProperty('--bg', bg);
    root.setProperty('--surface', mixHex('#121520', p, 0.24));
    root.setProperty('--surface-variant', mixHex('#151926', p, 0.26));
    root.setProperty('--on-bg', '#FFFFFF');
    root.setProperty('--on-surface-variant', mixHex('#D6DCE8', p, 0.35));
    root.setProperty('--primary', p);
    root.setProperty('--secondary', mixHex(p, '#FFFFFF', 0.25));
    root.setProperty('--outline', mixHex('#2A3142', p, 0.45));
    if (metaTheme) metaTheme.setAttribute('content', bg);
  } else {
    root.setProperty('--bg', '#0F111A');
    root.setProperty('--surface', '#1B1E36');
    root.setProperty('--surface-variant', '#1B1E36');
    root.setProperty('--on-bg', '#FFFFFF');
    root.setProperty('--on-surface-variant', '#A5B4FC');
    root.setProperty('--primary', '#7C4DFF');
    root.setProperty('--secondary', '#10B981');
    root.setProperty('--outline', '#2C3258');
    if (metaTheme) metaTheme.setAttribute('content', '#0F111A');
  }
}

function speakWord(text, lang) {
  if (!('speechSynthesis' in window) || !text) {
    showToast('Speech not supported on this browser');
    return;
  }
  window.speechSynthesis.cancel();
  const u = new SpeechSynthesisUtterance(text);
  u.lang = lang === 'FR' ? 'fr-FR' : 'en-US';
  window.speechSynthesis.speak(u);
}

function isIosSafariNotStandalone() {
  const ua = window.navigator.userAgent;
  const isIos = /iPad|iPhone|iPod/.test(ua);
  const isStandalone = window.navigator.standalone === true || window.matchMedia('(display-mode: standalone)').matches;
  return isIos && !isStandalone && !prefs.isIosBannerDismissed();
}

async function refreshData() {
  const [decks, cards, logs] = await Promise.all([getAllDecks(), getAllCards(), getAllReviewLogs()]);
  state.decks = decks;
  state.cards = cards;
  state.logs = logs;
  if (state.selectedDeckId && !decks.some((d) => d.id === state.selectedDeckId)) {
    state.selectedDeckId = null;
    prefs.setSelectedDeckId(null);
  }
}

function getScopedCards() {
  return state.selectedDeckId == null
    ? state.cards
    : state.cards.filter((c) => c.deckId === state.selectedDeckId);
}

function navigate(route) {
  state.route = route;
  render();
}

function renderDashboard() {
  const now = Date.now();
  const scoped = getScopedCards();
  const dueCount = scoped.filter((c) => (c.nextReviewTimeEpochMs ?? 0) <= now).length;
  const stats = calculateStudyStats(state.logs, now);
  const boxCounts = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
  for (const c of scoped) {
    const b = Math.min(5, Math.max(1, c.box ?? 1));
    boxCounts[b]++;
  }

  const iosBanner = isIosSafariNotStandalone()
    ? `<div class="ios-install-banner">
        <span>📱 <strong>Install on iPhone:</strong> Tap Share <strong>⎋</strong> → <strong>Add to Home Screen</strong> for full offline app mode.</span>
        <button class="btn-text" id="dismiss-ios-banner">✕</button>
      </div>`
    : '';

  const deckChips =
    state.decks.length > 1
      ? `<div class="chips-row">
          <button class="chip ${state.selectedDeckId == null ? 'active' : ''}" data-deck="">All Decks</button>
          ${state.decks
            .map(
              (d) =>
                `<button class="chip ${state.selectedDeckId === d.id ? 'active' : ''}" data-deck="${d.id}">${escapeHtml(d.name)}</button>`
            )
            .join('')}
        </div>`
      : '';

  const heroCard =
    scoped.length === 0
      ? `<div class="card due-card">
          <div style="font-size:18px;font-weight:700;margin-bottom:6px">No flashcards yet</div>
          <div class="muted-text" style="margin-bottom:14px">Add your own words or import an Anki (.tsv) / JSON deck to start learning.</div>
          <div class="btn-row">
            <button class="btn btn-primary" id="hero-add">+ Add Card</button>
            <button class="btn btn-secondary" id="hero-import">Import Anki</button>
          </div>
        </div>`
      : `<div class="card due-card">
          <div class="due-label">Due for Review</div>
          <div class="due-count ${dueCount === 0 ? 'zero' : ''}">${dueCount}</div>
          <button class="btn btn-primary btn-full" id="btn-start-review" ${dueCount === 0 ? 'disabled' : ''}>
            Start Review Session
          </button>
        </div>`;

  const boxMeta = [
    [1, 'Box 1', 'Every 1 day'],
    [2, 'Box 2', 'Every 2 days'],
    [3, 'Box 3', 'Every 4 days'],
    [4, 'Box 4', 'Every 8 days'],
    [5, 'Box 5', 'Every 16 days']
  ];

  appEl.innerHTML = `
    <div class="screen">
      <div class="screen-scroll">
        <h1 class="app-title">Leitner Box</h1>
        <div class="top-actions">
          <button class="btn-text" id="nav-decks">📚 Decks</button>
          <button class="btn-text" id="nav-import">📥 Anki / Import</button>
          <button class="btn-text" id="nav-settings">⚙️ Settings</button>
        </div>
        ${iosBanner}
        ${deckChips}
        <div class="stats-row">
          <div class="stat-chip"><div class="stat-val">🔥 ${stats.currentStreakDays}d</div><div class="stat-lbl">Streak</div></div>
          <div class="stat-chip"><div class="stat-val">✅ ${stats.reviewedTodayCount}</div><div class="stat-lbl">Today</div></div>
          <div class="stat-chip"><div class="stat-val">🎯 ${stats.accuracyPercent}%</div><div class="stat-lbl">Accuracy</div></div>
        </div>
        ${heroCard}
        <div class="boxes-grid">
          ${boxMeta
            .map(
              ([num, title, sub]) => `
            <div class="box-card box-${num}">
              <div class="box-title">${title}</div>
              <div class="box-count">${boxCounts[num]}</div>
              <div class="box-sub">${sub}</div>
            </div>`
            )
            .join('')}
        </div>
      </div>
      <div class="pinned-bottom">
        <div class="btn-row">
          <button class="btn btn-outline" id="btn-add-card">Add Card</button>
          <button class="btn btn-surface" id="btn-word-list">Word List</button>
        </div>
      </div>
    </div>`;

  document.getElementById('dismiss-ios-banner')?.addEventListener('click', () => {
    prefs.dismissIosBanner();
    render();
  });
  document.getElementById('nav-decks')?.addEventListener('click', () => navigate('decks'));
  document.getElementById('nav-import')?.addEventListener('click', () => {
    state.importSummary = null;
    navigate('import');
  });
  document.getElementById('nav-settings')?.addEventListener('click', () => navigate('settings'));
  document.getElementById('hero-add')?.addEventListener('click', () => openAddCard(null));
  document.getElementById('hero-import')?.addEventListener('click', () => navigate('import'));
  document.getElementById('btn-add-card')?.addEventListener('click', () => openAddCard(null));
  document.getElementById('btn-word-list')?.addEventListener('click', () => navigate('list'));
  document.getElementById('btn-start-review')?.addEventListener('click', startReviewSession);

  appEl.querySelectorAll('[data-deck]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const val = btn.getAttribute('data-deck');
      state.selectedDeckId = val ? Number(val) : null;
      prefs.setSelectedDeckId(state.selectedDeckId);
      render();
    });
  });
}

function openAddCard(card) {
  state.editingCard = card;
  state.formDeckId = card?.deckId ?? state.selectedDeckId ?? DEFAULT_DECK_ID;
  state.formLang = card?.language ?? 'EN';
  state.formType = card?.cardType ?? 'Word';
  state.formFront = card?.front ?? '';
  state.formBack = card?.back ?? '';
  state.formPhonetic = card?.phonetic ?? '';
  state.formExample = card?.exampleSentence ?? '';
  state.formNotes = card?.notes ?? '';
  state.isLookingUp = false;
  navigate('add');
}

function renderAddCard() {
  const isEdit = Boolean(state.editingCard);
  appEl.innerHTML = `
    <div class="screen">
      <div class="topbar">
        <button class="btn-text muted" id="btn-back">Back</button>
        <h2 class="topbar-title">${isEdit ? 'Edit Card' : 'Add Card'}</h2>
        <div class="topbar-spacer"></div>
      </div>
      <div class="screen-scroll">
        <span class="field-label">Deck</span>
        <div class="chips-row">
          ${state.decks
            .map(
              (d) =>
                `<button class="chip ${state.formDeckId === d.id ? 'active' : ''}" data-form-deck="${d.id}">${escapeHtml(d.name)}</button>`
            )
            .join('')}
        </div>

        <span class="field-label">Select Language</span>
        <div class="segmented">
          <button class="seg-btn ${state.formLang === 'EN' ? 'active' : ''}" data-form-lang="EN">English</button>
          <button class="seg-btn ${state.formLang === 'FR' ? 'active' : ''}" data-form-lang="FR">French</button>
        </div>

        <span class="field-label">Select Card Type</span>
        <div class="segmented">
          <button class="seg-btn ${state.formType === 'Word' ? 'active-secondary' : ''}" data-form-type="Word">Word</button>
          <button class="seg-btn ${state.formType === 'Phrase' ? 'active-secondary' : ''}" data-form-type="Phrase">Phrase / Idiom</button>
        </div>

        <span class="field-label">Word / Phrase</span>
        <input class="input" id="in-front" lang="${state.formLang.toLowerCase()}" value="${escapeHtml(state.formFront)}" placeholder="e.g. resilient" />

        ${
          state.formLang === 'EN'
            ? `<div style="text-align:right;margin-top:8px">
                <button class="btn btn-outline-subtle" style="height:36px;font-size:13px" id="btn-lookup" ${state.isLookingUp ? 'disabled' : ''}>
                  ${state.isLookingUp ? 'Looking up...' : '✨ Auto-fill IPA & Example'}
                </button>
              </div>`
            : ''
        }

        <span class="field-label">Translation / Meaning</span>
        <input class="input" id="in-back" dir="auto" value="${escapeHtml(state.formBack)}" placeholder="ترجمه فارسی" />

        <span class="field-label">Phonetic / IPA (optional)</span>
        <input class="input" id="in-phonetic" value="${escapeHtml(state.formPhonetic)}" placeholder="/rɪˈzɪl.jənt/" />

        <span class="field-label">Example sentence (optional)</span>
        <input class="input" id="in-example" value="${escapeHtml(state.formExample)}" placeholder="Local economies proved resilient." />

        <span class="field-label">Notes / Mnemonic (optional)</span>
        <input class="input" id="in-notes" value="${escapeHtml(state.formNotes)}" />

        <div style="margin-top:18px;margin-bottom:24px">
          <button class="btn btn-primary btn-full" id="btn-save-card">${isEdit ? 'Update Card' : 'Save Card'}</button>
        </div>
      </div>
    </div>`;

  document.getElementById('btn-back').addEventListener('click', () => navigate(isEdit ? 'list' : 'dashboard'));
  const bindInput = (id, key) => {
    document.getElementById(id).addEventListener('input', (e) => {
      state[key] = e.target.value;
    });
  };
  bindInput('in-front', 'formFront');
  bindInput('in-back', 'formBack');
  bindInput('in-phonetic', 'formPhonetic');
  bindInput('in-example', 'formExample');
  bindInput('in-notes', 'formNotes');

  appEl.querySelectorAll('[data-form-deck]').forEach((b) =>
    b.addEventListener('click', () => {
      state.formDeckId = Number(b.getAttribute('data-form-deck'));
      render();
    })
  );
  appEl.querySelectorAll('[data-form-lang]').forEach((b) =>
    b.addEventListener('click', () => {
      state.formLang = b.getAttribute('data-form-lang');
      render();
    })
  );
  appEl.querySelectorAll('[data-form-type]').forEach((b) =>
    b.addEventListener('click', () => {
      state.formType = b.getAttribute('data-form-type');
      render();
    })
  );

  document.getElementById('btn-lookup')?.addEventListener('click', async () => {
    const word = state.formFront.trim();
    if (!word) return showToast('Enter an English word first');
    state.isLookingUp = true;
    render();
    try {
      const res = await fetch(`https://api.dictionaryapi.dev/api/v2/entries/en/${encodeURIComponent(word)}`);
      if (!res.ok) throw new Error('Not found');
      const json = await res.json();
      const first = json[0];
      const phonetic = first?.phonetic || first?.phonetics?.find((p) => p.text)?.text || '';
      const defObj = first?.meanings?.[0]?.definitions?.[0];
      const example = first?.meanings?.[0]?.definitions?.find((d) => d.example)?.example || '';
      if (!state.formPhonetic && phonetic) state.formPhonetic = phonetic;
      if (!state.formExample && example) state.formExample = example;
      if (!state.formBack && defObj?.definition) state.formBack = defObj.definition;
      showToast('Dictionary details filled!');
    } catch {
      showToast('Word not found in dictionary');
    } finally {
      state.isLookingUp = false;
      render();
    }
  });

  document.getElementById('btn-save-card').addEventListener('click', async () => {
    if (!state.formFront.trim()) return showToast('Please enter a word or phrase');
    if (!state.formBack.trim()) return showToast('Please enter a translation');
    if (state.editingCard) {
      await updateCard({
        ...state.editingCard,
        deckId: state.formDeckId,
        front: state.formFront.trim(),
        back: state.formBack.trim(),
        language: state.formLang,
        cardType: state.formType,
        phonetic: state.formPhonetic.trim(),
        exampleSentence: state.formExample.trim(),
        notes: state.formNotes.trim()
      });
      await refreshData();
      showToast('Card updated!');
      navigate('list');
    } else {
      await insertCard({
        deckId: state.formDeckId,
        front: state.formFront,
        back: state.formBack,
        language: state.formLang,
        cardType: state.formType,
        phonetic: state.formPhonetic,
        exampleSentence: state.formExample,
        notes: state.formNotes
      });
      await refreshData();
      state.formFront = '';
      state.formBack = '';
      state.formPhonetic = '';
      state.formExample = '';
      state.formNotes = '';
      showToast('Card saved!');
      render();
    }
  });
}

function renderWordList() {
  const q = state.searchQuery.toLowerCase();
  const filtered = getScopedCards().filter((c) => {
    const matchQ =
      !q ||
      c.front.toLowerCase().includes(q) ||
      c.back.toLowerCase().includes(q) ||
      (c.exampleSentence || '').toLowerCase().includes(q);
    const matchL = state.langFilter === 'ALL' || c.language === state.langFilter;
    const matchB = state.boxFilter == null || c.box === state.boxFilter;
    return matchQ && matchL && matchB;
  });

  appEl.innerHTML = `
    <div class="screen">
      <div class="topbar">
        <button class="btn-text muted" id="btn-back">Back</button>
        <h2 class="topbar-title">Word List (${filtered.length})</h2>
        <div class="topbar-spacer"></div>
      </div>

      <input class="input" id="in-search" value="${escapeHtml(state.searchQuery)}" placeholder="Search word or translation..." style="margin-bottom:10px" />

      <div class="chips-row">
        ${['ALL', 'EN', 'FR']
          .map((l) => `<button class="chip ${state.langFilter === l ? 'active' : ''}" data-flang="${l}">${l}</button>`)
          .join('')}
        <button class="chip ${state.boxFilter == null ? 'active-secondary' : ''}" data-fbox="">Box: ALL</button>
        ${[1, 2, 3, 4, 5]
          .map((b) => `<button class="chip ${state.boxFilter === b ? 'active-secondary' : ''}" data-fbox="${b}">${b}</button>`)
          .join('')}
      </div>

      <div class="screen-scroll" style="margin-top:6px">
        ${
          filtered.length === 0
            ? `<div class="card" style="text-align:center"><div class="muted-text">No cards match your filter.</div></div>`
            : filtered
                .map(
                  (c) => `
              <div class="card word-item">
                <div class="word-main">
                  <div class="word-front">${escapeHtml(c.front)} <span class="muted-text">(${c.language})</span></div>
                  ${c.phonetic ? `<div class="word-phonetic">${escapeHtml(c.phonetic)}</div>` : ''}
                  <div class="word-back" dir="auto">${escapeHtml(c.back)}</div>
                  <div style="margin-top:6px">
                    <span class="badge">${escapeHtml(c.cardType)}</span>
                    <span class="badge secondary">Box ${c.box}</span>
                  </div>
                </div>
                <div style="display:flex;align-items:center">
                  <button class="icon-btn" data-speak="${c.id}" aria-label="Pronounce">🔊</button>
                  <button class="icon-btn" data-edit="${c.id}" aria-label="Edit">✏️</button>
                  <button class="icon-btn" data-del="${c.id}" aria-label="Delete">🗑️</button>
                </div>
              </div>`
                )
                .join('')
        }
      </div>
    </div>`;

  document.getElementById('btn-back').addEventListener('click', () => navigate('dashboard'));
  const searchInput = document.getElementById('in-search');
  searchInput.addEventListener('input', (e) => {
    state.searchQuery = e.target.value;
    render();
    const el = document.getElementById('in-search');
    el.focus();
    el.setSelectionRange(el.value.length, el.value.length);
  });

  appEl.querySelectorAll('[data-flang]').forEach((b) =>
    b.addEventListener('click', () => {
      state.langFilter = b.getAttribute('data-flang');
      render();
    })
  );
  appEl.querySelectorAll('[data-fbox]').forEach((b) =>
    b.addEventListener('click', () => {
      const v = b.getAttribute('data-fbox');
      state.boxFilter = v ? Number(v) : null;
      render();
    })
  );
  appEl.querySelectorAll('[data-speak]').forEach((b) =>
    b.addEventListener('click', () => {
      const card = state.cards.find((x) => x.id === Number(b.getAttribute('data-speak')));
      if (card) speakWord(card.front, card.language);
    })
  );
  appEl.querySelectorAll('[data-edit]').forEach((b) =>
    b.addEventListener('click', () => {
      const card = state.cards.find((x) => x.id === Number(b.getAttribute('data-edit')));
      if (card) openAddCard(card);
    })
  );
  appEl.querySelectorAll('[data-del]').forEach((b) =>
    b.addEventListener('click', async () => {
      await deleteCard(Number(b.getAttribute('data-del')));
      await refreshData();
      render();
    })
  );
}

function startReviewSession() {
  const now = Date.now();
  state.reviewQueue = getScopedCards()
    .filter((c) => (c.nextReviewTimeEpochMs ?? 0) <= now)
    .sort((a, b) => (a.nextReviewTimeEpochMs ?? 0) - (b.nextReviewTimeEpochMs ?? 0));
  state.reviewIdx = 0;
  state.reviewRevealed = false;
  navigate('review');
}

function renderReview() {
  const total = state.reviewQueue.length;
  const done = state.reviewIdx >= total;
  const card = done ? null : state.reviewQueue[state.reviewIdx];
  const progress = total === 0 ? 100 : Math.round(((state.reviewIdx + 1) * 100) / total);

  appEl.innerHTML = `
    <div class="screen">
      <div class="topbar">
        <button class="btn-text muted" id="btn-quit">Quit</button>
        <h2 class="topbar-title">${state.algorithm === 'SM2' ? 'Review (SM-2)' : 'Review'}</h2>
        <div class="topbar-spacer"></div>
      </div>

      ${
        done
          ? `<div class="card card-lg" style="margin:auto 0;text-align:center;padding:34px 20px">
              <div style="font-size:48px">🎉</div>
              <h3 style="margin:12px 0 6px;font-size:24px">All Caught Up!</h3>
              <div class="muted-text" style="margin-bottom:22px">You have reviewed all due cards for now.</div>
              <button class="btn btn-primary btn-full" id="btn-done-home">Back to Dashboard</button>
            </div>`
          : `<div class="progress-track"><div class="progress-fill" style="width:${progress}%"></div></div>
            <div class="muted-text" style="text-align:center;margin-bottom:14px">${state.reviewIdx + 1} / ${total}</div>
            <div class="card card-lg review-card">
              <div style="display:flex;align-items:center;justify-content:space-between">
                <div>
                  <span class="badge">${card.language}</span>
                  <span class="badge secondary">${escapeHtml(card.cardType)}</span>
                </div>
                <span class="muted-text" style="font-weight:700">Box ${card.box}</span>
              </div>

              <div class="review-center">
                <div class="review-word">
                  <span>${escapeHtml(card.front)}</span>
                  <button class="icon-btn" id="btn-review-speak" aria-label="Pronounce">🔊</button>
                </div>
                ${card.phonetic ? `<div class="word-phonetic">${escapeHtml(card.phonetic)}</div>` : ''}
                <div class="review-answer ${state.reviewRevealed ? 'visible' : ''}">
                  <div class="review-translation" dir="auto">${state.reviewRevealed ? escapeHtml(card.back) : '&nbsp;'}</div>
                  ${state.reviewRevealed && card.exampleSentence ? `<div class="review-example">"${escapeHtml(card.exampleSentence)}"</div>` : ''}
                  ${state.reviewRevealed && card.notes ? `<div class="muted-text" style="margin-top:8px">${escapeHtml(card.notes)}</div>` : ''}
                </div>
              </div>

              <div>
                ${
                  !state.reviewRevealed
                    ? `<button class="btn btn-primary btn-full" id="btn-reveal">Reveal Answer</button>`
                    : state.algorithm === 'SM2'
                    ? `<div class="sm2-row">
                        <button class="sm2-btn" style="background:#EF4444" data-rate="AGAIN">Again</button>
                        <button class="sm2-btn" style="background:#F59E0B" data-rate="HARD">Hard</button>
                        <button class="sm2-btn" style="background:#10B981" data-rate="GOOD">Good</button>
                        <button class="sm2-btn" style="background:#3B82F6" data-rate="EASY">Easy</button>
                      </div>`
                    : `<div class="btn-row">
                        <button class="btn btn-danger" data-rate="AGAIN">Incorrect</button>
                        <button class="btn btn-secondary" data-rate="GOOD">Correct</button>
                      </div>`
                }
              </div>
            </div>`
      }
    </div>`;

  document.getElementById('btn-quit').addEventListener('click', () => {
    window.speechSynthesis?.cancel();
    navigate('dashboard');
  });
  document.getElementById('btn-done-home')?.addEventListener('click', () => navigate('dashboard'));
  document.getElementById('btn-review-speak')?.addEventListener('click', () => speakWord(card.front, card.language));
  document.getElementById('btn-reveal')?.addEventListener('click', () => {
    state.reviewRevealed = true;
    render();
  });

  appEl.querySelectorAll('[data-rate]').forEach((btn) =>
    btn.addEventListener('click', async () => {
      const rating = btn.getAttribute('data-rate');
      const now = Date.now();
      const updated = scheduleReview(card, rating, state.algorithm, now);
      await updateCard(updated);
      await addReviewLog({
        cardId: card.id,
        deckId: card.deckId,
        isCorrect: rating !== 'AGAIN',
        rating,
        reviewedAtEpochMs: now
      });
      await refreshData();
      state.reviewIdx++;
      state.reviewRevealed = false;
      render();
    })
  );
}

function renderDecks() {
  const now = Date.now();
  appEl.innerHTML = `
    <div class="screen">
      <div class="topbar">
        <button class="btn-text muted" id="btn-back">Back</button>
        <h2 class="topbar-title">Decks</h2>
        <div class="topbar-spacer"></div>
      </div>

      <div class="card">
        <div class="section-title">Create Custom Deck</div>
        <input class="input" id="in-deck-name" placeholder="Deck Name (e.g. IELTS Vocabulary)" style="margin-bottom:8px" />
        <div class="segmented" style="margin-bottom:10px">
          <button class="seg-btn active" id="deck-lang-en" data-new-lang="EN">English</button>
          <button class="seg-btn" id="deck-lang-fr" data-new-lang="FR">French</button>
        </div>
        <button class="btn btn-primary btn-full" id="btn-create-deck">+ Create Deck</button>
      </div>

      <div style="display:flex;justify-content:space-between;align-items:center;margin:4px 0 8px">
        <strong style="font-size:16px">Your Decks</strong>
        <button class="btn-text" id="btn-show-all-decks">Show All Decks</button>
      </div>

      <div class="screen-scroll">
        ${state.decks
          .map((d) => {
            const dCards = state.cards.filter((c) => c.deckId === d.id);
            const due = dCards.filter((c) => (c.nextReviewTimeEpochMs ?? 0) <= now).length;
            const selected = state.selectedDeckId === d.id;
            return `<div class="card word-item" style="${selected ? 'border:2px solid var(--primary)' : ''};cursor:pointer" data-select-deck="${d.id}">
              <div class="word-main">
                <div class="word-front">${escapeHtml(d.name)} <span class="badge">${d.frontLanguage} → FA</span></div>
                <div class="muted-text" style="margin-top:4px;color:var(--secondary)">${dCards.length} cards • ${due} due</div>
              </div>
              ${d.id !== DEFAULT_DECK_ID ? `<button class="icon-btn" data-del-deck="${d.id}" aria-label="Delete deck">🗑️</button>` : ''}
            </div>`;
          })
          .join('')}
      </div>
    </div>`;

  let newDeckLang = 'EN';
  document.getElementById('btn-back').addEventListener('click', () => navigate('dashboard'));
  document.getElementById('btn-show-all-decks').addEventListener('click', () => {
    state.selectedDeckId = null;
    prefs.setSelectedDeckId(null);
    showToast('Showing all decks');
    render();
  });

  appEl.querySelectorAll('[data-new-lang]').forEach((b) =>
    b.addEventListener('click', () => {
      newDeckLang = b.getAttribute('data-new-lang');
      document.getElementById('deck-lang-en').classList.toggle('active', newDeckLang === 'EN');
      document.getElementById('deck-lang-fr').classList.toggle('active', newDeckLang === 'FR');
    })
  );

  document.getElementById('btn-create-deck').addEventListener('click', async () => {
    const name = document.getElementById('in-deck-name').value.trim();
    if (!name) return showToast('Please enter a deck name');
    const newId = await createDeck({ name, frontLanguage: newDeckLang });
    state.selectedDeckId = newId;
    prefs.setSelectedDeckId(newId);
    await refreshData();
    showToast(`Deck "${name}" created!`);
    render();
  });

  appEl.querySelectorAll('[data-select-deck]').forEach((el) =>
    el.addEventListener('click', (e) => {
      if (e.target.closest('[data-del-deck]')) return;
      state.selectedDeckId = Number(el.getAttribute('data-select-deck'));
      prefs.setSelectedDeckId(state.selectedDeckId);
      render();
    })
  );

  appEl.querySelectorAll('[data-del-deck]').forEach((b) =>
    b.addEventListener('click', async (e) => {
      e.stopPropagation();
      const id = Number(b.getAttribute('data-del-deck'));
      await deleteDeck(id);
      if (state.selectedDeckId === id) {
        state.selectedDeckId = null;
        prefs.setSelectedDeckId(null);
      }
      await refreshData();
      showToast('Deck deleted');
      render();
    })
  );
}

async function shareOrDownload(filename, content, mimeType) {
  try {
    const file = new File([content], filename, { type: mimeType });
    if (navigator.canShare && navigator.canShare({ files: [file] })) {
      await navigator.share({ title: filename, files: [file] });
      return;
    }
  } catch {
    // User cancelled or share unsupported, fall back to download
  }
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
  showToast(`Downloaded ${filename}`);
}

function renderImport() {
  appEl.innerHTML = `
    <div class="screen">
      <div class="topbar">
        <button class="btn-text muted" id="btn-back">Back</button>
        <h2 class="topbar-title">Import & Export</h2>
        <div class="topbar-spacer"></div>
      </div>

      <div class="screen-scroll">
        <span class="field-label">Target Language</span>
        <div class="segmented">
          <button class="seg-btn ${state.importLang === 'EN' ? 'active' : ''}" data-ilang="EN">English</button>
          <button class="seg-btn ${state.importLang === 'FR' ? 'active' : ''}" data-ilang="FR">French</button>
        </div>

        <span class="field-label">Card Type</span>
        <div class="segmented">
          <button class="seg-btn ${state.importType === 'Word' ? 'active' : ''}" data-itype="Word">Word</button>
          <button class="seg-btn ${state.importType === 'Phrase' ? 'active' : ''}" data-itype="Phrase">Phrase / Idiom</button>
        </div>

        ${
          state.importSummary
            ? `<div class="card" style="border:1px solid var(--secondary);margin-top:14px">
                <strong style="color:var(--secondary)">Import Completed!</strong>
                <div style="margin-top:4px">Imported: ${state.importSummary.imported} new cards • Skipped: ${state.importSummary.skipped} duplicates.</div>
              </div>`
            : ''
        }

        <span class="field-label">Paste Anki .tsv, text (word -> translation), or Android JSON backup</span>
        <textarea class="textarea" id="in-import" placeholder="appearance -> ظاهر&#10;resilient&#9;تاب‌آور">${escapeHtml(state.importText)}</textarea>

        <input type="file" id="file-picker" accept=".txt,.tsv,.csv,.json,text/plain,application/json" class="hidden" />

        <div class="btn-row" style="margin-top:12px">
          <button class="btn btn-surface" id="btn-pick-file">📁 Pick File</button>
          <button class="btn btn-primary" id="btn-do-import">Import</button>
        </div>

        <div class="card" style="margin-top:18px">
          <div class="section-title">Export & Sync with Android / Anki</div>
          <div class="muted-text" style="margin-bottom:12px">Export your cards as Anki-compatible .tsv or JSON backup to move decks between iPhone and Android.</div>
          <div class="btn-row">
            <button class="btn btn-outline-subtle" id="btn-exp-tsv">Export Anki .tsv</button>
            <button class="btn btn-outline-subtle" id="btn-exp-json">JSON Backup</button>
          </div>
        </div>
      </div>
    </div>`;

  document.getElementById('btn-back').addEventListener('click', () => navigate('dashboard'));
  document.getElementById('in-import').addEventListener('input', (e) => {
    state.importText = e.target.value;
  });
  appEl.querySelectorAll('[data-ilang]').forEach((b) =>
    b.addEventListener('click', () => {
      state.importLang = b.getAttribute('data-ilang');
      render();
    })
  );
  appEl.querySelectorAll('[data-itype]').forEach((b) =>
    b.addEventListener('click', () => {
      state.importType = b.getAttribute('data-itype');
      render();
    })
  );

  const fileInput = document.getElementById('file-picker');
  document.getElementById('btn-pick-file').addEventListener('click', () => fileInput.click());
  fileInput.addEventListener('change', async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    state.importText = await file.text();
    render();
    showToast(`Loaded ${file.name}`);
  });

  document.getElementById('btn-do-import').addEventListener('click', async () => {
    const parsed = parseImportText(state.importText);
    if (parsed.length === 0) return showToast('No valid word pairs found');
    const targetDeckId = state.selectedDeckId ?? DEFAULT_DECK_ID;
    const existing = new Set(
      state.cards
        .filter((c) => c.deckId === targetDeckId)
        .map((c) => c.front.trim().toLowerCase())
    );
    let imported = 0;
    let skipped = 0;
    for (const item of parsed) {
      const key = item.front.toLowerCase();
      if (existing.has(key)) {
        skipped++;
        continue;
      }
      existing.add(key);
      await insertCard({
        deckId: targetDeckId,
        front: item.front,
        back: item.back,
        language: item.language || state.importLang,
        cardType: item.cardType || state.importType,
        phonetic: item.phonetic || '',
        exampleSentence: item.exampleSentence || '',
        notes: item.notes || ''
      });
      imported++;
    }
    await refreshData();
    state.importText = '';
    state.importSummary = { imported, skipped };
    showToast(`Imported ${imported} cards!`);
    render();
  });

  document.getElementById('btn-exp-tsv').addEventListener('click', () => {
    const tsv = exportAnkiTsv(getScopedCards());
    shareOrDownload('leitner-box-anki.tsv', tsv, 'text/tab-separated-values');
  });
  document.getElementById('btn-exp-json').addEventListener('click', () => {
    const json = exportJsonBackup(getScopedCards());
    shareOrDownload('leitner-box-backup.json', json, 'application/json');
  });
}

function renderSettings() {
  appEl.innerHTML = `
    <div class="screen">
      <div class="topbar">
        <button class="btn-text muted" id="btn-back">Back</button>
        <h2 class="topbar-title">Settings</h2>
        <div class="topbar-spacer"></div>
      </div>

      <div class="screen-scroll">
        <div class="card">
          <div class="section-title">Spaced Repetition Engine</div>
          <div class="muted-text" style="margin-bottom:12px">Choose classic 5-box Leitner or Anki-style SM-2 (Again / Hard / Good / Easy).</div>
          <div class="segmented">
            <button class="seg-btn ${state.algorithm === 'LEITNER' ? 'active' : ''}" data-alg="LEITNER">Leitner 5-Box</button>
            <button class="seg-btn ${state.algorithm === 'SM2' ? 'active' : ''}" data-alg="SM2">SM-2 (Anki)</button>
          </div>
        </div>

        <div class="card">
          <div class="section-title">Appearance</div>
          <div class="segmented" style="margin-top:8px">
            ${['Dark', 'Light', 'Custom']
              .map((m) => `<button class="seg-btn ${state.themeMode === m ? 'active' : ''}" data-theme="${m}">${m}</button>`)
              .join('')}
          </div>
          ${
            state.themeMode === 'Custom'
              ? `<div class="color-dots">
                  ${CUSTOM_PRESETS.map(
                    (p) =>
                      `<button class="color-dot ${state.customColor === p.color ? 'selected' : ''}" style="background:${p.color}" data-color="${p.color}" aria-label="${p.name}"></button>`
                  ).join('')}
                </div>`
              : ''
          }
        </div>

        <div class="card">
          <div class="section-title">Install on iPhone / iPad (PWA)</div>
          <div class="muted-text">Open this app in <strong>Safari</strong>, tap the <strong>Share ⎋</strong> button, then tap <strong>Add to Home Screen</strong>. All flashcards stay 100% offline on your device.</div>
        </div>

        <div class="card">
          <div class="section-title">Open-Source & Support</div>
          <div class="muted-text" style="margin-bottom:12px">This iOS & Web PWA is 100% free, offline-first, and ad-free. If it helps you study, consider buying me a coffee!</div>
          <a class="btn btn-coffee btn-full" href="${LINKS.buyMeACoffee}" target="_blank" rel="noopener noreferrer">☕ Buy Me a Coffee</a>
          <div style="display:flex;justify-content:space-between;margin-top:10px">
            <a class="btn-text muted" href="${LINKS.githubRepo}" target="_blank" rel="noopener noreferrer">GitHub Open Source</a>
            <a class="btn-text muted" href="${LINKS.privacyPolicy}" target="_blank" rel="noopener noreferrer">Privacy Policy</a>
          </div>
        </div>
      </div>
    </div>`;

  document.getElementById('btn-back').addEventListener('click', () => navigate('dashboard'));
  appEl.querySelectorAll('[data-alg]').forEach((b) =>
    b.addEventListener('click', () => {
      state.algorithm = b.getAttribute('data-alg');
      prefs.setAlgorithm(state.algorithm);
      render();
    })
  );
  appEl.querySelectorAll('[data-theme]').forEach((b) =>
    b.addEventListener('click', () => {
      state.themeMode = b.getAttribute('data-theme');
      prefs.setThemeMode(state.themeMode);
      applyTheme();
      render();
    })
  );
  appEl.querySelectorAll('[data-color]').forEach((b) =>
    b.addEventListener('click', () => {
      state.customColor = b.getAttribute('data-color');
      state.themeMode = 'Custom';
      prefs.setCustomColor(state.customColor);
      prefs.setThemeMode('Custom');
      applyTheme();
      render();
    })
  );
}

function render() {
  switch (state.route) {
    case 'add': renderAddCard(); break;
    case 'list': renderWordList(); break;
    case 'review': renderReview(); break;
    case 'decks': renderDecks(); break;
    case 'import': renderImport(); break;
    case 'settings': renderSettings(); break;
    default: renderDashboard(); break;
  }
}

async function boot() {
  applyTheme();
  await refreshData();
  render();
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
}

boot();
