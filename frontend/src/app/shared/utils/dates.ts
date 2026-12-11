export const gymTimeZone = 'America/Costa_Rica';

export function branchClock(
  timeZone = gymTimeZone,
  timestamp = Date.now(),
): { date: string; time: string } {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(timestamp);
  const value = (type: Intl.DateTimeFormatPartTypes) =>
    parts.find((part) => part.type === type)?.value;
  return {
    date: `${value('year')}-${value('month')}-${value('day')}`,
    time: `${value('hour')}:${value('minute')}:${value('second')}`,
  };
}

export function branchTimestamp(instant: string, timeZone?: string): string {
  const { date, time } = branchClock(timeZone, Date.parse(instant));
  return `${date} · ${time}`;
}

export function today(): string {
  return branchClock().date;
}

export function addDays(date: string, days: number): string {
  const value = new Date(`${date}T00:00:00Z`);
  value.setUTCDate(value.getUTCDate() + days);
  return value.toISOString().slice(0, 10);
}

export function isoWeekday(date: string): number {
  return new Date(`${date}T00:00:00Z`).getUTCDay() || 7;
}

export function ageOn(birthDate: string, date = today()): number | null {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(birthDate) || birthDate >= date) {
    return null;
  }
  const birthday = new Date(`${birthDate}T00:00:00Z`);
  if (Number.isNaN(birthday.valueOf()) || birthday.toISOString().slice(0, 10) !== birthDate) {
    return null;
  }
  const years = Number(date.slice(0, 4)) - birthday.getUTCFullYear();
  return years - Number(date.slice(5) < birthDate.slice(5));
}
