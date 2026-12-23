<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { Loader2, Pencil, Plus, Trash2 } from 'lucide-vue-next';
import { adminApi } from '@/api/admin';
import { useToastStore } from '@/stores/toast';
import type { Category, ProductType } from '@/types/api';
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
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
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
const categories = ref<Category[]>([]);
const activeFilter = ref<'ALL' | ProductType>('ALL');
const togglingIds = ref<Record<number, boolean>>({});

const dialogOpen = ref(false);
const saving = ref(false);
const editingCategory = ref<Category | null>(null);

const form = reactive({
  name: '',
  productType: 'GAME' as ProductType,
  sort: '0',
  enabled: true,
});

const deleteDialogOpen = ref(false);
const deleteTarget = ref<Category | null>(null);
const deleting = ref(false);

const filteredCategories = computed(() => {
  if (activeFilter.value === 'ALL') return categories.value;
  return categories.value.filter((item) => item.productType === activeFilter.value);
});

const typeCounts = computed(() => ({
  ALL: categories.value.length,
  GAME: categories.value.filter((c) => c.productType === 'GAME').length,
  ANIME: categories.value.filter((c) => c.productType === 'ANIME').length,
  MERCH: categories.value.filter((c) => c.productType === 'MERCH').length,
}));

function productTypeLabel(type: ProductType) {
  const map: Record<ProductType, string> = {
    GAME: '游戏',
    ANIME: '番剧',
    MERCH: '周边',
  };
  return map[type] || type;
}

function productTypeBadgeVariant(type: ProductType): 'sakura' | 'secondary' | 'outline' {
  if (type === 'GAME') return 'sakura';
  if (type === 'ANIME') return 'secondary';
  return 'outline';
}

async function fetchCategories() {
  loading.value = true;
  try {
    categories.value = await adminApi.categoryList();
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '加载分类列表失败');
  } finally {
    loading.value = false;
  }
}

function openCreateDialog() {
  editingCategory.value = null;
  form.name = '';
  form.productType = activeFilter.value === 'ALL' ? 'GAME' : activeFilter.value;
  form.sort = String((categories.value.length + 1) * 10);
  form.enabled = true;
  dialogOpen.value = true;
}

function openEditDialog(cat: Category) {
  editingCategory.value = cat;
  form.name = cat.name;
  form.productType = cat.productType;
  form.sort = String(cat.sort ?? 0);
  form.enabled = Boolean(cat.enabled);
  dialogOpen.value = true;
}

async function handleSave() {
  const name = form.name.trim();
  if (!name) {
    toast.warning('请填写分类名称');
    return;
  }
  const sortNum = Number(form.sort);
  const sort = Number.isFinite(sortNum) ? Math.trunc(sortNum) : 0;

  saving.value = true;
  try {
    const payload = {
      name,
      productType: form.productType,
      sort,
      enabled: form.enabled,
    };
    if (editingCategory.value) {
      await adminApi.categoryUpdate(editingCategory.value.id, payload);
      toast.success('分类信息已更新');
    } else {
      await adminApi.categoryCreate(payload);
      toast.success('新分类已创建');
    }
    dialogOpen.value = false;
    await fetchCategories();
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '保存分类失败');
  } finally {
    saving.value = false;
  }
}

async function handleToggleEnabled(cat: Category, nextVal: boolean) {
  if (togglingIds.value[cat.id]) return;
  togglingIds.value[cat.id] = true;
  const prev = cat.enabled;
  cat.enabled = nextVal;
  try {
    const updated = await adminApi.categoryUpdate(cat.id, {
      name: cat.name,
      productType: cat.productType,
      sort: cat.sort,
      enabled: nextVal,
    });
    cat.enabled = updated.enabled;
    toast.success(updated.enabled ? `已启用分类「${cat.name}」` : `已停用分类「${cat.name}」`);
  } catch (err) {
    cat.enabled = prev;
    toast.error(err instanceof Error ? err.message : '更新分类状态失败');
  } finally {
    togglingIds.value[cat.id] = false;
  }
}

function openDeleteDialog(cat: Category) {
  deleteTarget.value = cat;
  deleteDialogOpen.value = true;
}

async function confirmDelete() {
  if (!deleteTarget.value || deleting.value) return;
  deleting.value = true;
  try {
    await adminApi.categoryDelete(deleteTarget.value.id);
    toast.success(`已删除分类「${deleteTarget.value.name}」`);
    deleteDialogOpen.value = false;
    deleteTarget.value = null;
    await fetchCategories();
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '删除分类失败，可能仍有关联商品');
  } finally {
    deleting.value = false;
  }
}

onMounted(() => {
  fetchCategories();
});
</script>

<template>
  <div class="space-y-6">
    <!-- 页头 -->
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <h1 class="font-serif text-2xl font-semibold tracking-tight text-foreground">
          分类管理
        </h1>
        <p class="mt-1 text-sm text-muted-foreground">
          管理游戏、番剧与周边三大品类下的二级分类及其前台展示排序
        </p>
      </div>
      <Button @click="openCreateDialog">
        <Plus class="size-4" />
        <span>新增分类</span>
      </Button>
    </div>

    <!-- 品类快速筛选 -->
    <div class="flex flex-wrap items-center gap-2">
      <Button
        v-for="tab in ([
          { key: 'ALL', label: '全部分类' },
          { key: 'GAME', label: '游戏' },
          { key: 'ANIME', label: '番剧' },
          { key: 'MERCH', label: '周边' },
        ] as const)"
        :key="tab.key"
        :variant="activeFilter === tab.key ? 'default' : 'outline'"
        size="sm"
        @click="activeFilter = tab.key"
      >
        <span>{{ tab.label }}</span>
        <span
          :class="[
            'ml-1 rounded-full px-1.5 py-0.5 text-[11px] tabular-nums',
            activeFilter === tab.key
              ? 'bg-primary-foreground/20 text-primary-foreground'
              : 'bg-muted text-muted-foreground',
          ]"
        >
          {{ typeCounts[tab.key] }}
        </span>
      </Button>
    </div>

    <!-- 分类表格 -->
    <Card>
      <CardContent class="p-0">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead class="w-20 pl-6">ID</TableHead>
              <TableHead>分类名称</TableHead>
              <TableHead>归属大类</TableHead>
              <TableHead class="text-right">排序值</TableHead>
              <TableHead class="text-center">启用状态</TableHead>
              <TableHead class="pr-6 text-right">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <template v-if="loading">
              <TableRow v-for="i in 5" :key="i">
                <TableCell class="pl-6"><Skeleton class="h-4 w-8" /></TableCell>
                <TableCell><Skeleton class="h-4 w-36" /></TableCell>
                <TableCell><Skeleton class="h-5 w-16" /></TableCell>
                <TableCell><Skeleton class="ml-auto h-4 w-10" /></TableCell>
                <TableCell><Skeleton class="mx-auto h-5 w-9 rounded-full" /></TableCell>
                <TableCell class="pr-6"><Skeleton class="ml-auto h-8 w-24" /></TableCell>
              </TableRow>
            </template>

            <TableEmpty v-else-if="!filteredCategories.length" :colspan="6">
              当前筛选下暂无分类数据
            </TableEmpty>

            <TableRow v-for="cat in filteredCategories" v-else :key="cat.id">
              <TableCell class="pl-6 font-mono text-xs text-muted-foreground tabular-nums">
                #{{ cat.id }}
              </TableCell>
              <TableCell class="font-medium text-foreground">
                {{ cat.name }}
              </TableCell>
              <TableCell>
                <Badge :variant="productTypeBadgeVariant(cat.productType)">
                  {{ productTypeLabel(cat.productType) }} · {{ cat.productType }}
                </Badge>
              </TableCell>
              <TableCell class="text-right font-medium tabular-nums">
                {{ cat.sort }}
              </TableCell>
              <TableCell class="text-center">
                <div class="inline-flex items-center gap-2">
                  <Switch
                    :model-value="cat.enabled"
                    :disabled="Boolean(togglingIds[cat.id])"
                    :aria-label="`切换分类 ${cat.name} 启用状态`"
                    @update:model-value="(val) => handleToggleEnabled(cat, val)"
                  />
                  <span class="text-xs text-muted-foreground">
                    {{ cat.enabled ? '启用' : '停用' }}
                  </span>
                </div>
              </TableCell>
              <TableCell class="pr-6 text-right">
                <div class="flex items-center justify-end gap-1">
                  <Button variant="ghost" size="sm" @click="openEditDialog(cat)">
                    <Pencil class="size-3.5" />
                    <span>编辑</span>
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    class="text-destructive hover:bg-destructive/10 hover:text-destructive"
                    @click="openDeleteDialog(cat)"
                  >
                    <Trash2 class="size-3.5" />
                    <span>删除</span>
                  </Button>
                </div>
              </TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </CardContent>
    </Card>

    <!-- 新增 / 编辑分类弹窗 -->
    <Dialog v-model:open="dialogOpen">
      <DialogContent class="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{{ editingCategory ? '编辑分类' : '新增分类' }}</DialogTitle>
          <DialogDescription>
            {{ editingCategory ? '修改分类名称、归属大类或排序优先级' : '创建一个新的二级商品分类并归属到对应大类' }}
          </DialogDescription>
        </DialogHeader>

        <form class="space-y-4 py-2" @submit.prevent="handleSave">
          <div class="space-y-2">
            <Label for="cat-name">分类名称 *</Label>
            <Input
              id="cat-name"
              v-model="form.name"
              placeholder="例如：日式 RPG / 蓝光典藏 / 比例手办"
              required
            />
          </div>

          <div class="space-y-2">
            <Label>归属大类 *</Label>
            <Select v-model="form.productType">
              <SelectTrigger>
                <SelectValue placeholder="选择归属大类" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="GAME">游戏 (GAME)</SelectItem>
                <SelectItem value="ANIME">番剧 (ANIME)</SelectItem>
                <SelectItem value="MERCH">周边 (MERCH)</SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="space-y-2">
            <Label for="cat-sort">排序值（数字越小越靠前）</Label>
            <Input
              id="cat-sort"
              v-model="form.sort"
              type="number"
              step="1"
              class="tabular-nums"
            />
          </div>

          <div class="flex items-center justify-between rounded-lg border border-border bg-muted/40 px-3.5 py-3">
            <div>
              <div class="text-sm font-medium text-foreground">在前台启用</div>
              <p class="text-xs text-muted-foreground">关闭后前台分类筛选不再展示该项</p>
            </div>
            <Switch v-model="form.enabled" aria-label="是否启用该分类" />
          </div>

          <DialogFooter class="pt-2">
            <Button type="button" variant="outline" :disabled="saving" @click="dialogOpen = false">
              取消
            </Button>
            <Button type="submit" :disabled="saving">
              <Loader2 v-if="saving" class="size-4 animate-spin" />
              <span>{{ saving ? '保存中...' : '保存' }}</span>
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>

    <!-- 删除确认弹窗 -->
    <AlertDialog v-model:open="deleteDialogOpen">
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>确认删除该分类？</AlertDialogTitle>
          <AlertDialogDescription>
            即将删除分类「{{ deleteTarget?.name }}」。若该分类下仍存在商品，删除操作可能会被拒绝或影响前台检索，建议先迁移关联商品或将其停用。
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
