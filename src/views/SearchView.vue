<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter, type LocationQueryRaw } from 'vue-router';
import {
  ChevronLeft,
  ChevronRight,
  FilterX,
  KeyRound,
  Package,
  Search,
  SlidersHorizontal,
} from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Skeleton } from '@/components/ui/skeleton';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import ProductCard from '@/components/ProductCard.vue';
import { productApi } from '@/api';
import type { Category, DeliveryType, ProductItem, ProductQueryParams, ProductType } from '@/types/api';

const route = useRoute();
const router = useRouter();

const PAGE_SIZE = 12;

const keywordInput = ref('');
const productType = ref<ProductType | 'ALL'>('ALL');
const categoryId = ref<number | undefined>(undefined);
const ipSeries = ref('');
const deliveryType = ref<DeliveryType | 'ALL'>('ALL');
const sort = ref('comprehensive');
const minPriceInput = ref('');
const maxPriceInput = ref('');
const page = ref(1);

const categories = ref<Category[]>([]);
const ipList = ref<string[]>([]);
const products = ref<ProductItem[]>([]);
const total = ref(0);
const loading = ref(true);

const sortOptions = [
  { value: 'comprehensive', label: '综合推荐' },
  { value: 'sales', label: '销量最高' },
  { value: 'rating', label: '评分最高' },
  { value: 'price_asc', label: '价格从低到高' },
  { value: 'price_desc', label: '价格从高到低' },
  { value: 'latest', label: '最新上架' },
];

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)));

const visibleCategories = computed(() => {
  const enabled = categories.value.filter((c) => c.enabled);
  if (productType.value === 'ALL') return enabled;
  return enabled.filter((c) => c.productType === productType.value);
});

const hasActiveFilters = computed(() =>
  Boolean(
    keywordInput.value.trim() ||
      productType.value !== 'ALL' ||
      categoryId.value !== undefined ||
      ipSeries.value ||
      deliveryType.value !== 'ALL' ||
      sort.value !== 'comprehensive' ||
      minPriceInput.value.trim() ||
      maxPriceInput.value.trim(),
  ),
);

function parseQueryFromRoute() {
  const q = route.query;
  keywordInput.value = typeof q.keyword === 'string' ? q.keyword : '';

  const rawType = typeof q.productType === 'string' ? q.productType.toUpperCase() : '';
  if (rawType === 'GAME' || rawType === 'ANIME' || rawType === 'MERCH') {
    productType.value = rawType;
  } else {
    productType.value = 'ALL';
  }

  const parsedCat = typeof q.categoryId === 'string' ? Number(q.categoryId) : NaN;
  categoryId.value = Number.isFinite(parsedCat) && parsedCat > 0 ? parsedCat : undefined;

  ipSeries.value = typeof q.ipSeries === 'string' ? q.ipSeries : '';

  const rawDelivery = typeof q.deliveryType === 'string' ? q.deliveryType.toUpperCase() : '';
  if (rawDelivery === 'DIGITAL' || rawDelivery === 'PHYSICAL') {
    deliveryType.value = rawDelivery;
  } else {
    deliveryType.value = 'ALL';
  }

  const rawSort = typeof q.sort === 'string' ? q.sort : 'comprehensive';
  sort.value = sortOptions.some((opt) => opt.value === rawSort) ? rawSort : 'comprehensive';

  minPriceInput.value = typeof q.minPrice === 'string' ? q.minPrice : '';
  maxPriceInput.value = typeof q.maxPrice === 'string' ? q.maxPrice : '';

  const parsedPage = typeof q.page === 'string' ? Number(q.page) : 1;
  page.value = Number.isFinite(parsedPage) && parsedPage >= 1 ? Math.floor(parsedPage) : 1;
}

function pushQuery(overrides: Partial<{
  keyword: string;
  productType: ProductType | 'ALL';
  categoryId: number | undefined;
  ipSeries: string;
  deliveryType: DeliveryType | 'ALL';
  sort: string;
  minPrice: string;
  maxPrice: string;
  page: number;
}> = {}) {
  const next = {
    keyword: overrides.keyword !== undefined ? overrides.keyword : keywordInput.value.trim(),
    productType: overrides.productType !== undefined ? overrides.productType : productType.value,
    categoryId: 'categoryId' in overrides ? overrides.categoryId : categoryId.value,
    ipSeries: overrides.ipSeries !== undefined ? overrides.ipSeries : ipSeries.value,
    deliveryType: overrides.deliveryType !== undefined ? overrides.deliveryType : deliveryType.value,
    sort: overrides.sort !== undefined ? overrides.sort : sort.value,
    minPrice: overrides.minPrice !== undefined ? overrides.minPrice : minPriceInput.value.trim(),
    maxPrice: overrides.maxPrice !== undefined ? overrides.maxPrice : maxPriceInput.value.trim(),
    page: overrides.page !== undefined ? overrides.page : 1,
  };

  const query: LocationQueryRaw = {};
  if (next.keyword) query.keyword = next.keyword;
  if (next.productType !== 'ALL') query.productType = next.productType;
  if (next.categoryId) query.categoryId = String(next.categoryId);
  if (next.ipSeries) query.ipSeries = next.ipSeries;
  if (next.deliveryType !== 'ALL') query.deliveryType = next.deliveryType;
  if (next.sort && next.sort !== 'comprehensive') query.sort = next.sort;
  if (next.minPrice) query.minPrice = next.minPrice;
  if (next.maxPrice) query.maxPrice = next.maxPrice;
  if (next.page > 1) query.page = String(next.page);

  router.push({ path: '/search', query });
}

async function fetchProducts() {
  loading.value = true;
  try {
    const params: ProductQueryParams = {
      sort: sort.value,
      page: page.value,
      size: PAGE_SIZE,
    };
    if (keywordInput.value.trim()) params.keyword = keywordInput.value.trim();
    if (productType.value !== 'ALL') params.productType = productType.value;
    if (categoryId.value) params.categoryId = categoryId.value;
    if (ipSeries.value) params.ipSeries = ipSeries.value;
    if (deliveryType.value !== 'ALL') params.deliveryType = deliveryType.value;

    const minP = Number(minPriceInput.value);
    if (minPriceInput.value.trim() !== '' && Number.isFinite(minP) && minP >= 0) {
      params.minPrice = minP;
    }
    const maxP = Number(maxPriceInput.value);
    if (maxPriceInput.value.trim() !== '' && Number.isFinite(maxP) && maxP >= 0) {
      params.maxPrice = maxP;
    }

    const res = await productApi.list(params);
    products.value = res.list;
    total.value = res.total;
  } catch {
    products.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
}

function handleProductTypeChange(val: string | number) {
  const nextType = String(val) as ProductType | 'ALL';
  pushQuery({ productType: nextType, categoryId: undefined, page: 1 });
}

function handleSortChange(val: unknown) {
  if (!val) return;
  pushQuery({ sort: String(val), page: 1 });
}

function handleDeliveryChange(next: DeliveryType | 'ALL') {
  pushQuery({ deliveryType: next, page: 1 });
}

function handleCategoryClick(id?: number) {
  pushQuery({ categoryId: categoryId.value === id ? undefined : id, page: 1 });
}

function handleIpClick(ip: string) {
  pushQuery({ ipSeries: ipSeries.value === ip ? '' : ip, page: 1 });
}

function handleSearchSubmit() {
  pushQuery({ keyword: keywordInput.value.trim(), page: 1 });
}

function handlePriceApply() {
  pushQuery({
    minPrice: minPriceInput.value.trim(),
    maxPrice: maxPriceInput.value.trim(),
    page: 1,
  });
}

function handleResetAll() {
  router.push({ path: '/search' });
}

function handlePageChange(nextPage: number) {
  if (nextPage < 1 || nextPage > totalPages.value) return;
  pushQuery({ page: nextPage });
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

onMounted(async () => {
  try {
    const [cats, ips] = await Promise.all([productApi.categories(), productApi.ips()]);
    categories.value = cats;
    ipList.value = ips;
  } catch {
    // 忽略侧栏辅助元数据异常，主列表照常加载
  }
});

watch(
  () => route.query,
  () => {
    parseQueryFromRoute();
    fetchProducts();
  },
  { immediate: true },
);
</script>

<template>
  <div class="bg-sakura-paper flex-1">
    <div class="mx-auto flex max-w-7xl flex-col gap-6 px-4 py-8 sm:px-6 lg:px-8">
      <!-- 页面标题与品类 Tabs -->
      <div class="flex flex-col gap-4 border-b border-border/80 pb-5 md:flex-row md:items-end md:justify-between">
        <div class="flex flex-col gap-1">
          <h1 class="font-serif text-2xl font-semibold text-foreground sm:text-3xl">馆藏检索</h1>
          <p class="text-sm text-muted-foreground tabular-nums">
            共找到 <span class="font-medium text-foreground">{{ total }}</span> 件在售正版作品
          </p>
        </div>

        <Tabs :model-value="productType" @update:model-value="handleProductTypeChange">
          <TabsList class="grid w-full grid-cols-4 sm:w-auto">
            <TabsTrigger value="ALL">全部</TabsTrigger>
            <TabsTrigger value="GAME">正版游戏</TabsTrigger>
            <TabsTrigger value="ANIME">正版番剧</TabsTrigger>
            <TabsTrigger value="MERCH">官方周边</TabsTrigger>
          </TabsList>
        </Tabs>
      </div>

      <!-- 检索与筛选面板 -->
      <div class="flex flex-col gap-4 rounded-2xl border border-border/85 bg-card/95 p-4 sm:p-5">
        <!-- 第一行：关键词 + 排序 + 履约方式 -->
        <div class="grid gap-3 lg:grid-cols-12">
          <form class="relative flex items-center gap-2 lg:col-span-5" @submit.prevent="handleSearchSubmit">
            <div class="relative flex-1">
              <Search class="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
              <Input
                v-model="keywordInput"
                type="search"
                placeholder="输入游戏名、番剧名、作品 IP 或制作方"
                class="pl-9"
              />
            </div>
            <Button type="submit" size="default">搜索</Button>
          </form>

          <div class="flex flex-wrap items-center gap-2 lg:col-span-4">
            <span class="text-xs text-muted-foreground shrink-0">履约方式</span>
            <div class="flex flex-wrap items-center gap-1.5">
              <Button
                size="sm"
                :variant="deliveryType === 'ALL' ? 'default' : 'outline'"
                @click="handleDeliveryChange('ALL')"
              >
                全部
              </Button>
              <Button
                size="sm"
                :variant="deliveryType === 'DIGITAL' ? 'default' : 'outline'"
                class="gap-1"
                @click="handleDeliveryChange('DIGITAL')"
              >
                <KeyRound class="size-3.5" />
                <span>数字发码</span>
              </Button>
              <Button
                size="sm"
                :variant="deliveryType === 'PHYSICAL' ? 'default' : 'outline'"
                class="gap-1"
                @click="handleDeliveryChange('PHYSICAL')"
              >
                <Package class="size-3.5" />
                <span>实体包邮</span>
              </Button>
            </div>
          </div>

          <div class="flex items-center gap-2 lg:col-span-3 lg:justify-end">
            <span class="text-xs text-muted-foreground shrink-0">排序</span>
            <Select :model-value="sort" @update:model-value="handleSortChange">
              <SelectTrigger class="w-40">
                <SelectValue placeholder="综合推荐" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem v-for="opt in sortOptions" :key="opt.value" :value="opt.value">
                  {{ opt.label }}
                </SelectItem>
              </SelectContent>
            </Select>
          </div>
        </div>

        <!-- 第二行：二级分类 -->
        <div v-if="visibleCategories.length > 0" class="flex flex-wrap items-center gap-2 border-t border-border/60 pt-3">
          <span class="text-xs font-medium text-muted-foreground shrink-0 w-14">二级分类</span>
          <div class="flex flex-wrap gap-1.5">
            <Button
              size="sm"
              :variant="categoryId === undefined ? 'secondary' : 'ghost'"
              class="h-7 rounded-full px-3 text-xs"
              @click="handleCategoryClick(undefined)"
            >
              不限
            </Button>
            <Button
              v-for="cat in visibleCategories"
              :key="cat.id"
              size="sm"
              :variant="categoryId === cat.id ? 'default' : 'ghost'"
              class="h-7 rounded-full px-3 text-xs"
              @click="handleCategoryClick(cat.id)"
            >
              {{ cat.name }}
            </Button>
          </div>
        </div>

        <!-- 第三行：热门 IP -->
        <div v-if="ipList.length > 0" class="flex flex-wrap items-center gap-2 border-t border-border/60 pt-3">
          <span class="text-xs font-medium text-muted-foreground shrink-0 w-14">作品 IP</span>
          <div class="flex flex-wrap gap-1.5">
            <Button
              size="sm"
              :variant="!ipSeries ? 'secondary' : 'ghost'"
              class="h-7 rounded-full px-3 text-xs"
              @click="handleIpClick('')"
            >
              全部作品
            </Button>
            <Button
              v-for="ip in ipList"
              :key="ip"
              size="sm"
              :variant="ipSeries === ip ? 'default' : 'ghost'"
              class="h-7 rounded-full px-3 text-xs"
              @click="handleIpClick(ip)"
            >
              {{ ip }}
            </Button>
          </div>
        </div>

        <!-- 第四行：价格区间与重置 -->
        <div class="flex flex-wrap items-center justify-between gap-3 border-t border-border/60 pt-3">
          <form class="flex flex-wrap items-center gap-2" @submit.prevent="handlePriceApply">
            <span class="inline-flex items-center gap-1 text-xs font-medium text-muted-foreground">
              <SlidersHorizontal class="size-3.5" />
              <span>价格区间</span>
            </span>
            <Input
              v-model="minPriceInput"
              type="number"
              min="0"
              step="1"
              placeholder="最低价 ¥"
              class="h-8 w-24 text-xs tabular-nums"
            />
            <span class="text-xs text-muted-foreground">-</span>
            <Input
              v-model="maxPriceInput"
              type="number"
              min="0"
              step="1"
              placeholder="最高价 ¥"
              class="h-8 w-24 text-xs tabular-nums"
            />
            <Button type="submit" size="sm" variant="secondary" class="h-8">应用</Button>
          </form>

          <div class="flex items-center gap-2">
            <Badge v-if="ipSeries" variant="sakura">IP：{{ ipSeries }}</Badge>
            <Button v-if="hasActiveFilters" variant="ghost" size="sm" class="gap-1 text-muted-foreground" @click="handleResetAll">
              <FilterX class="size-3.5" />
              <span>重置筛选</span>
            </Button>
          </div>
        </div>
      </div>

      <!-- 商品列表网格 -->
      <div v-if="loading" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div v-for="idx in 8" :key="idx" class="flex flex-col gap-3 rounded-xl border border-border/70 bg-card p-3">
          <Skeleton class="aspect-[16/10] w-full rounded-lg" />
          <Skeleton class="h-4 w-3/4" />
          <Skeleton class="h-3.5 w-1/2" />
          <div class="flex items-center justify-between pt-2">
            <Skeleton class="h-5 w-20" />
            <Skeleton class="h-8 w-16" />
          </div>
        </div>
      </div>

      <div v-else-if="products.length > 0" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <ProductCard v-for="item in products" :key="item.id" :product="item" />
      </div>

      <!-- 空状态 -->
      <div
        v-else
        class="flex flex-col items-center justify-center gap-3 rounded-2xl border border-dashed border-border bg-card/80 px-6 py-16 text-center"
      >
        <Search class="size-9 text-muted-foreground/70" />
        <div class="flex flex-col gap-1">
          <p class="font-serif text-lg font-medium text-foreground">未找到符合条件的作品</p>
          <p class="text-sm text-muted-foreground">尝试缩短关键词、放宽价格区间或切换作品分类</p>
        </div>
        <Button variant="outline" size="sm" class="mt-1 gap-1.5" @click="handleResetAll">
          <FilterX class="size-3.5" />
          <span>清除全部筛选条件</span>
        </Button>
      </div>

      <!-- 分页 -->
      <div v-if="!loading && totalPages > 1" class="flex items-center justify-between border-t border-border/70 pt-5">
        <p class="text-xs text-muted-foreground tabular-nums">
          第 {{ page }} / {{ totalPages }} 页，共 {{ total }} 件商品
        </p>
        <div class="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            :disabled="page <= 1"
            @click="handlePageChange(page - 1)"
          >
            <ChevronLeft class="size-4" />
            <span>上一页</span>
          </Button>
          <Button
            variant="outline"
            size="sm"
            :disabled="page >= totalPages"
            @click="handlePageChange(page + 1)"
          >
            <span>下一页</span>
            <ChevronRight class="size-4" />
          </Button>
        </div>
      </div>
    </div>
  </div>
</template>
