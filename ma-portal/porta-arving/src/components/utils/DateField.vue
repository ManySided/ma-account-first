<template>
  <q-item
    class="app-date-field rounded-borders"
    :class="canChange ? 'cursor-pointer' : ''"
    @click="canChange && (showDate = true)"
  >
    <q-item-section>
      <q-item-label caption class="text-app-muted">{{ fieldName }}</q-item-label>
      <span>{{ displayValue }}</span>
    </q-item-section>
    <q-item-section v-if="canChange" side>
      <q-icon name="event" class="cursor-pointer" @click.stop>
        <q-popup-proxy v-model="showDate" cover transition-show="scale" transition-hide="scale">
          <q-date v-model="pickerValue" :mask="mask">
            <div class="row items-center justify-end">
              <q-btn v-close-popup flat color="primary" label="Закрыть"/>
            </div>
          </q-date>
        </q-popup-proxy>
      </q-icon>
      <q-icon v-if="withTime" name="access_time" class="cursor-pointer q-ml-sm" @click.stop>
        <q-popup-proxy v-model="showTime" cover transition-show="scale" transition-hide="scale">
          <q-time v-model="pickerValue" :mask="mask" format24h>
            <div class="row items-center justify-end">
              <q-btn v-close-popup flat color="primary" label="Закрыть"/>
            </div>
          </q-time>
        </q-popup-proxy>
      </q-icon>
    </q-item-section>
  </q-item>
</template>

<script setup lang="ts">
import {computed, ref} from 'vue';
import {nowServerDate, nowServerDateTime, parseServerDate, serverMask, toViewDate} from 'src/common/dateUtils';

interface DateFieldProps {
  fieldName?: string;
  canChange?: boolean;
  withTime?: boolean;
}

defineOptions({name: 'DateField'});
const props = withDefaults(defineProps<DateFieldProps>(), {
  fieldName: 'Дата',
  canChange: false,
  withTime: false
});

// Единая модель для q-date и q-time: время меняет только время, дата — только дату.
const dateVariable = defineModel<string>('dateVariable', {default: ''});
const mask = computed(() => serverMask(props.withTime));
const displayValue = computed(() => toViewDate(dateVariable.value, props.withTime));

const pickerValue = computed({
  get: () => parseServerDate(dateVariable.value, props.withTime)
    ? dateVariable.value
    : (props.withTime ? nowServerDateTime() : nowServerDate()),
  set: (value: string) => {
    dateVariable.value = value;
  }
});

const showDate = ref(false);
const showTime = ref(false);
</script>
