import {defineStore} from 'pinia';
import {Category, CategoryDeleteRequest} from 'src/model/dto/TicketDto';
import {api} from 'boot/axios';
import {Notify} from 'quasar';
import {handleError} from 'src/common/ErrorHandler';

export const useCategoryStore = defineStore('category', {
  state: () => ({
    treeCategory: [] as Category[],
    treeCategoryRelevant: [] as Category[],
    categoriesMap: new Map<number, Category>(),
    arrayCategory: [] as Category[],
    currentCategory: {} as Category,
    // activeAccountId — текущий счёт; флаги загруженности проставляются только после ответа сервера.
    activeAccountId: 0,
    loadedAccountId: 0,
    treeLoadedAccountId: 0,
    relevantLoadedKey: ''
  }),

  getters: {
    getTreeCategory(state) {
      return state.treeCategory;
    },
    getTreeCategoryRelevant(state) {
      return state.treeCategoryRelevant;
    },
    getCategoryMap(state) {
      return state.categoriesMap;
    },
    getArrayCategoryWithoutCurrent(state): Category[] {
      return state.arrayCategory.filter((item) => item.id !== state.currentCategory.id);
    }
  },

  actions: {
    // При смене счёта старые категории недействительны — особенно categoriesMap.
    resetForAccount(accountId: number) {
      if (this.activeAccountId === accountId)
        return;
      this.arrayCategory = [];
      this.categoriesMap = new Map<number, Category>();
      this.treeCategory = [];
      this.treeCategoryRelevant = [];
      this.loadedAccountId = 0;
      this.treeLoadedAccountId = 0;
      this.relevantLoadedKey = '';
      this.activeAccountId = accountId;
    },

    invalidate() {
      this.loadedAccountId = 0;
      this.treeLoadedAccountId = 0;
      this.relevantLoadedKey = '';
    },

    loadTreeCategory(accountId: number, force = false): Promise<void> {
      this.resetForAccount(accountId);
      if (!force && this.treeLoadedAccountId === accountId)
        return Promise.resolve();
      this.treeCategory = [];
      return api.get('/api/service/category/getTreeCategories', {params: {accountId}})
        .then((response) => {
          if (this.activeAccountId !== accountId)
            return;
          this.treeCategory = response.data;
          this.treeLoadedAccountId = accountId;
        })
        .catch(handleError);
    },

    actionLoadTreeCategoryRelevant(accountId: number, relevant: boolean, force = false): Promise<void> {
      const key = `${accountId}:${relevant}`;
      this.resetForAccount(accountId);
      if (!force && this.relevantLoadedKey === key)
        return Promise.resolve();
      return api.get('/api/service/category/getTreeCategories', {
        params: {accountId, showRelevantCategory: relevant}
      })
        .then((response) => {
          if (this.activeAccountId !== accountId)
            return;
          this.treeCategoryRelevant = response.data;
          this.relevantLoadedKey = key;
        })
        .catch(handleError);
    },

    loadCategories(accountId: number, force = false): Promise<void> {
      this.resetForAccount(accountId);
      if (!force && this.loadedAccountId === accountId)
        return Promise.resolve();
      this.arrayCategory = [];
      this.categoriesMap = new Map<number, Category>();
      return api.get('/api/service/category/getCategories', {params: {request: accountId}})
        .then((response) => {
          if (this.activeAccountId !== accountId)
            return;
          this.arrayCategory = response.data;
          response.data.forEach((item: Category): void => {
            if (item.id)
              this.categoriesMap.set(item.id, item);
          });
          this.loadedAccountId = accountId;
        })
        .catch(handleError);
    },

    actionSetCurrentCategory(category: Category) {
      this.currentCategory = category;
    },

    actionSaveCategory(category: Category, callback?: () => void): Promise<void> {
      return api.post('/api/service/category', category)
        .then(() => {
          this.invalidate();
          if (callback) callback();
          Notify.create({
            color: 'primary',
            position: 'top',
            message: 'Категория сохранена',
            icon: 'check_circle_outline'
          });
        })
        .catch(handleError);
    },

    actionDeleteCategory(request: CategoryDeleteRequest, callback?: () => void): Promise<void> {
      const params = {
        categoryId: request.categoryId,
        reserveCategoryId: request.reserveCategoryId
      };
      return api.delete('/api/service/category', {params})
        .then(() => {
          this.invalidate();
          if (callback) callback();
          Notify.create({
            color: 'primary',
            position: 'top',
            message: 'Категория удалена',
            icon: 'check_circle_outline'
          });
        })
        .catch(handleError);
    }
  }
});
