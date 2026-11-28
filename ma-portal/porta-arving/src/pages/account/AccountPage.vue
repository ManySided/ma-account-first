<template>
  <q-page>
    <div class="q-pa-md">
      <div class="row justify-center">
        <div class="col-md-8 col-12">
          <q-card flat bordered>
            <q-card-section>
              <div class="q-gutter-y-md column">
                <q-input
                  outlined
                  v-model="thisAccount.name"
                  label="Название"
                  hide-bottom-space
                  :error="!isValidFieldName"
                  error-message="Поле «Название» должно быть заполнено"/>
                <q-input outlined v-model="thisAccount.comment" type="textarea" label="Комментарий"/>
                <q-input outlined v-model="thisAccount.startSum"
                         type="number"
                         min="0"
                         :error="!isValidFieldStartSum"
                         error-message="Поле «Начальная сумма» должно быть заполнено"
                         hide-bottom-space
                         readonly
                         label="Начальная сумма"/>
                <q-input outlined v-model="thisAccount.currentSum"
                         type="number"
                         readonly
                         label="Текущая сумма"/>
                <q-select outlined
                          v-model="thisAccount.currency"
                          :options="storeDict.currency"
                          option-label="name"
                          hide-bottom-space
                          :error="!isValidFieldCurrency"
                          error-message="Поле «Валюта» должно быть заполнено"
                          label="Валюта"/>
                <date-field
                  v-model:dateVariable="thisAccount.created"
                  field-name="Дата создания"
                  can-change
                  with-time/>
              </div>
            </q-card-section>

            <q-separator dark/>

            <q-card-actions>
              <q-btn flat @click="openDialog">Сохранить</q-btn>
              <q-btn flat v-if="thisAccount.id!=null" @click="removeDialog">Удалить</q-btn>
            </q-card-actions>
          </q-card>
        </div>
      </div>
    </div>

    <q-dialog v-model="showDialogSave" persistent backdrop-filter="blur(4px)">
      <q-card style="width: 600px; max-width: 90vw;">
        <dialog-header title="Сохранение счёта"/>
        <q-card-section>
          Сохранить счёт «{{ thisAccount.name }}»?
        </q-card-section>
        <form-actions confirm-label="Сохранить" @confirm="saveAccount"/>
      </q-card>
    </q-dialog>

    <q-dialog v-model="showDialogRemove" persistent backdrop-filter="blur(4px)">
      <q-card style="width: 600px; max-width: 90vw;">
        <dialog-header title="Удаление счёта"/>
        <q-card-section>
          Удалить счёт «{{ thisAccount.name }}»?
        </q-card-section>
        <form-actions confirm-label="Удалить" danger @confirm="removeAccount"/>
      </q-card>
    </q-dialog>
  </q-page>
</template>

<script lang="ts">
import {computed, defineComponent, ref} from 'vue';
import {useDictionaryStore} from 'stores/dictStore';
import {useAccountStore} from 'stores/accountStore';
import Account from 'src/model/dto/AccountDto';
import DateField from 'components/utils/DateField.vue';
import {nowServerDateTime} from 'src/common/dateUtils';
import {notifyValidationError} from 'src/common/formatters';
import {useStuffStore} from 'stores/stuffStore';
import {useRouter} from 'vue-router';
import DialogHeader from 'components/common/DialogHeader.vue';
import FormActions from 'components/common/FormActions.vue';

export default defineComponent({
  name: 'AccountPage',
  components: {DateField, DialogHeader, FormActions},
  setup() {
    // init store
    const storeStuff = useStuffStore();
    const storeDict = useDictionaryStore();
    const storeAccount = useAccountStore();

    // settings
    const thisAccount = ref({
      name: '',
      comment: '',
      startSum: 0,
      currentSum: 0,
      created: nowServerDateTime(),
      actual: true
    } as Account);

    const showDialogSave = ref(false);
    const showDialogRemove = ref(false);
    // validate parameters
    const isValidFieldName = computed(() => thisAccount.value && thisAccount.value.name && thisAccount.value.name.length > 0)
    const isValidFieldStartSum = computed(() => thisAccount.value && thisAccount.value.startSum >= 0)
    const isValidFieldCurrency = computed(() => thisAccount.value && !!thisAccount.value.currency)

    const catchResponse = (response: Account) => {
      thisAccount.value = response
    }

    // upload data
    storeStuff.actionUpdateTitlePage('Текущий счёт');
    storeDict.upLoadDictionary();
    if (storeStuff.getAccountId)
      storeAccount.loadAccountById(
        storeStuff.getAccountId,
        catchResponse
      );

    // methods
    const newAccount = () => {
      thisAccount.value = {
        name: '',
        comment: '',
        startSum: 0,
        currentSum: 0,
        created: nowServerDateTime(),
        actual: true
      } as Account;
    }
    const openDialog = () => {
      // произвести валидацию
      if (isValidFieldName.value && isValidFieldStartSum.value && isValidFieldCurrency.value) {
        // открыть окно
        showDialogSave.value = true
      } else {
        notifyValidationError();
      }
    }
    const removeDialog = () => {
      showDialogRemove.value = true
    }
    const router = useRouter();
    const saveAccount = () => {
      storeAccount.saveAccount(thisAccount.value, () => {
        showDialogSave.value = false;
        storeStuff.actionUpdateAccountData(true);
      });
    }
    const removeAccount = async () => {
      try {
        await storeAccount.removeAccount(thisAccount.value);
      } catch {
        // handleError уже показал уведомление: остаёмся на странице с не удалённым счётом.
        return;
      }
      showDialogRemove.value = false;
      await storeAccount.loadAccounts();
      newAccount();
      await router.push({name: 'dashboard'});
    }

    return {
      // store
      storeDict,
      storeAccount,
      // methods
      newAccount,
      openDialog,
      removeDialog,
      saveAccount,
      removeAccount,
      // variable
      thisAccount,
      showDialogSave,
      showDialogRemove,

      isValidFieldName,
      isValidFieldStartSum,
      isValidFieldCurrency,
    }
  }
});
</script>
