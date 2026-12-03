import {AxiosError} from 'axios';
import {Notify} from 'quasar';

type ErrorBack = {
  error?: string;
  errors?: string[];
};

// Бэкенд возвращает либо {error}, либо {errors: [...]}; сырые axios-сообщения пользователю не показываем.
export function handleError(errorData: AxiosError): void {
  let errorMsg = 'Ошибка выполнения операции';
  const data = errorData?.response?.data as ErrorBack | undefined;

  if (data?.error)
    errorMsg = 'Ошибка: ' + data.error;
  else if (data?.errors?.length)
    errorMsg = 'Ошибка: ' + data.errors.join('; ');

  Notify.create({
    color: 'negative',
    position: 'top',
    message: errorMsg,
    icon: 'report_problem'
  });
}
