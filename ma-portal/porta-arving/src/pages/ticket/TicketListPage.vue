<template>
  <q-page>
    <div class="q-pa-md">
      <div class="row q-col-gutter-md">
        <div class="col-md-3 col-12">
          <q-card flat bordered>
            <q-card-section class="q-pb-xs">
              <div class="text-overline">Фильтр</div>
            </q-card-section>
            <q-card-section class="q-pt-none">
              <div class="column q-gutter-y-md">
                <date-field v-model:date-variable="filterStartDate"
                            field-name="Дата начала"
                            can-change/>
                <date-field v-model:date-variable="filterEndDate"
                            field-name="Дата окончания"
                            can-change/>
                <q-input v-model="filterName" outlined label="Описание" clearable/>
                <q-btn color="primary" label="Найти" @click="findTicketsMethod"/>
              </div>
            </q-card-section>
          </q-card>
        </div>

        <div class="col-md col-12">
          <q-card flat bordered>
            <q-card-section class="q-pb-xs">
              <div class="row items-center no-wrap">
                <div class="col text-overline">Операции</div>
                <div class="col-auto">
                  <q-btn color="primary"
                         icon="add"
                         size="sm"
                         label="Добавить чек"
                         @click="$router.push({name: 'ticketEdit'})"/>
                </div>
              </div>
            </q-card-section>
            <q-card-section>
              <q-scroll-area class="app-scroll-list">
                <empty-state
                  v-if="isEmptyList(storeTicket.getTicketsOfDayList)"
                  icon="receipt_long"
                  text="Операции не найдены"
                />
                <q-timeline v-else color="primary">
                  <q-timeline-entry
                    v-for="(itemDay, indexDay) in storeTicket.getTicketsOfDayList.days"
                    :key="indexDay"
                    :subtitle="toViewDate(itemDay.dayDate)"
                    :title="'Сумма за день: ' + formatSum(itemDay.sumOfDay)"
                  >
                    <div
                      v-for="(itemTicket, indexTicket) in itemDay.tickets"
                      :key="indexTicket"
                      class="q-mb-md"
                    >
                      <q-card flat class="app-ticket-card">
                        <div class="app-ticket-strip" :class="directionClass(itemTicket.ticketDirection)"/>
                        <q-card-section class="q-py-sm" :class="directionClass(itemTicket.ticketDirection)">
                          <div class="row items-center justify-between no-wrap">
                            <div class="row items-center q-gutter-x-sm">
                              <q-icon :name="directionIcon(itemTicket.ticketDirection)" size="20px"/>
                              <span class="text-weight-medium">{{ directionLabel(itemTicket.ticketDirection) }}</span>
                            </div>
                            <span class="app-direction-badge" :class="directionTextClass(itemTicket.ticketDirection)">
                              {{ directionLabel(itemTicket.ticketDirection) }}
                            </span>
                          </div>
                        </q-card-section>
                        <q-list>
                          <q-item
                            v-for="(itemOperation, indexOperation) in itemTicket.operations"
                            :key="indexOperation"
                            class="app-operation-row"
                            clickable
                          >
                            <q-menu auto-close>
                              <q-list style="min-width: 160px">
                                <q-item clickable @click="viewEditOperationMethod(itemOperation)">
                                  <q-item-section avatar>
                                    <q-icon name="edit"/>
                                  </q-item-section>
                                  <q-item-section>Редактировать</q-item-section>
                                </q-item>
                                <q-item clickable @click="viewDeleteOperationMethod(itemOperation)">
                                  <q-item-section avatar>
                                    <q-icon name="delete_outline"/>
                                  </q-item-section>
                                  <q-item-section>Удалить</q-item-section>
                                </q-item>
                              </q-list>
                            </q-menu>
                            <div class="min-width-0">
                              <div class="text-body2">{{ itemOperation.name }}</div>
                              <div v-if="itemOperation.comment" class="text-caption text-app-muted q-mt-xs">
                                {{ itemOperation.comment }}
                              </div>
                              <div class="app-operation-tags q-mt-xs">
                                <q-chip
                                  v-for="(itemTag, indexTag) in itemOperation.tags"
                                  :key="indexTag"
                                  size="sm"
                                  dense
                                  color="primary"
                                  text-color="white"
                                >
                                  {{ itemTag.name }}
                                </q-chip>
                              </div>
                            </div>
                            <div class="app-operation-category">
                              <q-badge outline color="primary">
                                {{ getCategoryName(itemOperation) }}
                              </q-badge>
                            </div>
                            <div class="app-operation-sum text-weight-medium">
                              {{ formatSum(itemOperation.sum) }}
                            </div>
                          </q-item>
                        </q-list>
                        <div class="app-ticket-dashed"/>
                        <div class="app-ticket-total">
                          <span class="text-app-muted">Итого по чеку</span>
                          <span class="app-operation-sum text-weight-bold"
                                :class="directionTextClass(itemTicket.ticketDirection)">
                            {{ formatSum(itemTicket.totalSum) }}
                          </span>
                        </div>
                      </q-card>
                    </div>
                  </q-timeline-entry>
                </q-timeline>
              </q-scroll-area>
            </q-card-section>
          </q-card>
        </div>
      </div>
    </div>

    <q-dialog v-model="deleteOperationView" persistent backdrop-filter="blur(4px)">
      <q-card class="app-dialog-card">
        <dialog-header title="Удаление операции"/>
        <q-card-section>
          Удалить операцию «{{ currentOperation.name }}» на сумму {{ formatSum(currentOperation.sum) }}?
        </q-card-section>
        <form-actions confirm-label="Удалить" danger @confirm="deleteOperationMethod"/>
      </q-card>
    </q-dialog>

    <q-dialog v-model="editOperationView" persistent backdrop-filter="blur(4px)" full-width>
      <q-card>
        <dialog-header title="Редактирование операции"/>
        <q-card-section>
          <operation-edit-row
            v-model:operation-variable="currentOperation"
            :account-id="storeStuff.getAccountId"
          />
        </q-card-section>
        <form-actions confirm-label="Сохранить" @confirm="saveOperationMethod"/>
      </q-card>
    </q-dialog>
  </q-page>
</template>

<script setup lang="ts">
import {ref} from 'vue';
import {useTicketStore} from 'stores/ticketStore';
import {useStuffStore} from 'stores/stuffStore';
import {useTagStore} from 'stores/tagsStore';
import DateField from 'components/utils/DateField.vue';
import OperationEditRow from 'components/utils/OperationEditRow.vue';
import DialogHeader from 'components/common/DialogHeader.vue';
import FormActions from 'components/common/FormActions.vue';
import EmptyState from 'components/common/EmptyState.vue';
import {isValidOperation, Operation, TicketList} from 'src/model/dto/TicketDto';
import {parseServerDate, toServerDate, toViewDate} from 'src/common/dateUtils';
import {formatSum} from 'src/common/formatters';

defineOptions({name: 'TicketListPage'});

const storeStuff = useStuffStore();
const storeTicket = useTicketStore();
const storeTags = useTagStore();

const startDate = toServerDate(storeStuff.getTicketsFilterPeriodFrom);
const endDate = toServerDate(storeStuff.getTicketsFilterPeriodTo);

storeStuff.actionUpdateTitlePage('Просмотр чеков');
// Баланс уже загружает WorkspaceLayout; здесь только список чеков.
storeTicket.actionLoadTicketsByFilter(storeStuff.getAccountId, startDate, endDate);

const filterName = ref('');
const filterStartDate = ref(startDate);
const filterEndDate = ref(endDate);
const currentOperation = ref({
  sum: 0,
  name: '',
  comment: '',
  category: {}
} as Operation);
const deleteOperationView = ref(false);
const editOperationView = ref(false);

const findTicketsMethod = () => {
  storeStuff.actionUpdateTicketsFilterPeriodFrom(
    parseServerDate(filterStartDate.value) ?? new Date());
  storeStuff.actionUpdateTicketsFilterPeriodTo(
    parseServerDate(filterEndDate.value) ?? new Date());
  storeTicket.actionLoadTicketsByFilter(
    storeStuff.getAccountId,
    filterStartDate.value,
    filterEndDate.value,
    filterName.value
  );
};

const refreshAfterMutation = () => {
  storeStuff.actionUpdateAccountData(true);
  findTicketsMethod();
};

const viewDeleteOperationMethod = (operation: Operation) => {
  currentOperation.value = operation;
  deleteOperationView.value = true;
};

const deleteOperationMethod = () => {
  if (currentOperation.value.id) {
    storeTicket.actionDeleteOperation(currentOperation.value.id, () => {
      deleteOperationView.value = false;
      refreshAfterMutation();
    });
  }
};

const viewEditOperationMethod = (operation: Operation) => {
  storeTags.actionLoadTags(storeStuff.getAccountId);
  currentOperation.value = operation;
  editOperationView.value = true;
};

const saveOperationMethod = () => {
  if (currentOperation.value && isValidOperation(currentOperation.value)) {
    storeTicket.actionUpdateOperation(currentOperation.value, () => {
      editOperationView.value = false;
      refreshAfterMutation();
    });
  }
};

const isEmptyList = (ticketList: TicketList): boolean =>
  !ticketList || !ticketList.days || ticketList.days.length === 0;

const getCategoryName = (operation: Operation): string => operation.category?.name ?? '';

const directionLabel = (direction: string): string =>
  direction === 'INCOME' ? 'Доход' : 'Расход';

const directionIcon = (direction: string): string =>
  direction === 'INCOME' ? 'arrow_circle_up' : 'arrow_circle_down';

const directionClass = (direction: string): string =>
  direction === 'INCOME' ? 'app-income' : 'app-expenditure';

const directionTextClass = (direction: string): string =>
  direction === 'INCOME' ? 'app-income-text' : 'app-expenditure-text';
</script>
