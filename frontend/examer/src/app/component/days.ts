const plural = (n: number, one: string, few: string, many: string) => {
  const last = n % 10;
  const tail = n % 100;
  return tail >= 11 && tail <= 14 ? many : last === 1 ? one : last >= 2 && last <= 4 ? few : many;
};

export function daysUntil(date: string, today: string) {
  return (Date.parse(date.slice(0, 10)) - Date.parse(today)) / 86_400_000;
}

export function daysLabel(days: number) {
  if (Number.isNaN(days)) return '';
  if (days < 0) return 'прошёл';
  if (days === 0) return 'сегодня';
  if (days === 1) return 'завтра';
  return `через ${days} ${plural(days, 'день', 'дня', 'дней')}`;
}
