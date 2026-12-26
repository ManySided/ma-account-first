<template>
  <q-page>
    <div class="q-pa-md">
      <div class="row items-center justify-between q-gutter-sm q-mb-md">
        <div class="text-h6">Мои счета</div>
        <div class="row items-center q-gutter-sm">
          <q-toggle v-model="showDeleteAccounts" label="Показать удалённые"/>
          <q-btn color="primary" icon="add" label="Добавить счёт" @click="showViewCreateAccountMethod"/>
        </div>
      </div>

      <div v-if="visibleAccounts.length" class="row q-col-gutter-md">
        <div v-for="item in visibleAccounts" :key="item.id" class="col-xs-12 col-sm-6 col-md-4 col-lg-3">
          <q-card flat bordered class="app-account-card" :class="{'app-deleted-account': !item.actual}">
            <q-card-section>
              <div class="row items-start justify-between q-gutter-x-sm">
                <div class="text-subtitle1 text-weight-medium ellipsis">{{ item.name }}</div>
              </div>
              <div v-if="item.comment" class="text-caption text-app-muted q-mt-xs ellipsis">
                {{ item.comment }}
              </div>
              <div class="text-h6 q-mt-md">
                {{ formatSum(item.currentSum) }}
                <span class="text-subtitle1 text-app-muted q-ml-xs">{{ safeCurrencySymbol(item.currency?.symbol) }}</span>
              </div>
            </q-card-section>
            <q-separator/>
            <q-card-actions align="right">
              <q-btn flat color="primary" label="Операции"
                     @click="$router.push({name: 'tickets', params: {accountId: item.id}})"/>
            </q-card-actions>
          </q-card>
        </div>
      </div>
      <empty-state v-else icon="account_balance_wallet" text="Счета не созданы"/>

      <q-dialog v-model="viewCreateAccount" persistent backdrop-filter="blur(4px)">
        <q-card class="app-dialog-card">
          <dialog-header title="Создание счёта"/>
          <q-card-section>
            <account-modal v-model:account-variable="newAccount"/>
          </q-card-section>
          <form-actions confirm-label="Сохранить" @confirm="createAccountMethod"/>
        </q-card>
      </q-dialog>
    </div>
  </q-page>
</template>

<script lang="ts">
import {defineComponent, computed, ref} from 'vue';
import {useAccountStore} from 'stores/accountStore';
import {createEmptyAccount, isValidAccount} from 'src/model/dto/AccountDto';
import AccountModal from 'components/utils/AccountModal.vue';
import EmptyState from 'components/common/EmptyState.vue';
import DialogHeader from 'components/common/DialogHeader.vue';
import FormActions from 'components/common/FormActions.vue';
import {formatSum, notifyValidationError, safeCurrencySymbol} from 'src/common/formatters';

export default defineComponent({
  name: 'DashboardPage',
  components: {AccountModal, EmptyState, DialogHeader, FormActions},
  setup() {
    const storeAccount = useAccountStore();
    storeAccount.loadAccounts();

    const showDeleteAccounts = ref(false);
    const viewCreateAccount = ref(false);
    const newAccount = ref(createEmptyAccount());

    // Порядок стабилен и не зависит от порядка строк, пришедших с сервера.
    const visibleAccounts = computed(() => storeAccount.getAccounts
      .filter((item) => item.actual || showDeleteAccounts.value)
      .slice()
      .sort((left, right) => (left.id ?? 0) - (right.id ?? 0)));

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
      visibleAccounts,
      formatSum,
      safeCurrencySymbol,
      showViewCreateAccountMethod,
      createAccountMethod
    };
  }
});
</script>
