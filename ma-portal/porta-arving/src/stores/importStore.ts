import {defineStore} from 'pinia';
import {api} from 'boot/axios';
import {Notify} from 'quasar';
import {handleError} from 'src/common/ErrorHandler';
import UploadModel from 'src/model/dto/UploadCsv';

export const useImportStore = defineStore('importData', {
  state: () => ({
    prepareModel: {} as UploadModel
  }),

  getters: {
    getModel(state) {
      return state.prepareModel;
    }
  },

  actions: {
    importCsv(): Promise<void> {
      return api.post('/api/service/upload/importDataModel', this.prepareModel)
        .then(() => {
          Notify.create({
            color: 'positive',
            position: 'top',
            message: 'Импорт данных завершён',
            icon: 'done'
          });
        })
        .catch(handleError);
    },

    prepareCsv(accountId: number, file: File): Promise<void> {
      const formData = new FormData();
      formData.append('file', file);
      formData.append('accountId', accountId.toString());

      return api.post('/api/service/upload/prepareDataModel', formData)
        .then((response) => {
          this.prepareModel = response.data;
          if (this.prepareModel.statusLoad) {
            Notify.create({
              color: 'positive',
              position: 'top',
              message: 'Файл успешно преобразован',
              icon: 'done'
            });
          } else {
            Notify.create({
              color: 'negative',
              position: 'top',
              message: this.prepareModel.errorText,
              icon: 'report_problem'
            });
          }
        })
        .catch(handleError);
    }
  }
});
