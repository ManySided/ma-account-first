<template>
  <q-card-actions align="right">
    <q-btn flat color="primary" label="Отмена" v-close-popup/>
    <q-btn
      flat
      :color="danger ? 'negative' : 'primary'"
      :label="confirmLabel"
      @click="$emit('confirm')"
    />
  </q-card-actions>
</template>

<script setup lang="ts">
defineOptions({name: 'FormActions'});
withDefaults(defineProps<{confirmLabel?: string; danger?: boolean}>(), {
  confirmLabel: 'Сохранить',
  danger: false
});
defineEmits(['confirm']);
</script>
