const plural = (n: number, one: string, few: string, many: string) => {
  const last = n % 10;
  const tail = n % 100;
  return tail >= 11 && tail <= 14 ? many : last === 1 ? one : last >= 2 && last <= 4 ? few : many;
};

/** Whole days from today (in the given time zone) to an ISO date: 0 — today, negative — past. */
export function daysUntil(date: string, timeZone: string) {
  const today = new Intl.DateTimeFormat('sv-SE', { timeZone }).format(new Date());
  const [y1, m1, d1] = today.split('-').map(Number);
  const [y2, m2, d2] = date.slice(0, 10).split('-').map(Number);
  return Math.round((Date.UTC(y2, m2 - 1, d2) - Date.UTC(y1, m1 - 1, d1)) / 86_400_000);
}

export function daysLabel(days: number) {
  if (Number.isNaN(days)) return '';
  if (days < 0) return 'прошёл';
  if (days === 0) return 'сегодня';
  if (days === 1) return 'завтра';
  return `через ${days} ${plural(days, 'день', 'дня', 'дней')}`;
}
