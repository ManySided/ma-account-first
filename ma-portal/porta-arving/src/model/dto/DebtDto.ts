import Ticket from 'src/model/dto/TicketDto';
import {nowServerDate} from 'src/common/dateUtils';

export interface DebtOperation {
  id?: number
  firstOperation: boolean
  ticket: Ticket
  debtorFlag: boolean
  sumOperation: number
}

export interface Debt {
  id?: number
  isActive: boolean
  createDate: string
  closeDate?: string
  name: string
  description: string
  sumDebt: number
  sumDebtCurrent: number
  accountId?: number
  debtorFlag: boolean
  deleteFlag: boolean
  debtOperations: DebtOperation[]
}

export function createEmptyDebt(): Debt {
  const nowDate = nowServerDate();
  return {
    isActive: true,
    createDate: nowDate,
    name: '',
    description: '',
    sumDebt: 0,
    sumDebtCurrent: 0,
    debtorFlag: false,
    deleteFlag: false,
    debtOperations: [] as DebtOperation[]
  } as Debt
}

export const isValidName = (d: Debt): boolean => Boolean(d && d.name && d.name.length > 0);
export const isValidDate = (d: Debt): boolean => Boolean(d && d.createDate && d.createDate.length > 0);
export const isValidSum = (d: Debt): boolean => Boolean(d && Number(d.sumDebt) > 0);
export const isValidDebt = (d: Debt): boolean =>
  isValidName(d) && isValidDate(d) && isValidSum(d);
