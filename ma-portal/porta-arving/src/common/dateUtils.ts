import {date} from 'quasar';

// Единые форматы даты: сервер отправляет строки, UI показывает их по-русски.
export const SERVER_DATE = 'YYYY-MM-DD';
export const SERVER_DATETIME = 'YYYY-MM-DDTHH:mm:ss';
export const VIEW_DATE = 'DD.MM.YYYY';
export const VIEW_DATETIME = 'DD.MM.YYYY HH:mm:ss';

export const nowServerDate = (): string => date.formatDate(Date.now(), SERVER_DATE);
export const nowServerDateTime = (): string => date.formatDate(Date.now(), SERVER_DATETIME);

export const serverMask = (withTime = false): string => withTime ? SERVER_DATETIME : SERVER_DATE;

export function parseServerDate(value?: string | null, withTime = false): Date | null {
  if (!value)
    return null;
  const parsed = date.extractDate(String(value), serverMask(withTime));
  if (!(parsed instanceof Date) || Number.isNaN(parsed.getTime()))
    return null;
  return parsed;
}

// Возвращает строку для отображения; невалидное значение не ломает интерфейс.
export function toViewDate(value?: string | Date | null, withTime = false): string {
  if (value instanceof Date)
    return date.formatDate(value, withTime ? VIEW_DATETIME : VIEW_DATE);
  const parsed = parseServerDate(value, withTime);
  if (!parsed)
    return '—';
  return date.formatDate(parsed, withTime ? VIEW_DATETIME : VIEW_DATE);
}

export function toServerDate(value: Date, withTime = false): string {
  return date.formatDate(value, serverMask(withTime));
}
