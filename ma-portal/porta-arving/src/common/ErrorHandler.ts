import {AxiosError} from 'axios';
import {Notify} from 'quasar';

type ErrorBack = {
  error?: string;
  errors?: string[];
};

// Наружу отдаём только фиксированные сообщения. Всё остальное (ID, пути, стек)
// должно оставаться в логах бэкенда.
const SAFE_ERRORS = [
  'Ошибка выполнения операции',
  'Непредвиденная ошибка',
  'Ошибка чтения файла'
];

export function handleError(errorData: AxiosError): void {
  let errorMsg = 'Ошибка выполнения операции';
  const data = errorData?.response?.data as ErrorBack | undefined;

  if (data?.error && SAFE_ERRORS.includes(data.error))
    errorMsg = data.error;
  else if (data?.errors?.length)
    errorMsg = 'Проверьте заполнение полей формы';

  Notify.create({
    color: 'negative',
    position: 'top',
    message: errorMsg,
    icon: 'report_problem'
  });
}
