import type { DatePickerDate, DatePickerI18n } from '@vaadin/react-components/DatePicker.js';
import { Notification } from '@vaadin/react-components/Notification.js';
import type { ReactNode } from 'react';

/** A label, as Flow renders a Span or a Vaadin 8 Label: a span with the class `v-label`. */
export function Label({ className, id, children }: { className?: string; id?: string; children?: ReactNode }) {
  return (
    <span className={className ? `v-label ${className}` : 'v-label'} id={id}>
      {children}
    </span>
  );
}

/** The tray notification after a save. */
export function notify(text: string): void {
  Notification.show(text, { duration: 3000, position: 'bottom-end' });
}

const pad = (n: number, width: number) => String(n).padStart(width, '0');

/** Date pickers show and read dates as `yyyy-MM-dd`, as the Flow application's. */
export const isoDates: Partial<DatePickerI18n> = {
  formatDate: (date: DatePickerDate) => `${pad(date.year, 4)}-${pad(date.month + 1, 2)}-${pad(date.day, 2)}`,
  parseDate: (text: string) => {
    const match = /^\s*(\d{4})-(\d{1,2})-(\d{1,2})\s*$/.exec(text);
    if (!match) {
      return undefined;
    }
    const [year, month, day] = [Number(match[1]), Number(match[2]) - 1, Number(match[3])];
    const date = new Date(year, month, day);
    return date.getMonth() === month && date.getDate() === day ? { year, month, day } : undefined;
  },
};

/** Today as `yyyy-MM-dd`, in the browser's time zone. */
export function today(): string {
  const now = new Date();
  return `${pad(now.getFullYear(), 4)}-${pad(now.getMonth() + 1, 2)}-${pad(now.getDate(), 2)}`;
}

export const ONE_COLUMN = [{ minWidth: '0', columns: 1, labelsPosition: 'aside' as const }];
