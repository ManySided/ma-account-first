<template>
  <q-bar class="app-dialog-header">
    <div class="text-subtitle2">{{ title }}</div>
    <q-space/>
    <q-btn dense flat icon="close" v-close-popup>
      <q-tooltip>Закрыть</q-tooltip>
    </q-btn>
  </q-bar>
</template>

<script setup lang="ts">
defineOptions({name: 'DialogHeader'});
defineProps<{title: string}>();
</script>
