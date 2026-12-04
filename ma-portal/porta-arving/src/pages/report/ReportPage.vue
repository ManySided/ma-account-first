<template>
  <q-page>
    <div class="q-pa-md">
      <div class="row q-col-gutter-md">
        <div class="col-md-3 col-12">
          <q-card flat bordered class="app-report-params">
            <q-card-section class="q-pb-xs">
              <div class="row items-center no-wrap">
                <div class="col text-overline">Параметры отчёта</div>
                <q-btn
                  flat
                  dense
                  round
                  size="sm"
                  :icon="paramsCollapsed ? 'unfold_more' : 'unfold_less'"
                  @click="paramsCollapsed = !paramsCollapsed"
                >
                  <q-tooltip>{{ paramsCollapsed ? 'Развернуть параметры' : 'Свернуть параметры' }}</q-tooltip>
                </q-btn>
              </div>
              <div v-if="paramsCollapsed" class="text-caption text-app-muted q-mt-xs">
                {{ paramsSummary }}
              </div>
            </q-card-section>
            <q-slide-transition>
              <q-card-section v-show="!paramsCollapsed" class="q-pt-none">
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
            </q-slide-transition>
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
                v-else-if="!displayRows.length"
                icon="summarize"
                text="Операции за выбранный период не найдены"
              />
              <template v-else>
                <div class="app-report-table-wrap">
                  <q-markup-table flat bordered wrap-cells class="app-report-table">
                    <thead>
                      <tr>
                        <th class="text-left app-report-col-category">Категория</th>
                        <th class="text-left app-report-col-category">Подкатегория</th>
                        <th
                          v-for="period in report.cellTotals"
                          :key="period.order"
                          class="text-right app-report-col-period"
                        >
                          <span class="app-report-col-title">{{ periodColumnTitle(period) }}</span>
                          <q-tooltip>{{ reportPeriodLabel(period) }}</q-tooltip>
                        </th>
                        <th class="text-right app-report-col-total">Итого</th>
                      </tr>
                    </thead>
                    <tbody>
                      <tr v-for="row in displayRows" :key="row.key" :class="rowCssClass(row)">
                        <template v-if="row.isStandalone">
                          <td colspan="2" class="app-report-category-cell">
                            <span class="text-weight-medium">{{ row.categoryName }}</span>
                          </td>
                        </template>
                        <template v-else>
                          <td
                            v-if="row.rootLabel"
                            :rowspan="row.rootRowSpan"
                            class="app-report-category-cell app-report-category-cell--root"
                          >
                            <span class="text-weight-medium">{{ row.rootLabel }}</span>
                          </td>
                          <td class="app-report-subcategory-cell">
                            <span :class="row.isRootRow ? 'text-caption text-app-muted' : ''">
                              {{ row.categoryLabel }}
                            </span>
                          </td>
                        </template>
                        <td
                          v-for="cell in row.cells"
                          :key="cell.order"
                          class="text-right app-operation-sum app-report-col-period"
                          :class="cellCssClass(row, cell)"
                        >
                          <div class="app-report-sum-cell">
                            <q-btn
                              v-if="cell.tags.length"
                              flat
                              dense
                              round
                              size="xs"
                              icon="local_offer"
                              class="app-report-tag-btn"
                              @click.stop="openTagBreakdown(row, cell)"
                            >
                              <q-tooltip>Показать суммы по тегам</q-tooltip>
                            </q-btn>
                            <q-icon
                              v-if="trendOf(row, cell)"
                              :name="trendIcon(trendOf(row, cell))"
                              size="16px"
                              class="app-report-trend"
                              :class="trendClass(trendOf(row, cell))"
                            >
                              <q-tooltip>{{ trendTooltip(row, trendOf(row, cell)) }}</q-tooltip>
                            </q-icon>
                            <button
                              type="button"
                              class="app-report-sum-link"
                              @click="openOperations(row, cell)"
                            >
                              {{ formatSum(cell.sum) }}
                            </button>
                          </div>
                        </td>
                        <td class="text-right text-weight-medium app-operation-sum app-report-col-total">
                          <div class="app-report-sum-cell">
                            <q-btn
                              v-if="row.totalTags.length"
                              flat
                              dense
                              round
                              size="xs"
                              icon="local_offer"
                              class="app-report-tag-btn"
                              @click.stop="openTotalTagBreakdown(row)"
                            >
                              <q-tooltip>Показать суммы по тегам за весь период</q-tooltip>
                            </q-btn>
                            <button
                              v-if="!mixedDirections"
                              type="button"
                              class="app-report-sum-link"
                              @click="openTotalOperations(row)"
                            >
                              {{ formatSum(row.total) }}
                            </button>
                            <div v-else class="column items-end app-report-total-split">
                              <button
                                type="button"
                                class="app-report-sum-link app-report-sum-link--income"
                                @click="openTotalOperations(row, 'INCOME')"
                              >
                                {{ formatSum(row.income) }}
                              </button>
                              <button
                                type="button"
                                class="app-report-sum-link app-report-sum-link--expense"
                                @click="openTotalOperations(row, 'EXPENDITURE')"
                              >
                                {{ formatSum(row.expense) }}
                              </button>
                            </div>
                          </div>
                        </td>
                      </tr>
                    </tbody>
                    <tfoot>
                      <template v-if="mixedDirections">
                        <tr class="app-report-footer-row app-report-footer-row--income">
                          <td colspan="2" class="text-weight-bold">Доходы</td>
                          <td
                            v-for="period in report.cellTotals"
                            :key="period.order"
                            class="text-right text-weight-bold app-operation-sum app-report-col-period"
                          >
                            {{ formatSum(period.incomeAmount ?? 0) }}
                          </td>
                          <td class="text-right text-weight-bold app-operation-sum app-report-col-total">
                            {{ formatSum(reportIncomeTotal) }}
                          </td>
                        </tr>
                        <tr class="app-report-footer-row app-report-footer-row--expense">
                          <td colspan="2" class="text-weight-bold">Расходы</td>
                          <td
                            v-for="period in report.cellTotals"
                            :key="period.order"
                            class="text-right text-weight-bold app-operation-sum app-report-col-period"
                          >
                            {{ formatSum(period.expenseAmount ?? 0) }}
                          </td>
                          <td class="text-right text-weight-bold app-operation-sum app-report-col-total">
                            {{ formatSum(reportExpenseTotal) }}
                          </td>
                        </tr>
                      </template>
                      <tr v-else class="app-report-footer-row">
                        <td colspan="2" class="text-weight-bold">Итого</td>
                        <td
                          v-for="period in report.cellTotals"
                          :key="period.order"
                          class="text-right text-weight-bold app-operation-sum app-report-col-period"
                        >
                          {{ formatSum(period.totalAmount) }}
                        </td>
                        <td class="text-right text-weight-bold app-operation-sum app-report-col-total">
                          {{ formatSum(reportTotal) }}
                        </td>
                      </tr>
                    </tfoot>
                  </q-markup-table>
                </div>

                <div class="app-report-legend q-mt-sm text-caption text-app-muted">
                  <span class="app-report-legend-item">
                    <q-icon name="trending_up" size="14px" class="app-report-trend--max"/>
                    максимум
                  </span>
                  <span class="app-report-legend-item">
                    <q-icon name="trending_down" size="14px" class="app-report-trend--min"/>
                    минимум
                  </span>
                  <span class="app-report-legend-item">
                    <q-icon name="drag_handle" size="14px" class="app-report-trend--avg"/>
                    близко к среднему
                  </span>
                  <span v-if="mixedDirections" class="app-report-legend-item">
                    <span class="app-report-amount--income">зелёная сумма</span>
                    только доход
                  </span>
                </div>

                <div v-if="chartPeriods.length" class="app-report-chart q-mt-md">
                  <div class="row items-center justify-between q-mb-xs">
                    <div class="text-subtitle2">Итоги по периодам</div>
                    <div class="app-report-chart-legend text-caption">
                      <span class="app-report-legend-item">
                        <span class="app-report-chart-swatch app-report-chart-swatch--income"/>
                        доход
                      </span>
                      <span class="app-report-legend-item">
                        <span class="app-report-chart-swatch app-report-chart-swatch--expense"/>
                        расход
                      </span>
                    </div>
                  </div>
                  <div class="app-report-chart-scroll">
                    <div class="app-report-chart-plot">
                      <div
                        v-for="period in chartPeriods"
                        :key="period.order"
                        class="app-report-chart-col"
                      >
                        <div class="app-report-chart-bars">
                          <div
                            class="app-report-chart-bar app-report-chart-bar--income"
                            :style="{height: barHeight(period.income)}"
                          >
                            <q-tooltip>
                              {{ period.fullLabel }}: доход {{ formatSum(period.income) }}
                            </q-tooltip>
                          </div>
                          <div
                            class="app-report-chart-bar app-report-chart-bar--expense"
                            :style="{height: barHeight(period.expense)}"
                          >
                            <q-tooltip>
                              {{ period.fullLabel }}: расход {{ formatSum(period.expense) }}
                            </q-tooltip>
                          </div>
                        </div>
                        <div class="app-report-chart-label">{{ period.label }}</div>
                      </div>
                    </div>
                  </div>
                </div>
              </template>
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

    <q-dialog v-model="showTagDialog">
      <q-card class="app-dialog-card">
        <dialog-header title="Суммы по тегам"/>
        <q-card-section class="q-pb-none">
          <div class="text-subtitle2">{{ tagDialogTitle }}</div>
          <div class="text-caption text-app-muted">{{ tagDialogSubtitle }}</div>
        </q-card-section>
        <q-card-section>
          <div class="column q-gutter-y-sm">
            <div
              v-for="tag in tagDialogTags"
              :key="tag.id ?? tag.name"
              class="row items-center"
            >
              <div class="col">{{ tag.name }}</div>
              <div class="col-auto app-operation-sum">{{ formatSum(tag.sum) }}</div>
            </div>
          </div>
          <div class="text-caption text-app-muted q-mt-md">
            Суммы по тегам могут пересекаться, если у операции несколько тегов.
          </div>
        </q-card-section>
        <q-card-actions align="right">
          <q-btn flat color="primary" label="Закрыть" v-close-popup/>
        </q-card-actions>
      </q-card>
    </q-dialog>

    <q-dialog v-model="showOperationsDialog">
      <q-card class="app-dialog-card app-dialog-card--report-operations">
        <dialog-header title="Операции по сумме"/>
        <q-card-section class="q-pb-none">
          <div class="app-report-criteria">
            <div><span class="text-app-muted">Категория:</span> {{ operationsCategory }}</div>
            <div><span class="text-app-muted">Период:</span> {{ operationsPeriod }}</div>
            <div><span class="text-app-muted">Направление:</span> {{ operationsDirection }}</div>
            <div><span class="text-app-muted">Теги:</span> {{ operationsTags }}</div>
          </div>
        </q-card-section>
        <q-card-section>
          <div v-if="operationsLoading" class="row justify-center q-pa-lg">
            <q-spinner color="primary" size="32px"/>
          </div>
          <empty-state
            v-else-if="!operations?.operations.length"
            icon="receipt_long"
            text="Операции не найдены"
          />
          <div v-else class="app-report-table-wrap">
            <q-markup-table flat bordered wrap-cells>
              <thead>
                <tr>
                  <th class="text-left">Дата</th>
                  <th class="text-left">Название</th>
                  <th class="text-left">Категория</th>
                  <th class="text-right">Сумма</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="operation in operations.operations"
                  :key="operation.id ?? `${operation.date}-${operation.name}`"
                >
                  <td class="text-no-wrap">{{ toViewDate(operation.date) }}</td>
                  <td>
                    <div>{{ operation.name }}</div>
                    <div v-if="operation.comment" class="text-caption text-app-muted">
                      {{ operation.comment }}
                    </div>
                  </td>
                  <td>
                    <div>{{ operation.categoryName || 'Без категории' }}</div>
                    <div v-if="operation.tags?.length" class="app-operation-tags q-mt-xs">
                      <q-chip
                        v-for="tag in operation.tags"
                        :key="tag.id ?? tag.name"
                        dense
                        size="sm"
                        :style="tag.color ? `background: ${tag.color}` : undefined"
                      >
                        {{ tag.name }}
                      </q-chip>
                    </div>
                  </td>
                  <td
                    class="text-right app-operation-sum"
                    :class="operationDirectionClass(operation.ticketDirection)"
                  >
                    {{ formatSum(operation.sum) }}
                  </td>
                </tr>
              </tbody>
              <tfoot>
                <template v-if="operationsMixedDirections">
                  <tr class="app-report-footer-row app-report-footer-row--income">
                    <td colspan="3" class="text-weight-bold">Доходы</td>
                    <td class="text-right text-weight-bold app-operation-sum">
                      {{ formatSum(operations.incomeSum ?? 0) }}
                    </td>
                  </tr>
                  <tr class="app-report-footer-row app-report-footer-row--expense">
                    <td colspan="3" class="text-weight-bold">Расходы</td>
                    <td class="text-right text-weight-bold app-operation-sum">
                      {{ formatSum(operations.expenseSum ?? 0) }}
                    </td>
                  </tr>
                </template>
                <tr v-else>
                  <td colspan="3" class="text-weight-bold">Итого</td>
                  <td class="text-right text-weight-bold app-operation-sum">
                    {{ formatSum(operations.totalSum) }}
                  </td>
                </tr>
              </tfoot>
            </q-markup-table>
          </div>
        </q-card-section>
        <q-card-actions align="right">
          <q-btn flat color="primary" label="Закрыть" v-close-popup/>
        </q-card-actions>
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
  ReportCell,
  ReportCellSum,
  ReportCellTotal,
  ReportDiscreteness,
  ReportOperationsRequest,
  ReportRequest,
  ReportRow,
  ReportTicketDirection,
  reportDirectionOptions,
  reportDiscretenessOptions
} from 'src/model/dto/ReportDto';

defineOptions({name: 'ReportPage'});

type TrendKind = 'max' | 'min' | 'avg';

interface ReportDisplayCell {
  order: number
  sum: number
  incomeSum: number
  expenseSum: number
  tags: ReportCellSum[]
}

interface ReportDisplayRow {
  key: string
  rootLabel: string | null
  rootRowSpan: number
  categoryName: string
  categoryLabel: string
  categoryId: number | null
  isRootRow: boolean
  isStandalone: boolean
  cells: ReportDisplayCell[]
  total: number
  income: number
  expense: number
  totalTags: ReportCellSum[]
  average: number
  dynamics: Record<number, TrendKind>
}

interface ChartPeriod {
  order: number
  label: string
  fullLabel: string
  income: number
  expense: number
}

const MONTH_NAMES = [
  'Январь', 'Февраль', 'Март', 'Апрель', 'Май', 'Июнь',
  'Июль', 'Август', 'Сентябрь', 'Октябрь', 'Ноябрь', 'Декабрь'
];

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
const paramsCollapsed = ref(false);

const tickedCategoryIds = ref<number[]>([]);
const tempTickedCategoryIds = ref<number[]>([]);
const showCategoryDialog = ref(false);
const categoryFilter = ref('');

const report = computed(() => storeReport.getReport);
const operations = computed(() => storeReport.getOperations);
const operationsLoading = computed(() => storeReport.isOperationsLoading);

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

const tagNameMap = computed(() => {
  const map = new Map<number, string>();
  storeTags.getTags.forEach((tag) => {
    if (tag.id !== undefined && tag.id !== null)
      map.set(Number(tag.id), tag.name);
  });
  return map;
});

const selectedCategoryNames = computed(() =>
  tickedCategoryIds.value
    .map((id) => categoryNameMap.value.get(Number(id)))
    .filter((name): name is string => Boolean(name))
);
const selectedCategoriesLabel = computed(() => selectedCategoryNames.value.join(', '));

const discretenessLabels: Record<ReportDiscreteness, string> = {
  DAY: 'по дням',
  WEEK: 'по неделям',
  MONTH: 'по месяцам',
  YEAR: 'по годам'
};

const directionLabel = (direction?: ReportTicketDirection | null): string =>
  reportDirectionOptions.find((option) => option.value === direction)?.label
  ?? 'Доходы и расходы';

const tagNamesLabel = (tagIds?: number[]): string => {
  if (!tagIds?.length)
    return 'Все теги';
  return tagIds
    .map((id) => tagNameMap.value.get(Number(id)) ?? `#${id}`)
    .join(', ');
};

const paramsSummary = computed(() => {
  const period = `${toViewDate(periodBegin.value)} — ${toViewDate(periodEnd.value)}`;
  const categories = selectedCategoryNames.value.length
    ? selectedCategoryNames.value.join(', ')
    : 'все категории';
  return `${period} · ${discretenessLabels[discreteness.value]} · `
    + `${directionLabel(ticketDirection.value)} · ${categories} · ${tagNamesLabel(selectedTagIds.value)}`;
});

const reportSubtitle = computed(() => {
  if (!report.value)
    return '';
  return `${toViewDate(report.value.request.periodBegin)} — `
    + `${toViewDate(report.value.request.periodEnd)} · `
    + `${discretenessLabels[report.value.request.discreteness]}`;
});

const mixedDirections = computed(() => !report.value?.request.ticketDirection);
const operationsMixedDirections = computed(() => !operations.value?.request.ticketDirection);

const sumBy = (items: Array<{ value?: number }>): number =>
  items.reduce((total, item) => total + Number(item.value ?? 0), 0);

const reportTotal = computed(() =>
  sumBy((report.value?.cellTotals ?? []).map((period) => ({value: period.totalAmount})))
);
const reportIncomeTotal = computed(() =>
  sumBy((report.value?.cellTotals ?? []).map((period) => ({value: period.incomeAmount})))
);
const reportExpenseTotal = computed(() =>
  sumBy((report.value?.cellTotals ?? []).map((period) => ({value: period.expenseAmount})))
);

const reportPeriodLabel = (period: ReportCellTotal): string => {
  if (period.start === period.end)
    return toViewDate(period.start);
  return `${toViewDate(period.start)} — ${toViewDate(period.end)}`;
};

const periodByOrder = (order: number): ReportCellTotal | undefined =>
  report.value?.cellTotals.find((period) => period.order === order);

const periodLabelByOrder = (order: number): string => {
  const period = periodByOrder(order);
  return period ? reportPeriodLabel(period) : '';
};

const multipleYears = computed(() => {
  const years = new Set((report.value?.cellTotals ?? []).map((period) => period.start.slice(0, 4)));
  return years.size > 1;
});

const multipleMonths = computed(() => {
  const months = new Set((report.value?.cellTotals ?? []).map((period) => period.start.slice(0, 7)));
  return months.size > 1;
});

const isoWeekNumber = (dateString: string): number => {
  const parsed = new Date(`${dateString}T00:00:00Z`);
  const target = new Date(Date.UTC(
    parsed.getUTCFullYear(),
    parsed.getUTCMonth(),
    parsed.getUTCDate()
  ));
  const dayNumber = target.getUTCDay() || 7;
  target.setUTCDate(target.getUTCDate() + 4 - dayNumber);
  const yearStart = new Date(Date.UTC(target.getUTCFullYear(), 0, 1));
  return Math.ceil((((target.getTime() - yearStart.getTime()) / 86400000) + 1) / 7);
};

// Короткий заголовок столбца: месяц, номер недели, число месяца или год.
const periodColumnTitle = (period: ReportCellTotal): string => {
  const [yearPart, monthPart, dayPart] = period.start.split('-');
  const year = Number(yearPart);
  const month = Number(monthPart);
  const day = Number(dayPart);
  const reportDiscreteness = report.value?.request.discreteness ?? 'MONTH';

  switch (reportDiscreteness) {
    case 'MONTH': {
      const monthName = MONTH_NAMES[month - 1] ?? period.start;
      return multipleYears.value ? `${monthName} ${year}` : monthName;
    }
    case 'WEEK': {
      const week = `Неделя ${isoWeekNumber(period.start)}`;
      return multipleYears.value ? `${week} ${year}` : week;
    }
    case 'DAY': {
      if (multipleYears.value)
        return `${day}.${month}.${year}`;
      if (multipleMonths.value)
        return `${day}.${month}`;
      return `${day}`;
    }
    case 'YEAR':
      return `${year}`;
    default:
      return toViewDate(period.start);
  }
};

const chartPeriods = computed<ChartPeriod[]>(() =>
  (report.value?.cellTotals ?? []).map((period) => ({
    order: period.order,
    label: periodColumnTitle(period),
    fullLabel: reportPeriodLabel(period),
    income: Number(period.incomeAmount ?? 0),
    expense: Number(period.expenseAmount ?? 0)
  }))
);

const chartMax = computed(() =>
  Math.max(1, ...chartPeriods.value.flatMap((period) => [period.income, period.expense]))
);

const barHeight = (value: number): string =>
  `${Math.max(0, Math.round((Number(value) / chartMax.value) * 100))}%`;

const categoryCell = (cell: ReportCell, categoryId: number | null): ReportDisplayCell => {
  const sumItem = (cell.sums ?? []).find((item) => (item.id ?? null) === categoryId);
  return {
    order: cell.cellOrder,
    sum: Number(sumItem?.sum ?? 0),
    incomeSum: Number(sumItem?.incomeSum ?? 0),
    expenseSum: Number(sumItem?.expenseSum ?? 0),
    tags: sumItem?.tags ?? []
  };
};

const hasNonZero = (cells: ReportDisplayCell[]): boolean =>
  cells.some((cell) => Number(cell.sum) !== 0);

const buildDynamics = (
  cells: ReportDisplayCell[]
): { dynamics: Record<number, TrendKind>; average: number } => {
  const nonzero = cells.filter((cell) => Number(cell.sum) !== 0);
  const dynamics: Record<number, TrendKind> = {};
  if (!nonzero.length)
    return {dynamics, average: 0};

  const values = nonzero.map((cell) => Number(cell.sum));
  const max = Math.max(...values);
  const min = Math.min(...values);
  nonzero.forEach((cell) => {
    if (Number(cell.sum) === max)
      dynamics[cell.order] = 'max';
  });
  if (min !== max) {
    nonzero.forEach((cell) => {
      if (Number(cell.sum) === min)
        dynamics[cell.order] = 'min';
    });
  }

  const average = values.reduce((total, value) => total + value, 0) / values.length;
  if (nonzero.length >= 3) {
    const candidate = nonzero
      .filter((cell) => !dynamics[cell.order])
      .sort((left, right) =>
        Math.abs(Number(left.sum) - average) - Math.abs(Number(right.sum) - average))[0];
    if (candidate)
      dynamics[candidate.order] = 'avg';
  }
  return {dynamics, average};
};

const mergeTagSums = (tags: ReportCellSum[]): ReportCellSum[] => {
  const merged = new Map<string, ReportCellSum>();
  tags.forEach((tag) => {
    const key = tag.id !== undefined && tag.id !== null ? `id:${tag.id}` : `name:${tag.name}`;
    const existing = merged.get(key);
    if (existing)
      existing.sum = Number(existing.sum) + Number(tag.sum);
    else
      merged.set(key, {...tag, sum: Number(tag.sum), tags: []});
  });
  return [...merged.values()]
    .sort((left, right) => left.name.localeCompare(right.name, 'ru'));
};

const makeDisplayRow = (
  params: Omit<ReportDisplayRow, 'total' | 'income' | 'expense' | 'totalTags' | 'average' | 'dynamics'>
): ReportDisplayRow => {
  const {dynamics, average} = buildDynamics(params.cells);
  return {
    ...params,
    total: params.cells.reduce((total, cell) => total + Number(cell.sum), 0),
    income: params.cells.reduce((total, cell) => total + Number(cell.incomeSum), 0),
    expense: params.cells.reduce((total, cell) => total + Number(cell.expenseSum), 0),
    totalTags: mergeTagSums(params.cells.flatMap((cell) => cell.tags)),
    average,
    dynamics
  };
};

// Две колонки категорий: головная категория и подкатегории. Строки с нулями за все периоды скрываются.
const displayRows = computed<ReportDisplayRow[]>(() => {
  const currentReport = report.value;
  if (!currentReport)
    return [];

  const result: ReportDisplayRow[] = [];
  currentReport.rows.forEach((row: ReportRow, rowIndex: number) => {
    const root = row.rowTitle.category;
    const rootId = root?.id ?? null;
    const subCategories = row.rowTitle.subCategories ?? [];
    const rootIncluded = row.rowTitle.rootIncluded === true;
    const cells = [...(row.cells ?? [])].sort((left, right) => left.cellOrder - right.cellOrder);

    if (!rootId) {
      const displayCells = cells.map((cell) => categoryCell(cell, null));
      if (!hasNonZero(displayCells))
        return;
      result.push(makeDisplayRow({
        key: `uncategorized-${rowIndex}`,
        rootLabel: null,
        rootRowSpan: 0,
        categoryName: root?.name ?? 'Без категории',
        categoryLabel: root?.name ?? 'Без категории',
        categoryId: null,
        isRootRow: true,
        isStandalone: true,
        cells: displayCells
      }));
      return;
    }

    // Головная категория не выбрана: каждая подкатегория выводится в первой колонке отдельной строкой.
    if (!rootIncluded) {
      subCategories.forEach((subCategory, subIndex) => {
        const displayCells = cells.map((cell) => categoryCell(cell, subCategory.id ?? null));
        if (!hasNonZero(displayCells))
          return;
        result.push(makeDisplayRow({
          key: `standalone-${rootId}-${subCategory.id ?? subIndex}`,
          rootLabel: null,
          rootRowSpan: 0,
          categoryName: subCategory.name,
          categoryLabel: subCategory.name,
          categoryId: subCategory.id ?? null,
          isRootRow: true,
          isStandalone: true,
          cells: displayCells
        }));
      });
      return;
    }

    const rootCells = cells.map((cell) => categoryCell(cell, rootId));
    const rootVisible = hasNonZero(rootCells);
    const visibleSubCategories = subCategories
      .map((subCategory) => ({
        subCategory,
        cells: cells.map((cell) => categoryCell(cell, subCategory.id ?? null))
      }))
      .filter((item) => hasNonZero(item.cells));
    if (!rootVisible && !visibleSubCategories.length)
      return;

    // Категория без подкатегорий — объединяем две колонки категорий.
    if (!subCategories.length) {
      result.push(makeDisplayRow({
        key: `root-${rootId}`,
        rootLabel: root.name,
        rootRowSpan: 1,
        categoryName: root.name,
        categoryLabel: root.name,
        categoryId: rootId,
        isRootRow: true,
        isStandalone: true,
        cells: rootCells
      }));
      return;
    }

    const rowSpan = (rootVisible ? 1 : 0) + visibleSubCategories.length;
    let rootLabelRendered = false;
    if (rootVisible) {
      result.push(makeDisplayRow({
        key: `root-own-${rootId}`,
        rootLabel: root.name,
        rootRowSpan: rowSpan,
        categoryName: root.name,
        categoryLabel: 'собственные операции',
        categoryId: rootId,
        isRootRow: true,
        isStandalone: false,
        cells: rootCells
      }));
      rootLabelRendered = true;
    }

    visibleSubCategories.forEach(({subCategory, cells: subCells}) => {
      result.push(makeDisplayRow({
        key: `sub-${subCategory.id ?? subCategory.name}-${rowIndex}`,
        rootLabel: rootLabelRendered ? null : root.name,
        rootRowSpan: rootLabelRendered ? 0 : rowSpan,
        categoryName: subCategory.name,
        categoryLabel: subCategory.name,
        categoryId: subCategory.id ?? null,
        isRootRow: false,
        isStandalone: false,
        cells: subCells
      }));
      rootLabelRendered = true;
    });
  });
  return result;
});

const rowCssClass = (row: ReportDisplayRow): string => {
  if (row.isStandalone)
    return 'app-report-row app-report-row--single';
  return row.isRootRow
    ? 'app-report-row app-report-row--root'
    : 'app-report-row app-report-row--sub';
};

const trendOf = (row: ReportDisplayRow, cell: ReportDisplayCell): TrendKind | undefined =>
  row.dynamics[cell.order];

const trendIcon = (kind?: TrendKind): string => {
  if (kind === 'max')
    return 'trending_up';
  if (kind === 'min')
    return 'trending_down';
  return 'drag_handle';
};

const trendClass = (kind?: TrendKind): string =>
  kind ? `app-report-trend--${kind}` : '';

const trendCellClass = (row: ReportDisplayRow, cell: ReportDisplayCell): string => {
  const kind = trendOf(row, cell);
  return kind ? `app-report-cell--${kind}` : '';
};

const directionCellClass = (cell: ReportDisplayCell): string => {
  if (cell.incomeSum > 0 && cell.expenseSum === 0)
    return 'app-report-cell--income-only';
  if (cell.expenseSum > 0 && cell.incomeSum === 0)
    return 'app-report-cell--expense-only';
  return '';
};

const cellCssClass = (row: ReportDisplayRow, cell: ReportDisplayCell): string =>
  [trendCellClass(row, cell), directionCellClass(cell)].filter(Boolean).join(' ');

const trendTooltip = (row: ReportDisplayRow, kind?: TrendKind): string => {
  if (kind === 'max')
    return 'Максимум за период';
  if (kind === 'min')
    return 'Минимум за период';
  return `Близко к среднему (${formatSum(row.average)})`;
};

const operationDirectionClass = (direction?: ReportTicketDirection | null): string => {
  if (direction === 'INCOME')
    return 'app-report-amount--income';
  if (direction === 'EXPENDITURE')
    return 'app-report-amount--expense';
  return '';
};

const showTagDialog = ref(false);
const tagDialogTitle = ref('');
const tagDialogSubtitle = ref('');
const tagDialogTags = ref<ReportCellSum[]>([]);

const openTagBreakdown = (row: ReportDisplayRow, cell: ReportDisplayCell): void => {
  tagDialogTitle.value = `Суммы по тегам: ${row.categoryName}`;
  tagDialogSubtitle.value = periodLabelByOrder(cell.order);
  tagDialogTags.value = cell.tags;
  showTagDialog.value = true;
};

const openTotalTagBreakdown = (row: ReportDisplayRow): void => {
  const currentReport = report.value;
  if (!currentReport)
    return;
  tagDialogTitle.value = `Суммы по тегам: ${row.categoryName}`;
  tagDialogSubtitle.value = `${toViewDate(currentReport.request.periodBegin)} — `
    + `${toViewDate(currentReport.request.periodEnd)}`;
  tagDialogTags.value = row.totalTags;
  showTagDialog.value = true;
};

const showOperationsDialog = ref(false);
const operationsCategory = ref('');
const operationsPeriod = ref('');
const operationsDirection = ref('');
const operationsTags = ref('');

const makeOperationsRequest = (
  row: ReportDisplayRow,
  periodBegin: string,
  periodEnd: string,
  directionOverride?: ReportTicketDirection
): ReportOperationsRequest | null => {
  const currentReport = report.value;
  if (!currentReport)
    return null;

  const request: ReportOperationsRequest = {
    accountId: currentReport.request.accountId,
    periodBegin,
    periodEnd
  };
  if (row.categoryId !== null && row.categoryId !== undefined)
    request.categoryId = row.categoryId;
  else
    request.uncategorized = true;

  const direction = directionOverride ?? currentReport.request.ticketDirection;
  if (direction)
    request.ticketDirection = direction;
  if (currentReport.request.tagIds?.length)
    request.tagIds = [...currentReport.request.tagIds];
  return request;
};

const loadOperations = async (
  row: ReportDisplayRow,
  request: ReportOperationsRequest,
  periodLabel: string
): Promise<void> => {
  if (!report.value)
    return;

  operationsCategory.value = row.categoryName;
  operationsPeriod.value = periodLabel;
  operationsDirection.value = directionLabel(request.ticketDirection);
  operationsTags.value = tagNamesLabel(request.tagIds);
  showOperationsDialog.value = true;
  await storeReport.actionLoadOperations(request);
};

const openOperations = async (row: ReportDisplayRow, cell: ReportDisplayCell): Promise<void> => {
  const period = periodByOrder(cell.order);
  const request = period ? makeOperationsRequest(row, period.start, period.end) : null;
  if (!period || !request)
    return;
  await loadOperations(row, request, reportPeriodLabel(period));
};

const openTotalOperations = async (
  row: ReportDisplayRow,
  directionOverride?: ReportTicketDirection
): Promise<void> => {
  const currentReport = report.value;
  if (!currentReport)
    return;
  const request = makeOperationsRequest(
    row,
    currentReport.request.periodBegin,
    currentReport.request.periodEnd,
    directionOverride
  );
  if (!request)
    return;
  const periodLabel = `${toViewDate(currentReport.request.periodBegin)} — `
    + `${toViewDate(currentReport.request.periodEnd)}`;
  await loadOperations(row, request, periodLabel);
};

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

  showOperationsDialog.value = false;
  showTagDialog.value = false;
  storeReport.actionBuildReport(request);
};
</script>
