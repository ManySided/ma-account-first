import {defineStore} from 'pinia';
import {api} from 'boot/axios';
import {Notify} from 'quasar';
import Account from 'src/model/dto/AccountDto';
import {handleError} from 'src/common/ErrorHandler';

export const useAccountStore = defineStore('account', {
  state: () => ({
    accounts: [] as Account[],
    currentAccount: {} as Account
  }),

  getters: {
    getAccounts(state) {
      return state.accounts;
    },
    getActualAccounts(state) {
      return state.accounts
        .filter((value) => value.actual)
        .sort((n1, n2) => (n1.id ?? 0) - (n2.id ?? 0));
    },
    getCurrentAccount(state): Account {
      return state.currentAccount;
    },
    getCurrentAccountName(state) {
      return state.currentAccount.name;
    },
    getCurrentAccountSum(state) {
      return state.currentAccount.currentSum;
    }
  },

  actions: {
    loadAccountById(id: number, callback?: (account: Account) => void): Promise<void> {
      return api.get('/api/service/account/getAccountById', {params: {request: id}})
        .then((response) => {
          this.currentAccount = response.data;
          if (callback) callback(response.data);
        })
        .catch(handleError);
    },

    loadAccounts(): Promise<void> {
      return api.get('/api/service/account/getAccounts')
        .then((response) => {
          this.accounts = response.data;
        })
        .catch(handleError);
    },

    saveAccount(item: Account, callback?: () => void): Promise<void> {
      const request = item.id
        ? api.put('/api/service/account', item)
        : api.post('/api/service/account', item);
      return request
        .then(() => {
          if (callback) callback();
          Notify.create({
            color: 'positive',
            position: 'top',
            message: item.id ? 'Счёт обновлён' : 'Счёт создан',
            icon: 'done'
          });
        })
        .catch(handleError);
    },

    removeAccount(item: Account, callback?: () => void): Promise<void> {
      return api.delete('/api/service/account', {params: {accountId: item.id}})
        .then(() => {
          if (callback) callback();
          Notify.create({
            color: 'positive',
            position: 'top',
            message: 'Счёт удалён',
            icon: 'done'
          });
        })
        .catch((error) => {
          handleError(error);
          // Ошибка удаления не должна выглядеть как успех для вызывающей страницы.
          throw error;
        });
    }
  }
});
