import {defineStore} from 'pinia';
import {api} from 'boot/axios';
import {Notify} from 'quasar';
import {handleError} from 'src/common/ErrorHandler';
import {createEmptyDebt, Debt} from 'src/model/dto/DebtDto';
import {useStuffStore} from 'stores/stuffStore';

export const useDebtStore = defineStore('debt', {
  state: () => ({
    debts: [] as Debt[],
    currentDebt: {} as Debt
  }),

  getters: {
    getDebts(state) {
      return state.debts;
    },
    getCurrentDebt(state) {
      return state.currentDebt;
    }
  },

  actions: {
    // defense-in-depth: долг из URL или списка должен принадлежать текущему счёту.
    // Основная проверка владельца выполняется на бэкенде.
    isDebtFromCurrentAccount(debtId?: number): boolean {
      const accountId = useStuffStore().getAccountId;
      if (!debtId || !accountId)
        return false;
      const known = this.debts.find((item: Debt) => item.id === debtId)
        || (this.currentDebt.id === debtId ? this.currentDebt : undefined);
      return Boolean(known && known.accountId === accountId);
    },

    notifyForeignDebt(): void {
      Notify.create({
        color: 'negative',
        position: 'top',
        message: 'Долг не принадлежит текущему счёту',
        icon: 'report_problem'
      });
    },

    actionInitDebt(debtId?: number): Promise<void> {
      if (!debtId) {
        this.currentDebt = createEmptyDebt();
        return Promise.resolve();
      }
      return api.get('/api/service/debt', {params: {id: debtId}})
        .then((response) => {
          const debt = response.data as Debt;
          if (debt.accountId !== useStuffStore().getAccountId) {
            this.currentDebt = createEmptyDebt();
            this.notifyForeignDebt();
            return;
          }
          this.currentDebt = debt;
        })
        .catch(handleError);
    },

    actionDebtList(accountId: number): Promise<void> {
      this.debts = [];
      return api.get('/api/service/debt/all', {params: {request: accountId}})
        .then((response) => {
          this.debts = response.data;
        })
        .catch(handleError);
    },

    actionAddDebtOperation(debtId: number, date: string, sum: number, callback?: () => void): Promise<void> {
      if (!this.isDebtFromCurrentAccount(debtId)) {
        this.notifyForeignDebt();
        return Promise.resolve();
      }
      return api.post('/api/service/debt/operation', {debtId, date, sum})
        .then(() => {
          if (callback) callback();
        })
        .catch(handleError);
    },

    actionUpdateDebt(debtId: number): Promise<void> {
      if (!this.isDebtFromCurrentAccount(debtId)) {
        this.notifyForeignDebt();
        return Promise.resolve();
      }
      return api.get('/api/service/debt', {params: {id: debtId}})
        .then((response) => {
          this.debts.forEach((item: Debt): void => {
            if (item.id === debtId) {
              item.sumDebt = response.data.sumDebt;
              item.sumDebtCurrent = response.data.sumDebtCurrent;
              item.isActive = response.data.isActive;
              item.deleteFlag = response.data.deleteFlag;
            }
          });
        })
        .catch(handleError);
    },

    actionCloseDebt(debtId: number | undefined, callback?: () => void): Promise<void> {
      if (!debtId)
        return Promise.resolve();
      if (!this.isDebtFromCurrentAccount(debtId)) {
        this.notifyForeignDebt();
        return Promise.resolve();
      }
      return api.post('/api/service/debt/close', {id: debtId})
        .then(() => {
          if (callback) callback();
        })
        .catch(handleError);
    },

    actionDeleteDebt(debtId: number | undefined, callback?: () => void): Promise<void> {
      if (!debtId)
        return Promise.resolve();
      if (!this.isDebtFromCurrentAccount(debtId)) {
        this.notifyForeignDebt();
        return Promise.resolve();
      }
      return api.delete('/api/service/debt', {params: {id: debtId}})
        .then(() => {
          if (callback) callback();
        })
        .catch(handleError);
    },

    actionSaveDebt(accountId: number, callback?: () => void): Promise<void> {
      if (!this.currentDebt)
        return Promise.resolve();
      this.currentDebt.accountId = accountId;
      return api.post('/api/service/debt', this.currentDebt)
        .then(() => {
          if (callback) callback();
        })
        .catch(handleError);
    }
  }
});
