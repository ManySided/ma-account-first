import {defineStore} from 'pinia';
import {api} from 'boot/axios';
import {handleError} from 'src/common/ErrorHandler';
import {createEmptyDebt, Debt} from 'src/model/dto/DebtDto';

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
    actionInitDebt(debtId?: number): Promise<void> {
      if (!debtId) {
        this.currentDebt = createEmptyDebt();
        return Promise.resolve();
      }
      return api.get('/api/service/debt', {params: {id: debtId}})
        .then((response) => {
          this.currentDebt = response.data;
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
      return api.post('/api/service/debt/operation', {debtId, date, sum})
        .then(() => {
          if (callback) callback();
        })
        .catch(handleError);
    },

    actionUpdateDebt(debtId: number): Promise<void> {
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
      return api.post('/api/service/debt/close', {id: debtId})
        .then(() => {
          if (callback) callback();
        })
        .catch(handleError);
    },

    actionDeleteDebt(debtId: number | undefined, callback?: () => void): Promise<void> {
      if (!debtId)
        return Promise.resolve();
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
