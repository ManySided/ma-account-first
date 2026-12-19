import {Category, OperationTag} from 'src/model/dto/TicketDto';

export type ReportDiscreteness = 'DAY' | 'WEEK' | 'MONTH' | 'YEAR';
export type ReportTicketDirection = 'INCOME' | 'EXPENDITURE';

export interface ReportRequest {
  accountId: number
  discreteness: ReportDiscreteness
  ticketDirection?: ReportTicketDirection | null
  periodBegin: string
  periodEnd: string
  categoryIds?: number[]
  tagIds?: number[]
}

export interface ReportCellSum {
  id?: number | null
  name: string
  sum: number
  incomeSum?: number
  expenseSum?: number
  tags: ReportCellSum[]
}

export interface ReportCell {
  cellOrder: number
  totalSum: number
  incomeSum?: number
  expenseSum?: number
  sums: ReportCellSum[]
}

export interface ReportRowTitle {
  category: Category
  subCategories: Category[]
  categoryOrder?: number[]
  rootIncluded?: boolean
}

export interface ReportRow {
  rowTitle: ReportRowTitle
  rowTotal: number
  rowIncome?: number
  rowExpense?: number
  cells: ReportCell[]
}

export interface ReportCellTotal {
  order: number
  start: string
  end: string
  totalAmount: number
  incomeAmount?: number
  expenseAmount?: number
}

export interface ReportResponse {
  request: ReportRequest
  rows: ReportRow[]
  cellTotals: ReportCellTotal[]
}

export interface ReportOperationsRequest {
  accountId: number
  periodBegin: string
  periodEnd: string
  categoryId?: number | null
  uncategorized?: boolean
  ticketDirection?: ReportTicketDirection | null
  tagIds?: number[]
}

export interface ReportOperation {
  id?: number
  date: string
  name: string
  comment?: string | null
  categoryId?: number | null
  categoryName?: string | null
  sum: number
  ticketDirection?: ReportTicketDirection | null
  tags?: OperationTag[]
}

export interface ReportOperationsResponse {
  request: ReportOperationsRequest
  categoryName: string
  totalSum: number
  incomeSum?: number
  expenseSum?: number
  operations: ReportOperation[]
}

export const reportDiscretenessOptions = [
  {value: 'DAY', label: 'День'},
  {value: 'WEEK', label: 'Неделя'},
  {value: 'MONTH', label: 'Месяц'},
  {value: 'YEAR', label: 'Год'}
];

export const reportDirectionOptions = [
  {value: 'INCOME', label: 'Доход'},
  {value: 'EXPENDITURE', label: 'Расход'}
];
