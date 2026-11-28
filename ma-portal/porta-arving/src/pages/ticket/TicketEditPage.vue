<template>
  <q-page>
    <div class="q-pa-md">
      <q-card flat bordered>
        <q-card-section class="q-pb-xs">
          <q-btn flat color="primary" icon="arrow_back" label="Вернуться" @click="leavePage"/>
        </q-card-section>
        <q-card-section class="q-pt-none">
          <div class="row q-gutter-md items-center">
            <div class="col-md-2 col-12">
              <date-field v-model:date-variable="thisTicket.date" field-name="Дата чека" can-change/>
            </div>
            <div class="col-md-2 col-12">
              <q-select
                v-model="thisTicket.ticketDirection"
                :options="ticketDirection"
                option-value="value"
                option-label="label"
                label="Направление чека"
                emit-value
                map-options
                outlined
                hide-bottom-space
              />
            </div>
            <div class="col-md-2 col-12">
              <q-item class="app-date-field rounded-borders">
                <q-item-section>
                  <q-item-label caption class="text-app-muted">Итого</q-item-label>
                  <span>{{ formatSum(thisTicket.totalSum) }}</span>
                </q-item-section>
              </q-item>
            </div>
            <div class="col-md col-12 column items-end">
              <q-btn color="primary" icon="note_add" label="Сохранить чек" @click="saveTicket"/>
            </div>
          </div>
        </q-card-section>
        <q-separator/>
        <q-card-section>
          <q-scroll-area class="app-scroll-list">
            <q-list separator>
              <q-item v-for="(itemOperation, indexOperation) in thisTicket.operations" :key="indexOperation">
                <q-item-section side top>
                  <q-badge outline color="primary" :label="getNumberPosition(indexOperation)"/>
                  <q-btn
                    flat
                    dense
                    round
                    icon="delete_outline"
                    color="negative"
                    :disable="thisTicket.operations.length === 1"
                    @click="removeOperation(indexOperation)"
                  >
                    <q-tooltip>Удалить операцию</q-tooltip>
                  </q-btn>
                </q-item-section>
                <q-item-section>
                  <operation-edit-row
                    v-model:operation-variable="thisTicket.operations[indexOperation]"
                    :account-id="storeStuff.getAccountId"
                    @change-sum="refreshTotalSum"
                  />
                </q-item-section>
              </q-item>
            </q-list>
            <div class="row justify-end q-mt-md">
              <q-btn flat color="primary" icon="add_circle_outline" label="Добавить операцию" @click="addOperation"/>
            </div>
          </q-scroll-area>
        </q-card-section>
      </q-card>
    </div>
  </q-page>
</template>

<script setup lang="ts">
import {ref} from 'vue';
import {useRouter} from 'vue-router';
import DateField from 'components/utils/DateField.vue';
import OperationEditRow from 'components/utils/OperationEditRow.vue';
import {nowServerDate} from 'src/common/dateUtils';
import {formatSum, notifyValidationError} from 'src/common/formatters';
import Ticket, {isValidTicket, ticketDirection} from 'src/model/dto/TicketDto';
import {useTicketStore} from 'stores/ticketStore';
import {useStuffStore} from 'stores/stuffStore';
import {useTagStore} from 'stores/tagsStore';

defineOptions({name: 'TicketEditPage'});

const storeTicket = useTicketStore();
const storeStuff = useStuffStore();
const storeTags = useTagStore();
const router = useRouter();

storeStuff.actionUpdateTitlePage('Создание чека');
storeTags.actionLoadTags(storeStuff.getAccountId);

const thisTicket = ref({
  ticketDirection: 'EXPENDITURE',
  date: nowServerDate(),
  accountId: storeStuff.getAccountId,
  operations: [
    {
      sum: 0,
      name: '',
      comment: '',
      category: {}
    }
  ],
  totalSum: 0
} as Ticket);

const addOperation = () => {
  thisTicket.value.operations.push({
    sum: 0,
    name: '',
    comment: '',
    category: {name: ''},
    isActive: true
  });
};

const getNumberPosition = (itemIndex: number): string => String(itemIndex + 1).padStart(2, '0');

const removeOperation = (operationIndex: number) => {
  thisTicket.value.operations.splice(operationIndex, 1);
  refreshTotalSum();
};

const refreshTotalSum = () => {
  thisTicket.value.totalSum = thisTicket.value.operations
    .reduce((sum, current) => Number(sum) + Number(current.sum), 0);
};

const saveTicket = () => {
  if (isValidTicket(thisTicket.value)) {
    storeTicket.actionSaveTicket(thisTicket.value, leavePage);
  } else {
    notifyValidationError('Чек заполнен некорректно');
  }
};

const leavePage = () => {
  void router.push({name: 'tickets'});
};
</script>
