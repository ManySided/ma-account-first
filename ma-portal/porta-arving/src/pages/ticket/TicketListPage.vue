<template>
  <q-page>
    <div class="q-pa-md">
      <div class="row q-gutter-md">
        <div class="col-md-3 col-12">
          <q-card flat bordered>
            <q-card-section class="q-pb-xs">
              <div class="text-overline">Фильтр</div>
            </q-card-section>
            <q-card-section class="q-pt-none">
              <div class="column q-gutter-sm">
                <date-field v-model:date-variable="filterStartDate"
                            field-name="дата начала"
                            can-change/>
                <date-field v-model:date-variable="filterEndDate"
                            field-name="дата окончания"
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
                    :title="formatSum(itemDay.sumOfDay)"
                  >
                    <div
                      v-for="(itemTicket, indexTicket) in itemDay.tickets"
                      :key="indexTicket"
                      class="q-mb-md"
                    >
                      <q-card flat bordered class="bg-grey-1">
                        <q-card-section class="q-py-sm">
                          <div class="row items-center q-gutter-x-sm">
                            <q-icon
                              :name="itemTicket.ticketDirection === 'INCOME' ? 'arrow_circle_up' : 'arrow_circle_down'"
                              :color="itemTicket.ticketDirection === 'INCOME' ? 'positive' : 'negative'"
                              size="20px"
                            />
                            <span>{{ itemTicket.ticketDirection === 'INCOME' ? 'Доход' : 'Расход' }}</span>
                          </div>
                        </q-card-section>
                        <q-separator/>
                        <q-list>
                          <q-item
                            v-for="(itemOperation, indexOperation) in itemTicket.operations"
                            :key="indexOperation"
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
                            <q-item-section>
                              <q-item-label>{{ itemOperation.name }}</q-item-label>
                              <q-item-label v-if="itemOperation.comment" caption>
                                {{ itemOperation.comment }}
                              </q-item-label>
                              <q-item-label caption>
                                <q-chip
                                  v-for="(itemTag, indexTag) in itemOperation.tags"
                                  :key="indexTag"
                                  size="sm"
                                  color="primary"
                                  text-color="white"
                                >
                                  {{ itemTag.name }}
                                </q-chip>
                              </q-item-label>
                            </q-item-section>
                            <q-item-section side class="gt-sm">
                              <q-badge outline color="primary">
                                {{ getCategoryName(itemOperation) }}
                              </q-badge>
                            </q-item-section>
                            <q-item-section side>
                              <div class="text-right">{{ formatSum(itemOperation.sum) }}</div>
                            </q-item-section>
                          </q-item>
                        </q-list>
                        <q-separator/>
                        <q-list>
                          <q-item>
                            <q-item-section>
                              <div class="text-right text-weight-bold">
                                {{ formatSum(itemTicket.totalSum) }}
                              </div>
                            </q-item-section>
                          </q-item>
                        </q-list>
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
      <q-card style="max-width: 90vw;">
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
</script>
