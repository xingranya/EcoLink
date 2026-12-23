<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import {
  ChevronLeft,
  ChevronRight,
  RotateCcw,
  Search,
  Star,
  Trash2,
} from 'lucide-vue-next';
import { adminApi } from '@/api/admin';
import { resolveAssetUrl } from '@/api/http';
import { useToastStore } from '@/stores/toast';
import type { ProductReviewItem } from '@/types/api';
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
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar';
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
const reviews = ref<ProductReviewItem[]>([]);
const page = ref(0);
const size = ref(10);
const totalElements = ref(0);
const totalPages = ref(0);

const filters = reactive({
  keyword: '',
  rating: 'ALL',
});

const deleteDialogOpen = ref(false);
const deleteTarget = ref<ProductReviewItem | null>(null);
const deleting = ref(false);

function formatDateTime(value?: string | null) {
  if (!value) return '-';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  const h = String(date.getHours()).padStart(2, '0');
  const min = String(date.getMinutes()).padStart(2, '0');
  return `${y}-${m}-${d} ${h}:${min}`;
}

function userInitial(review: ProductReviewItem) {
  return (review.nickname || review.username || 'U').slice(0, 1).toUpperCase();
}

async function fetchReviews() {
  loading.value = true;
  try {
    const res = await adminApi.reviewList({
      page: page.value,
      size: size.value,
      keyword: filters.keyword.trim() || undefined,
      rating: filters.rating !== 'ALL' ? Number(filters.rating) : undefined,
    });
    reviews.value = res.content || [];
    totalElements.value = res.totalElements || 0;
    totalPages.value = res.totalPages || 0;
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '加载评价列表失败');
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  page.value = 0;
  fetchReviews();
}

function handleReset() {
  filters.keyword = '';
  filters.rating = 'ALL';
  page.value = 0;
  fetchReviews();
}

function handleRatingChange(val: unknown) {
  filters.rating = String(val ?? 'ALL');
  page.value = 0;
  fetchReviews();
}

function openDeleteDialog(review: ProductReviewItem) {
  deleteTarget.value = review;
  deleteDialogOpen.value = true;
}

async function confirmDelete() {
  if (!deleteTarget.value || deleting.value) return;
  deleting.value = true;
  try {
    await adminApi.reviewDelete(deleteTarget.value.id);
    toast.success('评价已删除，对应商品评分已自动重算');
    deleteDialogOpen.value = false;
    deleteTarget.value = null;
    if (reviews.value.length === 1 && page.value > 0) {
      page.value -= 1;
    }
    await fetchReviews();
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '删除评价失败');
  } finally {
    deleting.value = false;
  }
}

function goToPage(target: number) {
  if (target < 0 || target >= totalPages.value || target === page.value) return;
  page.value = target;
  fetchReviews();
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

onMounted(() => {
  fetchReviews();
});
</script>

<template>
  <div class="space-y-6">
    <!-- 页头 -->
    <div>
      <h1 class="font-serif text-2xl font-semibold tracking-tight text-foreground">
        评价管理
      </h1>
      <p class="mt-1 text-sm text-muted-foreground tabular-nums">
        共 {{ totalElements.toLocaleString('zh-CN') }} 条用户商品评价，删除违规评价后系统将同步重算商品均分
      </p>
    </div>

    <!-- 筛选栏 -->
    <Card>
      <CardContent class="p-4">
        <form class="grid gap-3 md:grid-cols-12" @submit.prevent="handleSearch">
          <div class="relative md:col-span-6">
            <Search
              class="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
            />
            <Input
              v-model="filters.keyword"
              placeholder="搜索评价正文、商品名称或用户昵称..."
              class="pl-9"
            />
          </div>

          <div class="md:col-span-3">
            <Select :model-value="filters.rating" @update:model-value="handleRatingChange">
              <SelectTrigger>
                <SelectValue placeholder="全部星级" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">全部星级</SelectItem>
                <SelectItem value="5">5 星好评</SelectItem>
                <SelectItem value="4">4 星推荐</SelectItem>
                <SelectItem value="3">3 星中评</SelectItem>
                <SelectItem value="2">2 星较差</SelectItem>
                <SelectItem value="1">1 星差评</SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="flex items-center gap-2 md:col-span-3 md:justify-end">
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

    <!-- 评价表格 -->
    <Card>
      <CardContent class="p-0">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead class="w-56 pl-6">关联商品</TableHead>
              <TableHead class="w-44">评价用户</TableHead>
              <TableHead class="w-36">评分</TableHead>
              <TableHead>评价正文</TableHead>
              <TableHead class="w-36">发布时间</TableHead>
              <TableHead class="w-24 pr-6 text-right">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <template v-if="loading">
              <TableRow v-for="i in 6" :key="i">
                <TableCell class="pl-6"><Skeleton class="h-4 w-44" /></TableCell>
                <TableCell><Skeleton class="h-8 w-32" /></TableCell>
                <TableCell><Skeleton class="h-4 w-24" /></TableCell>
                <TableCell><Skeleton class="h-4 w-64" /></TableCell>
                <TableCell><Skeleton class="h-4 w-28" /></TableCell>
                <TableCell class="pr-6"><Skeleton class="ml-auto h-8 w-16" /></TableCell>
              </TableRow>
            </template>

            <TableEmpty v-else-if="!reviews.length" :colspan="6">
              暂无符合条件的评价记录
            </TableEmpty>

            <TableRow v-for="review in reviews" v-else :key="review.id">
              <TableCell class="pl-6">
                <div class="max-w-52">
                  <div
                    class="truncate font-medium text-foreground"
                    :title="review.productName || `商品 #${review.productId}`"
                  >
                    {{ review.productName || `商品 #${review.productId}` }}
                  </div>
                  <div class="mt-0.5 font-mono text-xs text-muted-foreground tabular-nums">
                    ID #{{ review.productId }}
                  </div>
                </div>
              </TableCell>

              <TableCell>
                <div class="flex items-center gap-2.5">
                  <Avatar class="size-7 border border-border">
                    <AvatarImage
                      v-if="review.avatar"
                      :src="resolveAssetUrl(review.avatar)"
                      :alt="review.nickname || review.username"
                    />
                    <AvatarFallback class="bg-secondary text-[11px] font-medium text-secondary-foreground">
                      {{ userInitial(review) }}
                    </AvatarFallback>
                  </Avatar>
                  <div class="min-w-0 max-w-28">
                    <div class="truncate text-sm font-medium text-foreground">
                      {{ review.nickname || review.username }}
                    </div>
                    <div class="truncate font-mono text-[11px] text-muted-foreground">
                      @{{ review.username }}
                    </div>
                  </div>
                </div>
              </TableCell>

              <TableCell>
                <div class="flex items-center gap-1" :aria-label="`${review.rating} 星`">
                  <Star
                    v-for="star in 5"
                    :key="star"
                    :class="[
                      'size-3.5',
                      star <= review.rating
                        ? 'fill-primary text-primary'
                        : 'text-muted-foreground/30',
                    ]"
                  />
                  <span class="ml-1 text-xs font-medium text-foreground tabular-nums">
                    {{ review.rating }}.0
                  </span>
                </div>
              </TableCell>

              <TableCell>
                <p
                  class="max-w-md line-clamp-2 text-sm leading-relaxed text-foreground"
                  :title="review.content"
                >
                  {{ review.content }}
                </p>
              </TableCell>

              <TableCell class="text-xs text-muted-foreground tabular-nums whitespace-nowrap">
                {{ formatDateTime(review.createdAt) }}
              </TableCell>

              <TableCell class="pr-6 text-right">
                <Button
                  variant="ghost"
                  size="sm"
                  class="text-destructive hover:bg-destructive/10 hover:text-destructive"
                  @click="openDeleteDialog(review)"
                >
                  <Trash2 class="size-3.5" />
                  <span>删除</span>
                </Button>
              </TableCell>
            </TableRow>
          </TableBody>
        </Table>

        <!-- 分页 -->
        <div
          v-if="totalElements > 0"
          class="flex flex-col items-center justify-between gap-3 border-t border-border px-6 py-3.5 text-sm sm:flex-row"
        >
          <span class="text-xs text-muted-foreground tabular-nums">
            共 {{ totalElements.toLocaleString('zh-CN') }} 条评价，当前第 {{ page + 1 }} / {{ Math.max(totalPages, 1) }} 页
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
          <AlertDialogTitle>确认删除该条商品评价？</AlertDialogTitle>
          <AlertDialogDescription>
            删除用户「{{ deleteTarget?.nickname || deleteTarget?.username }}」对商品「{{ deleteTarget?.productName || `#${deleteTarget?.productId}` }}」的评价后不可恢复，系统将自动重新计算该商品的平均评分与评价总数。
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
