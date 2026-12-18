import type { DatePicker, DatePickerDate } from '@vaadin/date-picker';

const pad = (n: number, width: number) => String(n).padStart(width, '0');

/** `yyyy-MM-dd`, the date format of the Flow application's date pickers (DateFields). */
export function formatIsoDate(date: DatePickerDate): string {
  return `${pad(date.year, 4)}-${pad(date.month + 1, 2)}-${pad(date.day, 2)}`;
}

/** A date typed as `yyyy-MM-dd` (`yyyy-M-d` too); `undefined` for anything else, or a day the month doesn't have. */
export function parseIsoDate(text: string): DatePickerDate | undefined {
  const match = /^\s*(\d{4})-(\d{1,2})-(\d{1,2})\s*$/.exec(text);
  if (!match) {
    return undefined;
  }
  const [year, month, day] = [Number(match[1]), Number(match[2]) - 1, Number(match[3])];
  const date = new Date(year, month, day);
  return date.getMonth() === month && date.getDate() === day ? { year, month, day } : undefined;
}

/** Every date picker shows and reads dates as `yyyy-MM-dd`. */
export function useIsoDates(root: ParentNode): void {
  for (const picker of root.querySelectorAll<DatePicker>('vaadin-date-picker')) {
    picker.i18n = { ...picker.i18n, formatDate: formatIsoDate, parseDate: parseIsoDate };
  }
}
