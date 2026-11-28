<template>
  <q-page>
    <div class="row q-pa-md items-center q-gutter-sm">
      <q-btn flat color="primary" icon="add" label="Добавить счёт" @click="showViewCreateAccountMethod"/>
      <q-toggle v-model="showDeleteAccounts" label="Показать удалённые"/>
    </div>

    <div v-if="storeAccount.getAccounts.length" class="row justify-center q-gutter-md">
      <div v-for="item in storeAccount.getAccounts" :key="item.id">
        <q-card v-if="item.actual || showDeleteAccounts" class="app-account-card" flat bordered>
          <q-card-section>
            <div :class="item.actual ? 'text-h6' : 'text-h6 text-app-muted app-deleted-account'">
              {{ item.name }}
            </div>
            <div class="text-subtitle2">
              {{ formatSum(item.currentSum) }}
              <q-icon :name="item.currency.symbol"/>
            </div>
          </q-card-section>
          <q-separator/>
          <q-card-actions>
            <q-btn flat color="primary" @click="$router.push({name: 'tickets', params: {accountId: item.id}})">
              Операции
            </q-btn>
          </q-card-actions>
        </q-card>
      </div>
    </div>
    <empty-state v-else icon="account_balance_wallet" text="Счета не созданы"/>

    <q-dialog v-model="viewCreateAccount" persistent backdrop-filter="blur(4px)">
      <q-card style="width: 700px; max-width: 80vw;">
        <dialog-header title="Создание счёта"/>
        <q-card-section>
          <account-modal v-model:accountVariable="newAccount"/>
        </q-card-section>
        <form-actions confirm-label="Сохранить" @confirm="createAccountMethod"/>
      </q-card>
    </q-dialog>
  </q-page>
</template>

<script lang="ts">
import {defineComponent, ref} from 'vue';
import {useAccountStore} from 'stores/accountStore';
import {createEmptyAccount, isValidAccount} from 'src/model/dto/AccountDto';
import AccountModal from 'components/utils/AccountModal.vue';
import EmptyState from 'components/common/EmptyState.vue';
import DialogHeader from 'components/common/DialogHeader.vue';
import FormActions from 'components/common/FormActions.vue';
import {formatSum, notifyValidationError} from 'src/common/formatters';

export default defineComponent({
  name: 'DashboardPage',
  components: {AccountModal, EmptyState, DialogHeader, FormActions},
  setup() {
    const storeAccount = useAccountStore();
    storeAccount.loadAccounts();

    const showDeleteAccounts = ref(false);
    const viewCreateAccount = ref(false);
    const newAccount = ref(createEmptyAccount());

    const showViewCreateAccountMethod = () => {
      newAccount.value = createEmptyAccount();
      viewCreateAccount.value = true;
    };
    const createAccountMethod = () => {
      if (isValidAccount(newAccount.value)) {
        viewCreateAccount.value = false;
        storeAccount.saveAccount(newAccount.value, () => storeAccount.loadAccounts());
      } else {
        notifyValidationError();
      }
    };

    return {
      storeAccount,
      showDeleteAccounts,
      viewCreateAccount,
      newAccount,
      formatSum,
      showViewCreateAccountMethod,
      createAccountMethod
    };
  }
});
</script>
