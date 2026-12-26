<template>
  <q-layout view="lHh Lpr lFf">
    <q-header elevated class="bg-app-brand">
      <q-toolbar class="q-py-sm q-px-md">
        <q-toolbar-title>
          <q-btn color="white" icon="menu" flat>
            <q-menu>
              <q-list dense style="min-width: 140px">
                <q-item clickable v-close-popup @click="$router.push({name: 'account'})">
                  <q-item-section>Текущий счёт</q-item-section>
                </q-item>
                <q-item clickable v-close-popup @click="$router.push({name: 'category'})">
                  <q-item-section>Категории</q-item-section>
                </q-item>
                <q-item clickable v-close-popup @click="$router.push({name: 'tickets'})">
                  <q-item-section>Операции</q-item-section>
                </q-item>
                <q-item clickable v-close-popup @click="$router.push({name: 'debts'})">
                  <q-item-section>Долги</q-item-section>
                </q-item>
                <q-item clickable v-close-popup @click="$router.push({name: 'reports'})">
                  <q-item-section>Отчёты</q-item-section>
                </q-item>
                <q-separator/>
                <q-item clickable v-close-popup @click="$router.push({name: 'importCsv'})">
                  <q-item-section>Импорт</q-item-section>
                </q-item>
              </q-list>
            </q-menu>
          </q-btn>
          <q-avatar square>
            <q-img src="~assets/logo.png"></q-img>
          </q-avatar>
          <b>Arving</b>
        </q-toolbar-title>
        <q-spinner color="white" size="24px" v-if="storeStuff.isShowLoadState"/>
        <div class="app-page-title">{{ storeStuff.titlePage }}</div>
        <q-space/>
        <q-item clickable @click="$router.push({name: 'dashboard'})">
          <q-item-section>
            <q-item-label>{{ storeStuff.getAccountName }}</q-item-label>
            <q-item-label caption class="text-white">
              {{ storeStuff.getAccountCurrentSum }} {{ storeStuff.getAccountCurrencyShortName }}
            </q-item-label>
          </q-item-section>
        </q-item>
        <q-btn flat round dense color="white" icon="logout" aria-label="Выйти" @click="logout">
          <q-tooltip>Выйти</q-tooltip>
        </q-btn>
      </q-toolbar>
    </q-header>

    <q-page-container>
      <router-view :key="String($route.params.accountId)"></router-view>
    </q-page-container>
  </q-layout>
</template>

<script setup lang="ts">
import {watch} from 'vue';
import {useRoute} from 'vue-router';
import {useStuffStore} from 'stores/stuffStore';
import {logout} from 'boot/keycloak';

defineOptions({name: 'WorkspaceLayout'});

const props = defineProps({accountId: Number});
const route = useRoute();
const storeStuff = useStuffStore();

// Счёт может измениться без пересоздания layout — обновляем стор и данные шапки.
const loadAccount = () => {
  if (props.accountId) {
    storeStuff.actionSetAccountId(props.accountId);
    storeStuff.actionUpdateAccountData();
  }
};

loadAccount();
watch(() => route.params.accountId, loadAccount);
</script>
