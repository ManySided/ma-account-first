import {defineStore} from 'pinia';
import {api} from 'boot/axios';
import {handleError} from 'src/common/ErrorHandler';
import {
  ReportOperationsRequest,
  ReportOperationsResponse,
  ReportRequest,
  ReportResponse
} from 'src/model/dto/ReportDto';

export const useReportStore = defineStore('report', {
  state: () => ({
    report: null as ReportResponse | null,
    loading: false,
    operations: null as ReportOperationsResponse | null,
    operationsLoading: false
  }),

  getters: {
    getReport(state): ReportResponse | null {
      return state.report;
    },
    isLoading(state): boolean {
      return state.loading;
    },
    getOperations(state): ReportOperationsResponse | null {
      return state.operations;
    },
    isOperationsLoading(state): boolean {
      return state.operationsLoading;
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

    actionLoadOperations(request: ReportOperationsRequest): Promise<ReportOperationsResponse | null> {
      this.operationsLoading = true;
      return api.post('/api/service/report/operations', request)
        .then((response) => {
          this.operations = response.data as ReportOperationsResponse;
          return this.operations;
        })
        .catch((error) => {
          this.operations = null;
          handleError(error);
          return null;
        })
        .finally(() => {
          this.operationsLoading = false;
        });
    },

    actionClearReport() {
      this.report = null;
      this.operations = null;
    }
  }
});
