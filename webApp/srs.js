export const DAY_MS = 24 * 60 * 60 * 1000;

export function scheduleReview(card, rating, algorithm, now = Date.now()) {
  const isCorrect = rating !== 'AGAIN';
  if (algorithm === 'SM2') {
    const qualityMap = { AGAIN: 1, HARD: 3, GOOD: 4, EASY: 5 };
    const quality = qualityMap[rating] ?? 4;
    const prevEase = card.easeFactor ?? 2.5;
    const newEase = Math.max(
      1.3,
      prevEase + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))
    );

    let newReps = 0;
    let newIntervalDays = 1;

    if (isCorrect) {
      newReps = (card.repetitions ?? 0) + 1;
      const base =
        newReps === 1
          ? 1
          : newReps === 2
          ? 6
          : Math.max(1, Math.round((card.intervalDays ?? 1) * newEase));

      if (rating === 'HARD') {
        newIntervalDays = Math.max(1, Math.round(base * 0.8));
      } else if (rating === 'EASY') {
        newIntervalDays = Math.max(base + 1, Math.round(base * 1.3));
      } else {
        newIntervalDays = base;
      }
    }

    const mappedBox =
      newIntervalDays <= 1 ? 1
      : newIntervalDays <= 3 ? 2
      : newIntervalDays <= 7 ? 3
      : newIntervalDays <= 15 ? 4
      : 5;

    return {
      ...card,
      box: mappedBox,
      nextReviewTimeEpochMs: now + newIntervalDays * DAY_MS,
      easeFactor: newEase,
      intervalDays: newIntervalDays,
      repetitions: newReps
    };
  }

  // Leitner 5-Box
  const newBox = isCorrect ? Math.min(5, (card.box ?? 1) + 1) : 1;
  const intervals = { 1: 1, 2: 2, 3: 4, 4: 8, 5: 16 };
  const intervalDays = intervals[newBox] ?? 1;
  return {
    ...card,
    box: newBox,
    nextReviewTimeEpochMs: now + intervalDays * DAY_MS,
    intervalDays,
    repetitions: isCorrect ? (card.repetitions ?? 0) + 1 : 0
  };
}

export function calculateStudyStats(logs, now = Date.now()) {
  if (!logs || logs.length === 0) {
    return {
      currentStreakDays: 0,
      longestStreakDays: 0,
      reviewedTodayCount: 0,
      totalReviewedCount: 0,
      accuracyPercent: 0
    };
  }

  const todayIdx = Math.floor(now / DAY_MS);
  const reviewedTodayCount = logs.filter((l) => Math.floor(l.reviewedAtEpochMs / DAY_MS) === todayIdx).length;
  const correctCount = logs.filter((l) => l.isCorrect).length;
  const accuracyPercent = Math.round((correctCount * 100) / logs.length);

  const activeDays = [...new Set(logs.map((l) => Math.floor(l.reviewedAtEpochMs / DAY_MS)))].sort((a, b) => a - b);
  let longest = 0;
  let run = 0;
  let prev = null;
  for (const d of activeDays) {
    run = prev !== null && d === prev + 1 ? run + 1 : 1;
    if (run > longest) longest = run;
    prev = d;
  }

  const daySet = new Set(activeDays);
  let cursor = daySet.has(todayIdx) ? todayIdx : daySet.has(todayIdx - 1) ? todayIdx - 1 : -1;
  let streak = 0;
  while (cursor >= 0 && daySet.has(cursor)) {
    streak++;
    cursor--;
  }

  return {
    currentStreakDays: streak,
    longestStreakDays: longest,
    reviewedTodayCount,
    totalReviewedCount: logs.length,
    accuracyPercent
  };
}
