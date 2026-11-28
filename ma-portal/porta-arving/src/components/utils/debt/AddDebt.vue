<template>
  <q-btn flat round icon="add_box" @click="methodOpenDialog">
    <q-tooltip class="bg-accent">Добавить операцию по долгу</q-tooltip>
  </q-btn>

  <q-dialog
    v-model="showAddDebt"
    persistent
    backdrop-filter="blur(4px)">
    <q-card>
      <dialog-header title="Добавление операции долга"/>
      <q-card-section>
        <div class="row">
          <div class="col-6 q-pr-xs">
            <q-input outlined v-model="operationSum" label="Сумма" type="number"/>
          </div>
          <div class="col-6 q-pl-xs">
            <date-field v-model:dateVariable="operationDate" field-name="Дата" can-change/>
          </div>
        </div>
      </q-card-section>

      <form-actions confirm-label="Сохранить" @confirm="methodAddValue"/>
    </q-card>
  </q-dialog>
</template>

<script setup lang="ts">
import {ref} from 'vue';
import DateField from 'components/utils/DateField.vue';
import DialogHeader from 'components/common/DialogHeader.vue';
import FormActions from 'components/common/FormActions.vue';
import {nowServerDate} from 'src/common/dateUtils';
import {useDebtStore} from 'stores/debtStore';

defineOptions({name: 'AddDebt'});
const myProps = defineProps(['debtId']);
const myEmits = defineEmits(['addEvent']);

// store
const debtStore = useDebtStore();

// variables
const operationDate = ref(nowServerDate())
const operationSum = ref(0.0)
const showAddDebt = ref(false)

const methodOpenDialog = () => {
  showAddDebt.value = true
}
const methodAddValue = () => {
  showAddDebt.value = false
  updateDebt()
}

const updateDebt = () => {
  debtStore.actionAddDebtOperation(
    myProps.debtId,
    operationDate.value,
    operationSum.value,
    () => myEmits('addEvent'))
}

</script>
