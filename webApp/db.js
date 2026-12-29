const DB_NAME = 'flashcard_learning_pwa_db';
const DB_VERSION = 1;
export const DEFAULT_DECK_ID = 1;

let dbPromise = null;

function openDb() {
  if (dbPromise) return dbPromise;
  dbPromise = new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = (event) => {
      const db = event.target.result;
      if (!db.objectStoreNames.contains('decks')) {
        const deckStore = db.createObjectStore('decks', { keyPath: 'id', autoIncrement: true });
        deckStore.put({
          id: DEFAULT_DECK_ID,
          name: 'My Vocabulary',
          frontLanguage: 'EN',
          backLanguage: 'FA',
          description: 'Personal vocabulary deck',
          isBuiltIn: true,
          createdAtEpochMs: 0
        });
      }
      if (!db.objectStoreNames.contains('cards')) {
        const cardStore = db.createObjectStore('cards', { keyPath: 'id', autoIncrement: true });
        cardStore.createIndex('deckId', 'deckId', { unique: false });
      }
      if (!db.objectStoreNames.contains('reviewLogs')) {
        db.createObjectStore('reviewLogs', { keyPath: 'id', autoIncrement: true });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
  return dbPromise;
}

async function runTx(storeName, mode, fn) {
  const db = await openDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, mode);
    const store = tx.objectStore(storeName);
    const result = fn(store);
    tx.oncomplete = () => resolve(result?.result ?? result);
    tx.onerror = () => reject(tx.error);
  });
}

export async function getAllDecks() {
  const decks = await runTx('decks', 'readonly', (s) => s.getAll());
  if (!decks.some((d) => d.id === DEFAULT_DECK_ID)) {
    await runTx('decks', 'readwrite', (s) =>
      s.put({
        id: DEFAULT_DECK_ID,
        name: 'My Vocabulary',
        frontLanguage: 'EN',
        backLanguage: 'FA',
        description: 'Personal vocabulary deck',
        isBuiltIn: true,
        createdAtEpochMs: 0
      })
    );
    return runTx('decks', 'readonly', (s) => s.getAll());
  }
  return decks;
}

export async function createDeck(deck) {
  return runTx('decks', 'readwrite', (s) =>
    s.add({
      name: deck.name.trim(),
      frontLanguage: deck.frontLanguage || 'EN',
      backLanguage: 'FA',
      description: (deck.description || '').trim(),
      isBuiltIn: false,
      createdAtEpochMs: Date.now()
    })
  );
}

export async function deleteDeck(deckId) {
  if (deckId === DEFAULT_DECK_ID) return;
  const allCards = await getAllCards();
  const toDelete = allCards.filter((c) => c.deckId === deckId);
  for (const c of toDelete) {
    await deleteCard(c.id);
  }
  await runTx('decks', 'readwrite', (s) => s.delete(deckId));
}

export async function getAllCards() {
  const cards = await runTx('cards', 'readonly', (s) => s.getAll());
  return cards.sort((a, b) => (b.createdAtEpochMs ?? 0) - (a.createdAtEpochMs ?? 0));
}

export async function insertCard(card) {
  const now = Date.now();
  return runTx('cards', 'readwrite', (s) =>
    s.add({
      deckId: card.deckId ?? DEFAULT_DECK_ID,
      front: card.front.trim(),
      back: card.back.trim(),
      language: card.language || 'EN',
      cardType: card.cardType || 'Word',
      box: card.box ?? 1,
      nextReviewTimeEpochMs: card.nextReviewTimeEpochMs ?? now,
      createdAtEpochMs: card.createdAtEpochMs ?? now,
      phonetic: (card.phonetic || '').trim(),
      exampleSentence: (card.exampleSentence || '').trim(),
      notes: (card.notes || '').trim(),
      easeFactor: card.easeFactor ?? 2.5,
      intervalDays: card.intervalDays ?? 1,
      repetitions: card.repetitions ?? 0
    })
  );
}

export async function updateCard(card) {
  return runTx('cards', 'readwrite', (s) => s.put(card));
}

export async function deleteCard(id) {
  return runTx('cards', 'readwrite', (s) => s.delete(id));
}

export async function addReviewLog(log) {
  return runTx('reviewLogs', 'readwrite', (s) => s.add(log));
}

export async function getAllReviewLogs() {
  return runTx('reviewLogs', 'readonly', (s) => s.getAll());
}

export const prefs = {
  getThemeMode: () => localStorage.getItem('fc_theme_mode') || 'Dark',
  setThemeMode: (v) => localStorage.setItem('fc_theme_mode', v),
  getCustomColor: () => localStorage.getItem('fc_custom_color') || '#8B5CF6',
  setCustomColor: (v) => localStorage.setItem('fc_custom_color', v),
  getAlgorithm: () => localStorage.getItem('fc_algorithm') || 'LEITNER',
  setAlgorithm: (v) => localStorage.setItem('fc_algorithm', v),
  getSelectedDeckId: () => {
    const raw = localStorage.getItem('fc_selected_deck');
    return raw ? Number(raw) : null;
  },
  setSelectedDeckId: (id) => {
    if (id == null) localStorage.removeItem('fc_selected_deck');
    else localStorage.setItem('fc_selected_deck', String(id));
  },
  isIosBannerDismissed: () => localStorage.getItem('fc_ios_banner_dismissed') === '1',
  dismissIosBanner: () => localStorage.setItem('fc_ios_banner_dismissed', '1')
};
