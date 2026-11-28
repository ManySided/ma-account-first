<template>
  <q-input
    outlined
    label="Категория"
    v-model="categoryVariable.name"
    readonly
    :error="!isValidCategory"
    hide-bottom-space
    error-message="Поле «Категория операции» должно быть заполнено"
    @keydown.enter.prevent="showSelectCategoryView"
  >
    <template v-slot:append>
      <q-icon name="format_list_bulleted" class="cursor-pointer" @click="showSelectCategoryView"/>
    </template>
  </q-input>

  <q-dialog v-model="showSelectCategory">
    <q-card class="app-dialog-card app-dialog-card--wide">
      <dialog-header title="Выбор категории"/>
      <q-card-section class="column q-gutter-y-md">
        <q-input ref="filterRef" outlined v-model="filterRow" label="Фильтр" clearable>
          <template v-slot:append>
            <q-icon name="search"/>
          </template>
        </q-input>
        <q-checkbox
          v-model="useRelevantCategory"
          label="Показывать релевантные категории"
          @update:model-value="changeRelevantFlag"
        />
      </q-card-section>
      <q-card-section>
        <q-scroll-area class="app-dialog-scroll">
          <q-tree
            :nodes="categoryStore.getTreeCategoryRelevant"
            node-key="id"
            label-key="name"
            children-key="subCategories"
            v-model:selected="selected"
            default-expand-all
            :filter="filterRow"
            @click="setCategory"
          />
        </q-scroll-area>
      </q-card-section>
    </q-card>
  </q-dialog>
</template>

<script setup lang="ts">
import {useCategoryStore} from 'stores/categoryStore';
import {Category} from 'src/model/dto/TicketDto';
import {computed, ref} from 'vue';
import DialogHeader from 'components/common/DialogHeader.vue';

defineOptions({name: 'CategoryTreeModal'});
const props = defineProps<{accountId: number}>();
const categoryVariable = defineModel<Category>('categoryVariable', {default: () => ({name: ''})});

const filterRow = ref('');
const filterRef = ref<{focus: () => void} | null>(null);
const selected = ref<number | null>(null);
const useRelevantCategory = ref(true);
const showSelectCategory = ref(false);

const categoryStore = useCategoryStore();

// Стор кэширует категории по счёту и признаку релевантности: N строк операций — не N запросов.
if (props.accountId) {
  categoryStore.actionLoadTreeCategoryRelevant(props.accountId, useRelevantCategory.value);
  categoryStore.loadCategories(props.accountId);
}

const changeRelevantFlag = () => {
  categoryStore.actionLoadTreeCategoryRelevant(props.accountId, useRelevantCategory.value);
};

const setCategory = () => {
  if (selected.value) {
    const selectedCategory = categoryStore.getCategoryMap.get(selected.value);
    if (selectedCategory)
      categoryVariable.value = {...selectedCategory};
  }
  showSelectCategory.value = false;
};

const showSelectCategoryView = () => {
  showSelectCategory.value = true;
  // Фокус после отрисовки диалога.
  void Promise.resolve().then(() => filterRef.value?.focus());
};

const isValidCategory = computed(() => Boolean(categoryVariable.value?.id));
</script>
