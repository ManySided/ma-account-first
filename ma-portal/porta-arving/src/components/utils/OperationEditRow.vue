<template>
  <div class="q-gutter-y-md">
  <div class="row">
    <div class="col-7 q-pr-xs">
      <q-input
        outlined
        label="Название"
        v-model="operationVariable.name"
        hide-bottom-space
        :error="!isValidName"
        error-message="Поле «Название операции» должно быть заполнено"
        @keydown.enter.prevent="searchAndShowVariants"
      >
        <template v-slot:append>
          <q-icon name="chat_bubble_outline" class="cursor-pointer" @click="changeShowComment">
            <q-tooltip>Комментарий</q-tooltip>
          </q-icon>
        </template>
      </q-input>
    </div>

    <div class="col-3 q-px-xs">
      <category-tree-modal v-model:categoryVariable="operationVariable.category" :account-id="accountId"/>
    </div>
    <div class="col-2 q-pl-xs">
      <q-input
        outlined
        label="Сумма"
        :model-value="sumText"
        @update:model-value="onSumInput"
        @blur="onSumBlur"
        inputmode="decimal"
        input-class="text-right"
        hide-bottom-space
        :error="!isValidSum"
        error-message="Поле «Сумма операции» должно быть заполнено"
      />
    </div>
  </div>
  <div class="row" v-if="showComment">
    <div class="col-12">
      <q-input outlined label="Комментарий" autogrow v-model="operationVariable.comment"/>
    </div>
  </div>

  <div class="row items-center q-gutter-x-sm">
    <q-btn flat color="primary" label="Добавить тег" size="sm">
      <q-popup-proxy>
        <div class="q-pa-md app-tag-popup">
          <q-list>
            <q-item>
              <q-item-section>
                <q-input v-model="tagName" label="Название тега" @keydown.enter.prevent="addTag"/>
              </q-item-section>
              <q-item-section avatar>
                <q-icon color="primary" name="add" class="cursor-pointer" @click="addTag"/>
              </q-item-section>
            </q-item>
            <q-item
              v-for="item in filteredTags"
              :key="item.name"
              clickable
              @click="addTagByItem(item)"
            >
              <q-item-section>#{{ item.name }}</q-item-section>
            </q-item>
          </q-list>
        </div>
      </q-popup-proxy>
    </q-btn>
    <q-chip
      v-for="itemTag in operationVariable.tags"
      :key="itemTag.name"
      dense
      clickable
      color="primary"
      text-color="white"
      icon-right="close"
      @click="removeTag(itemTag)"
    >
      {{ itemTag.name }}
    </q-chip>
  </div>
  </div>

  <q-dialog v-model="showSearchLikedGroups" @hide="operationStore.actionClearLikedGroups()">
    <q-list separator class="bg-white text-dark shadow-2 app-menu-min">
      <q-item
        clickable
        v-for="(itemOperation, indexOperation) in operationStore.getLikedGroups"
        :key="indexOperation"
        @click="getOperationByName(itemOperation)"
      >
        <q-item-section>{{ itemOperation }}</q-item-section>
      </q-item>
    </q-list>
  </q-dialog>
</template>

<script setup lang="ts">
import {computed, ref, watch} from 'vue';
import CategoryTreeModal from 'components/utils/CategoryTreeModal.vue';
import {useOperationStore} from 'stores/operationStore';
import {Operation, OperationTag} from 'src/model/dto/TicketDto';
import {useTagStore} from 'stores/tagsStore';
import {formatMoneyInput, normalizeMoneyInput, parseMoney} from 'src/common/formatters';

defineOptions({name: 'OperationEditRow'});
const props = defineProps<{accountId: number}>();
const emit = defineEmits(['changeSum']);
const operationVariable = defineModel<Operation>('operationVariable', {
  default: () => ({sum: 0, name: '', isActive: true})
});

const operationStore = useOperationStore();
const tagStore = useTagStore();

const showComment = ref(false);
const showSearchLikedGroups = ref(false);
const tagName = ref('');

// Сумма вводится текстом: "1.234,56" и "1234.56" дают одно и то же число.
const sumText = ref(formatMoneyInput(operationVariable.value.sum));
watch(() => operationVariable.value.sum, (value) => {
  if (parseMoney(sumText.value) !== Number(value))
    sumText.value = formatMoneyInput(value);
});
const onSumInput = (value: string | number | null) => {
  const raw = String(value ?? '');
  sumText.value = normalizeMoneyInput(raw);
  operationVariable.value.sum = parseMoney(raw) ?? 0;
  emit('changeSum');
};
const onSumBlur = () => {
  sumText.value = formatMoneyInput(operationVariable.value.sum);
};

const changeShowComment = () => {
  showComment.value = !showComment.value;
};
const getOperationByName = (selectedName: string) => {
  if (operationVariable.value)
    operationStore.actionFindLastOperationByNameAndFill(selectedName, props.accountId, operationVariable.value);
  showSearchLikedGroups.value = false;
};
const searchAndShowVariants = () => {
  operationStore.actionFindLikedGroups(operationVariable.value.name, props.accountId);
  showSearchLikedGroups.value = true;
};

// Временные теги идут первыми, затем загруженные; дубликаты по имени не попадают в список.
const filteredTags = computed<OperationTag[]>(() => {
  const all = [...tagStore.getTempTags, ...tagStore.getTags];
  const unique = new Map<string, OperationTag>();
  all.forEach((tag) => {
    if (tag.name.includes(tagName.value.trim()))
      unique.set(tag.name, tag);
  });
  return [...unique.values()];
});

const addTag = () => {
  const name = tagName.value.trim();
  if (!name)
    return;
  addTagByItem({name});
};
const addTagByItem = (tag: OperationTag) => {
  if (!operationVariable.value.tags)
    operationVariable.value.tags = [];
  if (!operationVariable.value.tags.some((item) => item.name === tag.name))
    operationVariable.value.tags.push(tag);
  tagName.value = '';
  if (!tag.id)
    tagStore.actionAddTempTag(tag);
};
const removeTag = (tag: OperationTag) => {
  const tagIndex = operationVariable.value.tags?.indexOf(tag);
  if (tagIndex !== undefined && tagIndex >= 0)
    operationVariable.value.tags?.splice(tagIndex, 1);
};

const isValidName = computed(() => Boolean(operationVariable.value?.name?.length));
const isValidSum = computed(() => Number(operationVariable.value?.sum) > 0);
</script>
