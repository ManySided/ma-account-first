import {defineStore} from 'pinia';
import Ticket, {Category, Operation, TicketList} from 'src/model/dto/TicketDto';
import {api} from 'boot/axios';
import {Notify} from 'quasar';
import {handleError} from 'src/common/ErrorHandler';

export const useTicketStore = defineStore('ticket', {
  state: () => ({
    ticketsOfDay: {} as TicketList
  }),

  getters: {
    getTicketsOfDayList(state) {
      return state.ticketsOfDay;
    }
  },

  actions: {
    actionSaveTicket(ticket: Ticket, callback?: () => void): Promise<void> {
      return api.post('/api/service/ticket', ticket)
        .then(() => {
          if (callback) callback();
          Notify.create({
            color: 'primary',
            position: 'top',
            message: 'Чек сохранён успешно',
            icon: 'check_circle_outline'
          });
        })
        .catch(handleError);
    },

    actionLoadTicketsByFilter(
      accountId: number,
      from: string,
      to: string,
      name?: string,
      categories?: Category[],
      directions?: string[]
    ): Promise<void> {
      return api.post('/api/service/ticket/filter', {
        accountId,
        from,
        to,
        name,
        categories,
        directions
      })
        .then((response) => {
          this.ticketsOfDay = response.data;
        })
        .catch(handleError);
    },

    actionDeleteOperation(operationId: number, callback?: () => void): Promise<void> {
      return api.delete('/api/service/ticket/operation', {params: {operationId}})
        .then(() => {
          if (callback) callback();
          Notify.create({
            color: 'positive',
            position: 'top',
            message: 'Операция удалена',
            icon: 'done'
          });
        })
        .catch(handleError);
    },

    actionUpdateOperation(operation: Operation, callback?: () => void): Promise<void> {
      return api.put('/api/service/ticket/operation', operation)
        .then(() => {
          if (callback) callback();
          Notify.create({
            color: 'primary',
            position: 'top',
            message: 'Операция обновлена успешно',
            icon: 'check_circle_outline'
          });
        })
        .catch(handleError);
    }
  }
});
