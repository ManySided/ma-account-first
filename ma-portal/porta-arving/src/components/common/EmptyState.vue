<template>
  <div class="column flex-center q-py-lg text-app-muted">
    <q-icon :name="icon" size="40px" class="q-mb-sm"/>
    <div>{{ text }}</div>
    <slot/>
  </div>
</template>

<script setup lang="ts">
defineOptions({name: 'EmptyState'});
withDefaults(defineProps<{icon?: string; text?: string}>(), {
  icon: 'inbox',
  text: 'Нет данных'
});
</script>
