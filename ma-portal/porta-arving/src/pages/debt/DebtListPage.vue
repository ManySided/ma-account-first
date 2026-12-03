<template>
  <q-page>
    <div class="row q-pa-md">
      <q-btn flat color="primary" icon="add" label="Добавить долг"
             @click="$router.push({name: 'debtView'})"/>
    </div>

    <div v-if="storeDebt.getDebts.length" class="row justify-center q-gutter-md">
      <div v-for="item in storeDebt.getDebts" :key="item.id">
        <q-card v-if="item.isActive && !item.deleteFlag" class="app-debt-card" flat bordered>
          <q-item>
            <q-linear-progress rounded size="10px" :value="progress(item)" color="primary" class="q-mt-sm"/>
          </q-item>
          <q-card-section horizontal>
            <q-card-section class="q-pt-xs">
              <div class="text-h6">{{ item.name }}</div>
              <div class="text-caption text-app-muted q-mt-xs">{{ item.description }}</div>
            </q-card-section>
            <q-card-section class="col-5 flex flex-center">
              <q-badge color="white" text-color="primary" :label="progressLabel(item)"/>
            </q-card-section>
          </q-card-section>
          <q-separator/>
          <q-card-actions>
            <q-btn flat round icon="receipt_long"
                   @click="$router.push({name: 'debtEdit', params: {debtId: item.id}})">
              <q-tooltip>Операции по долгу</q-tooltip>
            </q-btn>
            <add-debt v-model:debt-id="item.id" @add-event="refreshAfterAddOperation(item.id)"/>
            <q-btn flat round icon="delete_outline" color="negative" @click="openDeleteDebt(item)">
              <q-tooltip>Удалить долг</q-tooltip>
            </q-btn>
            <q-btn flat round icon="block" @click="openCloseDebt(item)">
              <q-tooltip>Закрыть долг</q-tooltip>
            </q-btn>
          </q-card-actions>
        </q-card>
      </div>
    </div>
    <empty-state v-else icon="account_balance" text="Долги не найдены"/>

    <q-dialog v-model="visibleDeleteView" persistent backdrop-filter="blur(4px)">
      <q-card>
        <dialog-header title="Удаление долга"/>
        <q-card-section>
          Удалить долг «{{ currentDebt.name }}» ({{ progressLabel(currentDebt) }})?
        </q-card-section>
        <form-actions confirm-label="Удалить" danger @confirm="deleteDebt"/>
      </q-card>
    </q-dialog>

    <q-dialog v-model="visibleCloseView" persistent backdrop-filter="blur(4px)">
      <q-card>
        <dialog-header title="Закрытие долга"/>
        <q-card-section>
          Закрыть долг «{{ currentDebt.name }}» ({{ progressLabel(currentDebt) }})?
        </q-card-section>
        <form-actions confirm-label="Закрыть" @confirm="closeDebt"/>
      </q-card>
    </q-dialog>
  </q-page>
</template>

<script lang="ts">
import {defineComponent, ref} from 'vue';
import {useStuffStore} from 'stores/stuffStore';
import {useDebtStore} from 'stores/debtStore';
import {createEmptyDebt, Debt} from 'src/model/dto/DebtDto';
import AddDebt from 'components/utils/debt/AddDebt.vue';
import DialogHeader from 'components/common/DialogHeader.vue';
import FormActions from 'components/common/FormActions.vue';
import EmptyState from 'components/common/EmptyState.vue';
import {formatSum} from 'src/common/formatters';

export default defineComponent({
  name: 'DebtListPage',
  components: {AddDebt, DialogHeader, FormActions, EmptyState},
  setup() {
    const storeStuff = useStuffStore();
    const storeDebt = useDebtStore();
    const accountId = storeStuff.getAccountId;
    storeStuff.actionUpdateTitlePage('Долги');
    storeDebt.actionDebtList(accountId);

    const currentDebt = ref(createEmptyDebt());
    const visibleDeleteView = ref(false);
    const visibleCloseView = ref(false);

    const progress = (debt: Debt) => {
      if (!debt.sumDebt)
        return 0;
      return Math.min(1, Math.max(0, debt.sumDebtCurrent / debt.sumDebt));
    };
    const progressLabel = (debt: Debt) =>
      `${formatSum(debt.sumDebtCurrent)} / ${formatSum(debt.sumDebt)} ${storeStuff.getAccountCurrencyShortName}`;

    // После мутаций перезагружаем список и баланс с сервера, а не тянем закрытый долг отдельным GET.
    const refreshDebts = () => {
      storeDebt.actionDebtList(accountId);
      storeStuff.actionUpdateAccountData(true);
    };
    const refreshAfterAddOperation = (debtId: number | undefined) => {
      if (debtId)
        storeDebt.actionUpdateDebt(debtId);
      storeStuff.actionUpdateAccountData(true);
    };
    const openCloseDebt = (debt: Debt) => {
      currentDebt.value = debt;
      visibleCloseView.value = true;
    };
    const openDeleteDebt = (debt: Debt) => {
      currentDebt.value = debt;
      visibleDeleteView.value = true;
    };
    const closeDebt = () => {
      storeDebt.actionCloseDebt(currentDebt.value.id, () => {
        visibleCloseView.value = false;
        refreshDebts();
      });
    };
    const deleteDebt = () => {
      storeDebt.actionDeleteDebt(currentDebt.value.id, () => {
        visibleDeleteView.value = false;
        refreshDebts();
      });
    };

    return {
      storeStuff,
      storeDebt,
      currentDebt,
      visibleDeleteView,
      visibleCloseView,
      progress,
      progressLabel,
      refreshAfterAddOperation,
      openCloseDebt,
      closeDebt,
      openDeleteDebt,
      deleteDebt
    };
  }
});
</script>
