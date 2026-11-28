import {defineStore} from 'pinia';
import {api} from 'boot/axios';
import {Operation} from 'src/model/dto/TicketDto';
import {handleError} from 'src/common/ErrorHandler';

export const useOperationStore = defineStore('operation', {
  state: () => ({
    likedGroups: [] as string[]
  }),

  getters: {
    getLikedGroups(state) {
      return state.likedGroups;
    }
  },

  actions: {
    actionFindLikedGroups(searchText: string, accountId: number): Promise<void> {
      return api.get('/api/service/operation/findGroupOperationsByName', {
        params: {accountId, name: searchText}
      })
        .then((response) => {
          this.likedGroups = response.data;
        })
        .catch(handleError);
    },

    actionClearLikedGroups() {
      this.likedGroups = [];
    },

    actionFindLastOperationByNameAndFill(
      operationName: string,
      accountId: number,
      operation: Operation
    ): Promise<void> {
      return api.get('/api/service/operation/findLastOperationByName', {
        params: {accountId, name: operationName}
      })
        .then((response) => {
          operation.name = response.data.name;
          operation.category = response.data.category;
          operation.tags = response.data.tags;
        })
        .catch(handleError);
    }
  }
});
