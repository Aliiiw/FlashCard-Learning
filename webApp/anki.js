export function sanitizeAnkiText(raw) {
  return String(raw || '')
    .replace(/\[sound:[^\]]+\]/gi, '')
    .replace(/\{\{c\d+::(.*?)(?:::[^}]*)?\}\}/g, '$1')
    .replace(/<br\s*\/?>/gi, ' ')
    .replace(/<[^>]+>/g, '')
    .replace(/&nbsp;/g, ' ')
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/[ \t]+/g, ' ')
    .trim();
}

export function parseImportText(rawText) {
  const trimmed = (rawText || '').trim();
  if (!trimmed) return [];

  // Support Android/Web JSON backup import directly
  if (trimmed.startsWith('[')) {
    try {
      const parsed = JSON.parse(trimmed);
      if (Array.isArray(parsed)) {
        return parsed
          .filter((item) => item && item.front && item.back)
          .map((item) => ({
            front: sanitizeAnkiText(item.front),
            back: sanitizeAnkiText(item.back),
            language: item.language || null,
            cardType: item.cardType || null,
            phonetic: item.phonetic || '',
            exampleSentence: item.exampleSentence || '',
            notes: item.notes || ''
          }))
          .filter((x) => x.front && x.back);
      }
    } catch {
      // Fall through to line parser
    }
  }

  const pairs = [];
  for (const rawLine of trimmed.split('\n')) {
    const line = rawLine.trim();
    if (!line || line.startsWith('#')) continue;

    const sep =
      line.includes('\t') ? '\t'
      : line.includes('->') ? '->'
      : line.includes(' - ') ? ' - '
      : line.includes(';') ? ';'
      : line.includes(':') ? ':'
      : line.includes('=') ? '='
      : line.includes(',') ? ','
      : null;

    if (!sep) continue;
    const idx = line.indexOf(sep);
    const front = sanitizeAnkiText(line.slice(0, idx).replace(/^"|"$/g, ''));
    const rest = line.slice(idx + sep.length);

    let back = rest;
    let exampleSentence = '';
    if (sep === '\t' && rest.includes('\t')) {
      const restParts = rest.split('\t');
      back = restParts[0];
      exampleSentence = sanitizeAnkiText(restParts[1] || '');
    }

    const cleanBack = sanitizeAnkiText(back.replace(/^"|"$/g, ''));
    if (front && cleanBack) {
      pairs.push({ front, back: cleanBack, exampleSentence });
    }
  }
  return pairs;
}

export function exportAnkiTsv(cards) {
  const lines = ['#separator:tab', '#html:false'];
  for (const card of cards) {
    const f = (card.front || '').replace(/[\t\n]/g, ' ');
    const b = (card.back || '').replace(/[\t\n]/g, ' ');
    const e = (card.exampleSentence || '').replace(/[\t\n]/g, ' ');
    lines.push(e ? `${f}\t${b}\t${e}` : `${f}\t${b}`);
  }
  return lines.join('\n') + '\n';
}

export function exportJsonBackup(cards) {
  const payload = cards.map((c) => ({
    front: c.front,
    back: c.back,
    language: c.language,
    cardType: c.cardType,
    box: c.box,
    phonetic: c.phonetic || '',
    exampleSentence: c.exampleSentence || '',
    notes: c.notes || ''
  }));
  return JSON.stringify(payload, null, 2);
}
