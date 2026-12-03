import {defineStore} from 'pinia';
import {OperationTag} from 'src/model/dto/TicketDto';
import {api} from 'boot/axios';
import {handleError} from 'src/common/ErrorHandler';

export const useTagStore = defineStore('tag', {
  state: () => ({
    tags: [] as OperationTag[],
    tempTags: [] as OperationTag[],
    loadedAccountId: 0
  }),

  getters: {
    getTags(state) {
      return state.tags;
    },
    getTempTags(state) {
      return state.tempTags;
    },
    getHasTempTag(state) {
      return state.tempTags.length > 0;
    }
  },

  actions: {
    actionAddTempTag(tempTag: OperationTag) {
      if (!tempTag.name?.trim())
        return;
      if (!this.tempTags.some((item) => item.name === tempTag.name))
        this.tempTags.push(tempTag);
    },

    actionLoadTags(accountId: number, force = false): Promise<void> {
      if (!force && this.loadedAccountId === accountId)
        return Promise.resolve();
      if (this.loadedAccountId !== accountId) {
        this.tags = [];
        this.tempTags = [];
      }
      return api.get('/api/service/tag/all', {params: {request: accountId}})
        .then((response) => {
          this.tags = response.data;
          // Тег, пришедший с сервера, больше не считается временным.
          this.tempTags = this.tempTags.filter((temp) =>
            !response.data.some((item: OperationTag) => item.name === temp.name));
          this.loadedAccountId = accountId;
        })
        .catch(handleError);
    }
  }
});
