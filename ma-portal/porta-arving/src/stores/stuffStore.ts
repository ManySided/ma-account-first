import {defineStore} from 'pinia';
import {api} from 'boot/axios';
import {date} from 'quasar';
import {handleError} from 'src/common/ErrorHandler';
import {formatSum} from 'src/common/formatters';

export const useStuffStore = defineStore('stuff', {
  state: () => ({
    accountId: 0,
    accountName: 'Текущий счёт',
    accountCurrentSum: 0.0,
    accountCurrencyShortName: '',
    titlePage: '',
    showLoadState: false,
    loadedAccountId: 0,
    ticketsFilterPeriodFrom: date.startOfDate(new Date(), 'month'),
    ticketsFilterPeriodTo: date.endOfDate(new Date(), 'month')
  }),

  getters: {
    getAccountId(state) {
      return state.accountId;
    },
    getAccountName(state) {
      return state.accountName;
    },
    getAccountCurrentSum(state) {
      return formatSum(state.accountCurrentSum, '0');
    },
    getAccountCurrencyShortName(state) {
      return state.accountCurrencyShortName;
    },
    getTitlePage(state) {
      return state.titlePage;
    },
    isShowLoadState(state) {
      return state.showLoadState;
    },
    getTicketsFilterPeriodFrom(state) {
      return state.ticketsFilterPeriodFrom;
    },
    getTicketsFilterPeriodTo(state) {
      return state.ticketsFilterPeriodTo;
    }
  },

  actions: {
    actionSetAccountId(id: number) {
      if (this.accountId !== id)
        this.loadedAccountId = 0;
      this.accountId = id;
    },

    // Один запрос на входе в счёт; после операций, меняющих баланс, вызывается с force=true.
    actionUpdateAccountData(force = false): Promise<void> {
      const requestedAccountId = this.accountId;
      if (!requestedAccountId || (!force && this.loadedAccountId === requestedAccountId))
        return Promise.resolve();
      return api.get('/api/service/account/getAccountById', {params: {request: requestedAccountId}})
        .then((response) => {
          // Пока запрос шёл, счёт могли сменить — старый ответ не должен перезаписать шапку.
          if (this.accountId !== requestedAccountId)
            return;
          this.accountName = response.data.name;
          this.accountCurrentSum = response.data.currentSum;
          this.accountCurrencyShortName = response.data.currency?.shortName ?? '';
          this.loadedAccountId = requestedAccountId;
        })
        .catch(handleError);
    },

    actionUpdateTicketsFilterPeriodFrom(d: Date) {
      this.ticketsFilterPeriodFrom = d;
    },
    actionUpdateTicketsFilterPeriodTo(d: Date) {
      this.ticketsFilterPeriodTo = d;
    },
    actionUpdateTitlePage(title: string) {
      this.titlePage = title;
    },
    actionUpdateFlagShowLoad(flag: boolean) {
      this.showLoadState = flag;
    }
  }
});
