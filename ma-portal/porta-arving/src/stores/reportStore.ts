import {defineStore} from 'pinia';
import {api} from 'boot/axios';
import {handleError} from 'src/common/ErrorHandler';
import {ReportRequest, ReportResponse} from 'src/model/dto/ReportDto';

export const useReportStore = defineStore('report', {
  state: () => ({
    report: null as ReportResponse | null,
    loading: false
  }),

  getters: {
    getReport(state): ReportResponse | null {
      return state.report;
    },
    isLoading(state): boolean {
      return state.loading;
    }
  },

  actions: {
    actionBuildReport(request: ReportRequest): Promise<ReportResponse | null> {
      this.loading = true;
      return api.post('/api/service/report', request)
        .then((response) => {
          this.report = response.data as ReportResponse;
          return this.report;
        })
        .catch((error) => {
          handleError(error);
          return null;
        })
        .finally(() => {
          this.loading = false;
        });
    },

    actionClearReport() {
      this.report = null;
    }
  }
});
