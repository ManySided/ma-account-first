<template>
  <q-page>
    <div class="q-pa-md">
      <div class="row q-col-gutter-md">
        <div class="col-md-3 col-12">
          <q-card flat bordered>
            <q-card-section class="q-pb-xs">
              <div class="text-overline">Параметры отчёта</div>
            </q-card-section>
            <q-card-section class="q-pt-none">
              <div class="column q-gutter-y-md">
                <date-field v-model:date-variable="periodBegin" field-name="Период с" can-change/>
                <date-field v-model:date-variable="periodEnd" field-name="Период по" can-change/>
                <q-select
                  outlined
                  v-model="discreteness"
                  :options="reportDiscretenessOptions"
                  emit-value
                  map-options
                  label="Дискретность"
                  hide-bottom-space
                  :error="!discreteness"
                  error-message="Поле «Дискретность» должно быть заполнено"
                />
                <q-select
                  outlined
                  v-model="ticketDirection"
                  :options="reportDirectionOptions"
                  emit-value
                  map-options
                  clearable
                  label="Направление операций"
                />
                <div class="app-report-category-field">
                  <q-input
                    outlined
                    readonly
                    label="Категории"
                    :model-value="selectedCategoriesLabel"
                    placeholder="Все категории"
                    hide-bottom-space
                    @click="openCategoryDialog"
                  >
                    <template v-slot:append>
                      <q-icon
                        name="format_list_bulleted"
                        class="cursor-pointer"
                        @click.stop="openCategoryDialog"
                      />
                    </template>
                  </q-input>
                  <q-tooltip v-if="selectedCategoryNames.length" max-width="320px">
                    <div class="column q-gutter-y-xs">
                      <div v-for="categoryName in selectedCategoryNames" :key="categoryName">
                        {{ categoryName }}
                      </div>
                    </div>
                  </q-tooltip>
                </div>
                <q-select
                  outlined
                  v-model="selectedTagIds"
                  :options="storeTags.getTags"
                  option-value="id"
                  option-label="name"
                  emit-value
                  map-options
                  multiple
                  use-chips
                  clearable
                  label="Теги"
                />
                <q-btn
                  color="primary"
                  label="Сформировать"
                  :loading="storeReport.isLoading"
                  @click="buildReport"
                />
              </div>
            </q-card-section>
          </q-card>
        </div>

        <div class="col-md col-12">
          <q-card flat bordered>
            <q-card-section class="q-pb-xs">
              <div class="row items-center no-wrap">
                <div class="col text-overline">Отчёт</div>
                <div v-if="report" class="col-auto text-caption text-app-muted">
                  {{ reportSubtitle }}
                </div>
              </div>
            </q-card-section>
            <q-card-section>
              <empty-state
                v-if="!report"
                icon="summarize"
                text="Заполните параметры и нажмите «Сформировать»"
              />
              <empty-state
                v-else-if="!report.rows.length"
                icon="summarize"
                text="Операции за выбранный период не найдены"
              />
              <div v-else class="app-report-table-wrap">
                <q-markup-table flat bordered wrap-cells>
                  <thead>
                    <tr>
                      <th class="text-left">Категория</th>
                      <th
                        v-for="period in report.cellTotals"
                        :key="period.order"
                        class="text-right"
                      >
                        {{ reportPeriodLabel(period) }}
                      </th>
                      <th class="text-right">Итого</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-for="(row, rowIndex) in report.rows" :key="rowIndex">
                      <td>
                        <div class="text-weight-medium">
                          {{ row.rowTitle.category?.name ?? 'Без категории' }}
                        </div>
                        <div v-if="subCategoryNames(row)" class="text-caption text-app-muted">
                          {{ subCategoryNames(row) }}
                        </div>
                      </td>
                      <td
                        v-for="cell in row.cells"
                        :key="cell.cellOrder"
                        class="text-right app-operation-sum"
                      >
                        {{ formatSum(cell.totalSum) }}
                        <q-tooltip v-if="cell.sums?.length" max-width="320px">
                          <div class="column q-gutter-y-xs">
                            <div v-for="sum in cell.sums" :key="sum.id ?? sum.name">
                              {{ sum.name }}: {{ formatSum(sum.sum) }}
                            </div>
                          </div>
                        </q-tooltip>
                      </td>
                      <td class="text-right text-weight-medium app-operation-sum">
                        {{ formatSum(row.rowTotal) }}
                      </td>
                    </tr>
                  </tbody>
                  <tfoot>
                    <tr>
                      <td class="text-weight-bold">Итого</td>
                      <td
                        v-for="period in report.cellTotals"
                        :key="period.order"
                        class="text-right text-weight-bold app-operation-sum"
                      >
                        {{ formatSum(period.totalAmount) }}
                      </td>
                      <td class="text-right text-weight-bold app-operation-sum">
                        {{ formatSum(reportTotal) }}
                      </td>
                    </tr>
                  </tfoot>
                </q-markup-table>
              </div>
            </q-card-section>
          </q-card>
        </div>
      </div>
    </div>

    <q-dialog v-model="showCategoryDialog">
      <q-card class="app-dialog-card app-dialog-card--wide">
        <dialog-header title="Выбор категорий"/>
        <q-card-section class="column q-gutter-y-md">
          <q-input outlined v-model="categoryFilter" label="Фильтр" clearable>
            <template v-slot:append>
              <q-icon name="search"/>
            </template>
          </q-input>
        </q-card-section>
        <q-card-section>
          <q-scroll-area class="app-dialog-scroll">
            <q-tree
              :nodes="storeCategory.getTreeCategory"
              node-key="id"
              label-key="name"
              children-key="subCategories"
              v-model:ticked="tempTickedCategoryIds"
              tick-strategy="strict"
              default-expand-all
              :filter="categoryFilter"
            />
          </q-scroll-area>
        </q-card-section>
        <form-actions confirm-label="Готово" @confirm="applyCategorySelection"/>
      </q-card>
    </q-dialog>
  </q-page>
</template>

<script setup lang="ts">
import {computed, ref} from 'vue';
import DateField from 'components/utils/DateField.vue';
import DialogHeader from 'components/common/DialogHeader.vue';
import FormActions from 'components/common/FormActions.vue';
import EmptyState from 'components/common/EmptyState.vue';
import {useCategoryStore} from 'stores/categoryStore';
import {useStuffStore} from 'stores/stuffStore';
import {useTagStore} from 'stores/tagsStore';
import {useReportStore} from 'stores/reportStore';
import {formatSum, notifyValidationError} from 'src/common/formatters';
import {toServerDate, toViewDate} from 'src/common/dateUtils';
import {Category} from 'src/model/dto/TicketDto';
import {
  ReportCellTotal,
  ReportDiscreteness,
  ReportRequest,
  ReportRow,
  ReportTicketDirection,
  reportDirectionOptions,
  reportDiscretenessOptions
} from 'src/model/dto/ReportDto';

defineOptions({name: 'ReportPage'});

const storeStuff = useStuffStore();
const storeCategory = useCategoryStore();
const storeTags = useTagStore();
const storeReport = useReportStore();

storeStuff.actionUpdateTitlePage('Отчёты');
// Отчёт принадлежит счёту: при повторном входе или смене счёта старые данные не показываем.
storeReport.actionClearReport();

const accountId = storeStuff.getAccountId;
if (accountId) {
  storeCategory.loadTreeCategory(accountId);
  storeTags.actionLoadTags(accountId);
}

const periodBegin = ref(toServerDate(storeStuff.getTicketsFilterPeriodFrom));
const periodEnd = ref(toServerDate(storeStuff.getTicketsFilterPeriodTo));
const discreteness = ref<ReportDiscreteness>('MONTH');
const ticketDirection = ref<ReportTicketDirection | null>(null);
const selectedTagIds = ref<number[]>([]);

const tickedCategoryIds = ref<number[]>([]);
const tempTickedCategoryIds = ref<number[]>([]);
const showCategoryDialog = ref(false);
const categoryFilter = ref('');

const report = computed(() => storeReport.getReport);

// Дерево категорий уже содержит все доступные узлы — отдельный запрос справочника не нужен.
const categoryNameMap = computed(() => {
  const map = new Map<number, string>();
  const collect = (items: Category[]): void => {
    items.forEach((item) => {
      if (item.id)
        map.set(item.id, item.name);
      if (item.subCategories?.length)
        collect(item.subCategories);
    });
  };
  collect(storeCategory.getTreeCategory);
  return map;
});

const selectedCategoryNames = computed(() =>
  tickedCategoryIds.value
    .map((id) => categoryNameMap.value.get(Number(id)))
    .filter((name): name is string => Boolean(name))
);
const selectedCategoriesLabel = computed(() => selectedCategoryNames.value.join(', '));

const reportTotal = computed(() =>
  (report.value?.cellTotals ?? [])
    .reduce((total, period) => total + Number(period.totalAmount ?? 0), 0)
);

const discretenessLabels: Record<ReportDiscreteness, string> = {
  DAY: 'по дням',
  WEEK: 'по неделям',
  MONTH: 'по месяцам',
  YEAR: 'по годам'
};

const reportSubtitle = computed(() => {
  if (!report.value)
    return '';
  return `${toViewDate(report.value.request.periodBegin)} — `
    + `${toViewDate(report.value.request.periodEnd)} · `
    + `${discretenessLabels[report.value.request.discreteness]}`;
});

const reportPeriodLabel = (period: ReportCellTotal): string => {
  if (period.start === period.end)
    return toViewDate(period.start);
  return `${toViewDate(period.start)} — ${toViewDate(period.end)}`;
};

const subCategoryNames = (row: ReportRow): string =>
  (row.rowTitle.subCategories ?? []).map((item) => item.name).join(', ');

const openCategoryDialog = () => {
  tempTickedCategoryIds.value = [...tickedCategoryIds.value];
  showCategoryDialog.value = true;
};

const applyCategorySelection = () => {
  tickedCategoryIds.value = [...tempTickedCategoryIds.value];
  showCategoryDialog.value = false;
};

const buildReport = () => {
  if (!discreteness.value) {
    notifyValidationError('Выберите дискретность отчёта');
    return;
  }
  if (!periodBegin.value || !periodEnd.value) {
    notifyValidationError('Заполните период отчёта');
    return;
  }
  if (periodBegin.value > periodEnd.value) {
    notifyValidationError('Начало периода не может быть позже окончания');
    return;
  }

  const currentAccountId = storeStuff.getAccountId;
  if (!currentAccountId) {
    notifyValidationError('Не выбран счёт');
    return;
  }

  const request: ReportRequest = {
    accountId: currentAccountId,
    discreteness: discreteness.value,
    ticketDirection: ticketDirection.value,
    periodBegin: periodBegin.value,
    periodEnd: periodEnd.value
  };
  if (tickedCategoryIds.value.length)
    request.categoryIds = [...tickedCategoryIds.value];
  if (selectedTagIds.value.length)
    request.tagIds = [...selectedTagIds.value];

  storeReport.actionBuildReport(request);
};
</script>
