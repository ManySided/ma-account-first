import Currency from 'src/model/dto/DictionaryDto';
import {nowServerDateTime} from 'src/common/dateUtils';

export default interface Account {
  id?: number
  name: string
  comment: string
  startSum: number
  currentSum: number
  currency: Currency
  created: string
  actual: boolean
}

export function createEmptyAccount(): Account {
  const nowDate = nowServerDateTime();
  return {
    name: '',
    comment: '',
    startSum: 0,
    currentSum: 0,
    created: nowDate,
    actual: true
  } as Account
}

export function isValidAccount(account: Account): boolean {
  if (!account)
    return false;
  const isValidName = Boolean(account.name && account.name.length > 0);
  const isValidStartSum = Number(account.startSum) >= 0;
  const isValidCurrency = Boolean(account.currency && account.currency.id > 0);
  return isValidName && isValidStartSum && isValidCurrency;
}
