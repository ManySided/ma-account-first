import {Notify} from 'quasar';

// Форматирование сумм в одном месте: ноль и некорректные значения не выглядят как пустота.
export function formatSum(value?: number | string | null, zeroLabel = '0'): string {
  const numberValue = Number(value);
  if (!Number.isFinite(numberValue) || numberValue === 0)
    return zeroLabel;
  return numberValue.toLocaleString('ru-RU');
}

export function formatMoney(value?: number | string | null, currency?: string, zeroLabel = '0'): string {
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
