<template>
  <q-page>
    <div class="q-pa-md">
      <div class="row justify-center q-gutter-md">
        <div class="col-md-4 col-12">
          <q-card flat bordered>
            <q-card-section class="q-pt-xs">
              <div class="text-overline">Список категорий</div>
              <q-input v-model="filterRow" outlined label="Фильтр" class="q-mt-sm" clearable>
                <template v-slot:append>
                  <q-icon name="search"/>
                </template>
              </q-input>
            </q-card-section>
            <q-card-section>
              <q-scroll-area class="app-scroll-list">
                <q-tree
                  :nodes="storeCategory.getTreeCategory"
                  node-key="id"
                  label-key="name"
                  children-key="subCategories"
                  v-model:selected="selected"
                  selected-color="primary"
                  :filter="filterRow"
                  @click="setCategoryMethod"
                />
              </q-scroll-area>
            </q-card-section>
          </q-card>
        </div>
        <div class="col-md-4 col-12">
          <q-card flat bordered>
            <q-card-section class="q-pt-xs">
              <div class="text-overline">Редактирование категории</div>
            </q-card-section>
            <q-card-section class="column q-gutter-y-md">
              <q-input outlined v-model="currentCategory.name" label="Название"/>
              <q-select
                outlined
                v-model="currentCategory.parent"
                :options="storeCategory.getTreeCategory"
                option-value="id"
                option-label="name"
                emit-value
                map-options
                label="Родительская категория"
                clearable
              />
              <q-checkbox v-model="currentCategory.relevant" label="Релевантная категория"/>
            </q-card-section>
            <q-separator/>
            <q-card-actions align="right">
              <q-btn flat color="primary" @click="saveCategoryMethod">
                {{ currentCategory.id ? 'Сохранить' : 'Создать' }}
              </q-btn>
              <q-btn flat color="negative" v-if="currentCategory.id" @click="openDeleteCategoryViewMethod">
                Удалить
              </q-btn>
              <q-btn flat @click="clearCategoryMethod">Очистить</q-btn>
            </q-card-actions>
          </q-card>
        </div>
      </div>
    </div>

    <q-dialog v-model="deleteCategoryView" persistent backdrop-filter="blur(4px)">
      <q-card class="app-dialog-card">
        <dialog-header title="Удаление категории"/>
        <q-card-section>
          Удалить категорию «{{ currentCategory.name }}»?
        </q-card-section>
        <q-card-section>
          <q-select
            outlined
            v-model="reserveCategory"
            :options="storeCategory.getArrayCategoryWithoutCurrent"
            option-value="id"
            option-label="name"
            emit-value
            map-options
            label="Резервная категория"
            clearable
          />
          <q-banner inline-actions class="q-mt-sm">
            Если по категории есть операции, укажите категорию, на которую будут перенесены все операции.
          </q-banner>
        </q-card-section>
        <form-actions confirm-label="Удалить" danger @confirm="deleteCategoryMethod"/>
      </q-card>
    </q-dialog>
  </q-page>
</template>

<script lang="ts">
import {defineComponent, ref} from 'vue';
import {useStuffStore} from 'stores/stuffStore';
import {useCategoryStore} from 'stores/categoryStore';
import {CategoryDeleteRequest, getClearCategory} from 'src/model/dto/TicketDto';
import DialogHeader from 'components/common/DialogHeader.vue';
import FormActions from 'components/common/FormActions.vue';

export default defineComponent({
  name: 'CategoryPage',
  components: {DialogHeader, FormActions},
  setup() {
    const storeStuff = useStuffStore();
    const storeCategory = useCategoryStore();

    const updateCategoryListMethod = () => {
      if (storeStuff.getAccountId) {
        storeCategory.loadCategories(storeStuff.getAccountId, true);
        storeCategory.loadTreeCategory(storeStuff.getAccountId, true);
      }
    };

    storeStuff.actionUpdateTitlePage('Категории');
    updateCategoryListMethod();

    const selected = ref<number | null>(null);
    const filterRow = ref('');
    const currentCategory = ref(getClearCategory());
    const reserveCategory = ref<number | null>(null);
    const deleteCategoryView = ref(false);

    const setCategoryMethod = () => {
      if (!selected.value)
        return;
      const selectedCategory = storeCategory.getCategoryMap.get(selected.value);
      if (selectedCategory)
        currentCategory.value = {...selectedCategory};
    };
    const clearFilterMethod = () => {
      filterRow.value = '';
    };
    const clearCategoryMethod = () => {
      currentCategory.value = getClearCategory();
    };
    const saveCategoryMethod = () => {
      if (currentCategory.value && !currentCategory.value.accountId)
        currentCategory.value.accountId = storeStuff.getAccountId;
      storeCategory.actionSaveCategory(currentCategory.value, () => {
        updateCategoryListMethod();
        clearCategoryMethod();
      });
    };
    const openDeleteCategoryViewMethod = () => {
      deleteCategoryView.value = true;
      storeCategory.actionSetCurrentCategory(currentCategory.value);
    };
    const deleteCategoryMethod = () => {
      storeCategory.actionDeleteCategory(
        {
          categoryId: currentCategory.value.id,
          reserveCategoryId: reserveCategory.value
        } as CategoryDeleteRequest,
        () => {
          updateCategoryListMethod();
          clearCategoryMethod();
          deleteCategoryView.value = false;
          reserveCategory.value = null;
        }
      );
    };

    return {
      storeCategory,
      selected,
      filterRow,
      currentCategory,
      reserveCategory,
      deleteCategoryView,
      setCategoryMethod,
      clearFilterMethod,
      clearCategoryMethod,
      saveCategoryMethod,
      openDeleteCategoryViewMethod,
      deleteCategoryMethod
    };
  }
});
</script>
