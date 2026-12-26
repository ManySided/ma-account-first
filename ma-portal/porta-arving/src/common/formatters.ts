import {Notify} from 'quasar';

// Все деньги в интерфейсе: разряды пробелами, запятая, ровно две цифры после неё.
const moneyFormatter = new Intl.NumberFormat('ru-RU', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2
});

export function formatSum(value?: number | string | null, zeroLabel = '0,00'): string {
  const numberValue = Number(value);
  if (!Number.isFinite(numberValue))
    return zeroLabel;
  return moneyFormatter.format(numberValue);
}

export function formatMoney(value?: number | string | null, currency?: string, zeroLabel = '0,00'): string {
  const sum = formatSum(value, zeroLabel);
  return currency ? `${sum} ${currency}` : sum;
}

// Пользователь может ввести разделитель как запятой, так и точкой — оба значат одно и то же.
export function parseMoney(value?: string | number | null): number | null {
  if (value === null || value === undefined || value === '')
    return null;
  if (typeof value === 'number')
    return Number.isFinite(value) ? value : null;

  const normalized = String(value).replace(/\s/g, '').replace(/,/g, '.');
  const lastSeparator = normalized.lastIndexOf('.');
  if (lastSeparator < 0) {
    const digits = normalized.replace(/\D/g, '');
    return digits ? Number(digits) : null;
  }

  const integer = normalized.slice(0, lastSeparator).replace(/\D/g, '') || '0';
  const fraction = normalized.slice(lastSeparator + 1).replace(/\D/g, '');
  const parsed = Number(`${integer}.${fraction || '0'}`);
  return Number.isFinite(parsed) ? parsed : null;
}

// Пока пользователь печатает, сохраняем введённую дробную часть (в том числе «1,»).
export function normalizeMoneyInput(value: string): string {
  const raw = value.replace(/\s/g, '').replace(/,/g, '.');
  if (!raw)
    return '';
  const separator = raw.lastIndexOf('.');
  if (separator < 0)
    return new Intl.NumberFormat('ru-RU').format(Number(raw.replace(/\D/g, '')) || 0);

  const integer = raw.slice(0, separator).replace(/\D/g, '');
  const fraction = raw.slice(separator + 1).replace(/\D/g, '').slice(0, 2);
  const grouped = new Intl.NumberFormat('ru-RU').format(Number(integer) || 0);
  return `${grouped},${fraction}`;
}

export function formatMoneyInput(value?: number | string | null): string {
  const parsed = parseMoney(value);
  return parsed === null ? '' : formatSum(parsed);
}

// Значение приходит из справочника валют в БД: передавать его в q-icon нельзя
// (Quasar поддерживает префиксы img:/svguse: и может сделать внешний запрос).
// Показываем только известные обозначения валют обычным текстом.
const ALLOWED_CURRENCY_SYMBOLS = new Set([
  '₽', '$', '€', '£', '¥', '₴', '₸', '₼', '₾', '₩', '₹', '₪', '₫', '₱', '฿', '₺', '₦', '₲', 'R$', 'CHF'
]);

export function safeCurrencySymbol(symbol?: string): string {
  return symbol && ALLOWED_CURRENCY_SYMBOLS.has(symbol) ? symbol : '';
}

export function notifyValidationError(message = 'Проверьте заполнение полей формы'): void {
  Notify.create({
    color: 'negative',
    position: 'top',
    message,
    icon: 'report_problem'
  });
}
