import {defineStore} from 'pinia';
import Currency from 'src/model/dto/DictionaryDto';
import {api} from 'boot/axios';
import {handleError} from 'src/common/ErrorHandler';

export const useDictionaryStore = defineStore('dictionary', {
  state: () => ({
    currency: [] as Currency[],
    currencyLoaded: false
  }),

  getters: {
    getCurrency(state) {
      return state.currency;
    }
  },

  actions: {
    // Справочник валют меняется крайне редко — загружаем один раз за сессию.
    upLoadDictionary(force = false): Promise<void> {
      if (this.currencyLoaded && !force)
        return Promise.resolve();
      return api.get('/api/service/dict/currency/list')
        .then((response) => {
          this.currency = response.data;
          this.currencyLoaded = true;
        })
        .catch(handleError);
    }
  }
});
