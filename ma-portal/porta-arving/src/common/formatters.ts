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

export function notifyValidationError(message = 'Проверьте заполнение полей формы'): void {
  Notify.create({
    color: 'negative',
    position: 'top',
    message,
    icon: 'report_problem'
  });
}
