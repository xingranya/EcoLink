<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { RouterLink } from 'vue-router';
import {
  AlertTriangle,
  ChevronLeft,
  ChevronRight,
  Pencil,
  Plus,
  RotateCcw,
  Search,
  Trash2,
} from 'lucide-vue-next';
import { adminApi } from '@/api/admin';
import { resolveAssetUrl } from '@/api/http';
import { useToastStore } from '@/stores/toast';
import type {
  Category,
  DeliveryType,
  ProductItem,
  ProductStatus,
  ProductType,
} from '@/types/api';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Skeleton } from '@/components/ui/skeleton';
import { Switch } from '@/components/ui/switch';
import {
  Table,
  TableBody,
  TableCell,
  TableEmpty,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';

const toast = useToastStore();

const loading = ref(true);
const products = ref<ProductItem[]>([]);
const categories = ref<Category[]>([]);
const page = ref(0);
const size = ref(10);
const totalElements = ref(0);
const totalPages = ref(0);

const filters = reactive({
  keyword: '',
  productType: 'ALL',
  categoryId: 'ALL',
  status: 'ALL',
});

const pendingSwitches = ref<Record<string, boolean>>({});
const deleteTarget = ref<ProductItem | null>(null);
const deleteDialogOpen = ref(false);
const deleting = ref(false);

const filteredCategories = computed(() => {
  if (filters.productType === 'ALL') return categories.value;
  return categories.value.filter((c) => c.productType === filters.productType);
});

watch(
  () => filters.productType,
  (nextType) => {
    if (filters.categoryId !== 'ALL') {
      const exists = categories.value.some(
        (c) =>
          String(c.id) === filters.categoryId &&
          (nextType === 'ALL' || c.productType === nextType),
      );
      if (!exists) {
        filters.categoryId = 'ALL';
      }
    }
    page.value = 0;
    fetchProducts();
  },
);

function formatCurrency(value?: number | null) {
  const num = Number(value ?? 0);
  return `¥${num.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

function productTypeLabel(type: ProductType) {
  const map: Record<ProductType, string> = {
    GAME: '游戏',
    ANIME: '番剧',
    MERCH: '周边',
  };
  return map[type] || type;
}

function deliveryTypeLabel(type: DeliveryType) {
  return type === 'DIGITAL' ? '自动发码' : '实体物流';
}

async function fetchCategories() {
  try {
    categories.value = await adminApi.categoryList();
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '加载分类列表失败');
  }
}

async function fetchProducts() {
  loading.value = true;
  try {
    const res = await adminApi.productList({
      page: page.value,
      size: size.value,
      keyword: filters.keyword.trim() || undefined,
      productType: filters.productType !== 'ALL' ? filters.productType : undefined,
      categoryId: filters.categoryId !== 'ALL' ? Number(filters.categoryId) : undefined,
      status: filters.status !== 'ALL' ? filters.status : undefined,
    });
    products.value = res.content || [];
    totalElements.value = res.totalElements || 0;
    totalPages.value = res.totalPages || 0;
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '加载商品列表失败');
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  page.value = 0;
  fetchProducts();
}

function handleReset() {
  filters.keyword = '';
  filters.productType = 'ALL';
  filters.categoryId = 'ALL';
  filters.status = 'ALL';
  page.value = 0;
  fetchProducts();
}

function handleCategoryChange(val: unknown) {
  filters.categoryId = String(val ?? 'ALL');
  page.value = 0;
  fetchProducts();
}

function handleStatusFilterChange(val: unknown) {
  filters.status = String(val ?? 'ALL');
  page.value = 0;
  fetchProducts();
}

async function handleToggleFeatured(item: ProductItem, nextVal: boolean) {
  const key = `featured-${item.id}`;
  if (pendingSwitches.value[key]) return;
  pendingSwitches.value[key] = true;
  const prev = item.isFeatured;
  item.isFeatured = nextVal;
  try {
    const updated = await adminApi.productToggleFeatured(item.id, nextVal);
    item.isFeatured = updated.isFeatured;
    toast.success(updated.isFeatured ? '已设为首页精选' : '已取消首页精选');
  } catch (err) {
    item.isFeatured = prev;
    toast.error(err instanceof Error ? err.message : '更新精选状态失败');
  } finally {
    pendingSwitches.value[key] = false;
  }
}

async function handleToggleStatus(item: ProductItem, onSale: boolean) {
  const key = `status-${item.id}`;
  if (pendingSwitches.value[key]) return;
  pendingSwitches.value[key] = true;
  const prev = item.status;
  const nextStatus: ProductStatus = onSale ? 'ON_SALE' : 'OFF_SALE';
  item.status = nextStatus;
  try {
    const updated = await adminApi.productToggleStatus(item.id, nextStatus);
    item.status = updated.status;
    toast.success(updated.status === 'ON_SALE' ? '商品已上架' : '商品已下架');
  } catch (err) {
    item.status = prev;
    toast.error(err instanceof Error ? err.message : '更新上架状态失败');
  } finally {
    pendingSwitches.value[key] = false;
  }
}

function openDeleteDialog(item: ProductItem) {
  deleteTarget.value = item;
  deleteDialogOpen.value = true;
}

async function confirmDelete() {
  if (!deleteTarget.value || deleting.value) return;
  deleting.value = true;
  try {
    await adminApi.productDelete(deleteTarget.value.id);
    toast.success(`已删除商品「${deleteTarget.value.name}」`);
    deleteDialogOpen.value = false;
    deleteTarget.value = null;
    if (products.value.length === 1 && page.value > 0) {
      page.value -= 1;
    }
    await fetchProducts();
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '删除商品失败');
  } finally {
    deleting.value = false;
  }
}

function goToPage(target: number) {
  if (target < 0 || target >= totalPages.value || target === page.value) return;
  page.value = target;
  fetchProducts();
}

const visiblePageNumbers = computed(() => {
  const total = totalPages.value;
  if (total <= 1) return [];
  const current = page.value;
  const start = Math.max(0, current - 2);
  const end = Math.min(total - 1, start + 4);
  const adjustedStart = Math.max(0, end - 4);
  const pages: number[] = [];
  for (let i = adjustedStart; i <= end; i += 1) {
    pages.push(i);
  }
  return pages;
});

onMounted(async () => {
  await Promise.all([fetchCategories(), fetchProducts()]);
});
</script>

<template>
  <div class="space-y-6">
    <!-- 页头 -->
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <h1 class="font-serif text-2xl font-semibold tracking-tight text-foreground">
          商品管理
        </h1>
        <p class="mt-1 text-sm text-muted-foreground tabular-nums">
          共 {{ totalElements.toLocaleString('zh-CN') }} 件商品，支持按品类、分类与上架状态快速检索与运营维护
        </p>
      </div>
      <Button as-child>
        <RouterLink to="/admin/products/new">
          <Plus class="size-4" />
          <span>新增商品</span>
        </RouterLink>
      </Button>
    </div>

    <!-- 筛选栏 -->
    <Card>
      <CardContent class="p-4">
        <form
          class="grid gap-3 md:grid-cols-12"
          @submit.prevent="handleSearch"
        >
          <div class="relative md:col-span-4">
            <Search
              class="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
            />
            <Input
              v-model="filters.keyword"
              placeholder="搜索商品名称或 IP 系列..."
              class="pl-9"
            />
          </div>

          <div class="md:col-span-2">
            <Select v-model="filters.productType">
              <SelectTrigger>
                <SelectValue placeholder="全部品类" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">全部品类</SelectItem>
                <SelectItem value="GAME">游戏</SelectItem>
                <SelectItem value="ANIME">番剧</SelectItem>
                <SelectItem value="MERCH">周边</SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="md:col-span-2">
            <Select :model-value="filters.categoryId" @update:model-value="handleCategoryChange">
              <SelectTrigger>
                <SelectValue placeholder="全部分类" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">全部分类</SelectItem>
                <SelectItem
                  v-for="cat in filteredCategories"
                  :key="cat.id"
                  :value="String(cat.id)"
                >
                  {{ cat.name }}
                </SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="md:col-span-2">
            <Select :model-value="filters.status" @update:model-value="handleStatusFilterChange">
              <SelectTrigger>
                <SelectValue placeholder="全部状态" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">全部状态</SelectItem>
                <SelectItem value="ON_SALE">在售中</SelectItem>
                <SelectItem value="OFF_SALE">已下架</SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="flex items-center gap-2 md:col-span-2 md:justify-end">
            <Button type="submit" size="sm" class="flex-1 md:flex-none">
              筛选
            </Button>
            <Button type="button" variant="outline" size="sm" @click="handleReset">
              <RotateCcw class="size-3.5" />
              <span>重置</span>
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>

    <!-- 商品列表表格 -->
    <Card>
      <CardContent class="p-0">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead class="w-[300px] pl-6">商品信息</TableHead>
              <TableHead>大类 / 分类</TableHead>
              <TableHead>履约方式</TableHead>
              <TableHead class="text-right">售价</TableHead>
              <TableHead class="text-right">库存 / 销量</TableHead>
              <TableHead class="text-center">首页精选</TableHead>
              <TableHead class="text-center">上架状态</TableHead>
              <TableHead class="pr-6 text-right">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <template v-if="loading">
              <TableRow v-for="i in 6" :key="i">
                <TableCell class="pl-6">
                  <div class="flex items-center gap-3">
                    <Skeleton class="size-11 rounded-lg" />
                    <div class="space-y-1.5">
                      <Skeleton class="h-4 w-40" />
                      <Skeleton class="h-3 w-24" />
                    </div>
                  </div>
                </TableCell>
                <TableCell><Skeleton class="h-5 w-24" /></TableCell>
                <TableCell><Skeleton class="h-5 w-16" /></TableCell>
                <TableCell><Skeleton class="ml-auto h-4 w-16" /></TableCell>
                <TableCell><Skeleton class="ml-auto h-4 w-20" /></TableCell>
                <TableCell><Skeleton class="mx-auto h-5 w-9 rounded-full" /></TableCell>
                <TableCell><Skeleton class="mx-auto h-5 w-9 rounded-full" /></TableCell>
                <TableCell class="pr-6"><Skeleton class="ml-auto h-8 w-20" /></TableCell>
              </TableRow>
            </template>

            <TableEmpty v-else-if="!products.length" :colspan="8">
              没有找到符合条件的商品
            </TableEmpty>

            <TableRow v-for="item in products" v-else :key="item.id">
              <TableCell class="pl-6">
                <div class="flex items-center gap-3">
                  <img
                    v-if="item.mainImage"
                    :src="resolveAssetUrl(item.mainImage)"
                    :alt="item.name"
                    class="size-11 shrink-0 rounded-lg border border-border object-cover bg-muted"
                  />
                  <div
                    v-else
                    class="flex size-11 shrink-0 items-center justify-center rounded-lg border border-border bg-muted text-xs text-muted-foreground"
                  >
                    无图
                  </div>
                  <div class="min-w-0 max-w-[230px]">
                    <div class="truncate font-medium text-foreground" :title="item.name">
                      {{ item.name }}
                    </div>
                    <div class="mt-0.5 truncate text-xs text-muted-foreground">
                      {{ item.ipSeries || '未填写 IP 系列' }}
                    </div>
                  </div>
                </div>
              </TableCell>

              <TableCell>
                <div class="flex flex-wrap items-center gap-1.5">
                  <Badge variant="sakura">{{ productTypeLabel(item.productType) }}</Badge>
                  <span class="max-w-28 truncate text-xs text-muted-foreground">
                    {{ item.categoryName }}
                  </span>
                </div>
              </TableCell>

              <TableCell>
                <Badge :variant="item.deliveryType === 'DIGITAL' ? 'secondary' : 'outline'">
                  {{ deliveryTypeLabel(item.deliveryType) }}
                </Badge>
              </TableCell>

              <TableCell class="text-right tabular-nums">
                <div class="font-medium text-foreground">{{ formatCurrency(item.price) }}</div>
                <div
                  v-if="item.originalPrice && item.originalPrice > item.price"
                  class="text-xs text-muted-foreground line-through"
                >
                  {{ formatCurrency(item.originalPrice) }}
                </div>
              </TableCell>

              <TableCell class="text-right tabular-nums">
                <div
                  :class="[
                    'inline-flex items-center justify-end gap-1 text-sm font-medium',
                    item.stock <= 30 ? 'text-destructive' : 'text-foreground',
                  ]"
                >
                  <AlertTriangle v-if="item.stock <= 30" class="size-3.5" />
                  <span>库存 {{ item.stock }}</span>
                </div>
                <div class="text-xs text-muted-foreground">
                  已售 {{ item.sales.toLocaleString('zh-CN') }}
                </div>
              </TableCell>

              <TableCell class="text-center">
                <div class="flex justify-center">
                  <Switch
                    :model-value="item.isFeatured"
                    :disabled="Boolean(pendingSwitches[`featured-${item.id}`])"
                    aria-label="切换首页精选"
                    @update:model-value="(val) => handleToggleFeatured(item, val)"
                  />
                </div>
              </TableCell>

              <TableCell class="text-center">
                <div class="flex flex-col items-center gap-1">
                  <Switch
                    :model-value="item.status === 'ON_SALE'"
                    :disabled="Boolean(pendingSwitches[`status-${item.id}`])"
                    aria-label="切换商品上下架"
                    @update:model-value="(val) => handleToggleStatus(item, val)"
                  />
                  <span class="text-[11px] text-muted-foreground">
                    {{ item.status === 'ON_SALE' ? '在售' : '下架' }}
                  </span>
                </div>
              </TableCell>

              <TableCell class="pr-6 text-right">
                <div class="flex items-center justify-end gap-1">
                  <Button as-child variant="ghost" size="sm">
                    <RouterLink :to="`/admin/products/${item.id}/edit`">
                      <Pencil class="size-3.5" />
                      <span>编辑</span>
                    </RouterLink>
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    class="text-destructive hover:bg-destructive/10 hover:text-destructive"
                    @click="openDeleteDialog(item)"
                  >
                    <Trash2 class="size-3.5" />
                    <span>删除</span>
                  </Button>
                </div>
              </TableCell>
            </TableRow>
          </TableBody>
        </Table>

        <!-- 分页栏 -->
        <div
          v-if="totalElements > 0"
          class="flex flex-col items-center justify-between gap-3 border-t border-border px-6 py-3.5 text-sm sm:flex-row"
        >
          <span class="text-xs text-muted-foreground tabular-nums">
            共 {{ totalElements.toLocaleString('zh-CN') }} 条记录，当前第 {{ page + 1 }} / {{ Math.max(totalPages, 1) }} 页
          </span>
          <div class="flex items-center gap-1">
            <Button
              variant="outline"
              size="sm"
              :disabled="page <= 0 || loading"
              @click="goToPage(page - 1)"
            >
              <ChevronLeft class="size-4" />
              <span>上一页</span>
            </Button>
            <Button
              v-for="p in visiblePageNumbers"
              :key="p"
              :variant="p === page ? 'default' : 'outline'"
              size="sm"
              class="min-w-8 px-2 tabular-nums"
              :disabled="loading"
              @click="goToPage(p)"
            >
              {{ p + 1 }}
            </Button>
            <Button
              variant="outline"
              size="sm"
              :disabled="page + 1 >= totalPages || loading"
              @click="goToPage(page + 1)"
            >
              <span>下一页</span>
              <ChevronRight class="size-4" />
            </Button>
          </div>
        </div>
      </CardContent>
    </Card>

    <!-- 删除确认弹窗 -->
    <AlertDialog v-model:open="deleteDialogOpen">
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>确认删除该商品？</AlertDialogTitle>
          <AlertDialogDescription>
            即将删除商品「{{ deleteTarget?.name }}」，此操作不可撤销。若该商品已有历史订单关联，建议先将其下架而非直接删除。
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel :disabled="deleting">取消</AlertDialogCancel>
          <AlertDialogAction
            class="bg-destructive text-destructive-foreground hover:bg-destructive/90"
            :disabled="deleting"
            @click.prevent="confirmDelete"
          >
            {{ deleting ? '删除中...' : '确认删除' }}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  </div>
</template>
