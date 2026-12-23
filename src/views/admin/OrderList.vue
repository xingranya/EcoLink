<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import {
  Check,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Copy,
  Eye,
  KeyRound,
  Loader2,
  MapPin,
  RotateCcw,
  Search,
  Sparkles,
  Truck,
} from 'lucide-vue-next';
import { adminApi } from '@/api/admin';
import { resolveAssetUrl } from '@/api/http';
import { useToastStore } from '@/stores/toast';
import type { DeliveryMode, OrderData, OrderStatus } from '@/types/api';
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
import { Separator } from '@/components/ui/separator';
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from '@/components/ui/sheet';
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

const CARRIER_PRESETS = [
  { name: '顺丰速运', prefix: 'SF' },
  { name: '京东物流', prefix: 'JD' },
  { name: '中通快递', prefix: 'ZT' },
  { name: '圆通速递', prefix: 'YT' },
];

const route = useRoute();
const toast = useToastStore();

const loading = ref(true);
const orders = ref<OrderData[]>([]);
const page = ref(0);
const size = ref(10);
const totalElements = ref(0);
const totalPages = ref(0);

const filters = reactive({
  orderNo: '',
  status: 'ALL',
  deliveryMode: 'ALL',
});

// 详情侧边抽屉
const detailSheetOpen = ref(false);
const detailLoading = ref(false);
const activeOrder = ref<OrderData | null>(null);
const copiedKey = ref('');

// 发货弹窗
const shipDialogOpen = ref(false);
const shipTarget = ref<OrderData | null>(null);
const shipping = ref(false);
const shipForm = reactive({
  trackingCompany: '顺丰速运',
  trackingNo: '',
});

const completingId = ref<number | null>(null);

function formatCurrency(value?: number | null) {
  const num = Number(value ?? 0);
  return `¥${num.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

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

function orderStatusLabel(status?: OrderStatus | null) {
  if (!status) return '创建';
  const map: Record<OrderStatus, string> = {
    UNPAID: '待支付',
    PAID: '待发货',
    SHIPPED: '已发货',
    COMPLETED: '已完成',
    CANCELLED: '已取消',
  };
  return map[status] || status;
}

function orderStatusVariant(status: OrderStatus): 'default' | 'secondary' | 'outline' | 'destructive' | 'sakura' {
  if (status === 'PAID') return 'sakura';
  if (status === 'COMPLETED') return 'secondary';
  if (status === 'CANCELLED') return 'destructive';
  return 'outline';
}

function deliveryModeLabel(mode: DeliveryMode) {
  const map: Record<DeliveryMode, string> = {
    DIGITAL: '纯数字',
    PHYSICAL: '纯实体',
    MIXED: '混合订单',
  };
  return map[mode] || mode;
}

function totalItemCount(order: OrderData) {
  return (order.items || []).reduce((sum, item) => sum + Number(item.quantity || 0), 0);
}

async function fetchOrders() {
  loading.value = true;
  try {
    const res = await adminApi.orderList({
      page: page.value,
      size: size.value,
      orderNo: filters.orderNo.trim() || undefined,
      status: filters.status !== 'ALL' ? filters.status : undefined,
      deliveryMode: filters.deliveryMode !== 'ALL' ? filters.deliveryMode : undefined,
    });
    orders.value = res.content || [];
    totalElements.value = res.totalElements || 0;
    totalPages.value = res.totalPages || 0;
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '加载订单列表失败');
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  page.value = 0;
  fetchOrders();
}

function handleReset() {
  filters.orderNo = '';
  filters.status = 'ALL';
  filters.deliveryMode = 'ALL';
  page.value = 0;
  fetchOrders();
}

function handleStatusFilterChange(val: unknown) {
  filters.status = String(val ?? 'ALL');
  page.value = 0;
  fetchOrders();
}

function handleDeliveryModeChange(val: unknown) {
  filters.deliveryMode = String(val ?? 'ALL');
  page.value = 0;
  fetchOrders();
}

async function openDetailSheet(order: OrderData) {
  activeOrder.value = order;
  detailSheetOpen.value = true;
  detailLoading.value = true;
  try {
    activeOrder.value = await adminApi.orderDetail(order.id);
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '加载订单详情失败');
  } finally {
    detailLoading.value = false;
  }
}

function openShipDialog(order: OrderData) {
  shipTarget.value = order;
  shipForm.trackingCompany = order.trackingCompany || '顺丰速运';
  shipForm.trackingNo = order.trackingNo || '';
  shipDialogOpen.value = true;
}

function generateDemoTrackingNo() {
  const preset = CARRIER_PRESETS.find((c) => c.name === shipForm.trackingCompany);
  const prefix = preset?.prefix || 'SK';
  const now = new Date();
  const stamp = `${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, '0')}${String(now.getDate()).padStart(2, '0')}`;
  const randomDigits = String(Math.floor(100000 + Math.random() * 900000));
  shipForm.trackingNo = `${prefix}${stamp}${randomDigits}`;
}

async function handleShipSubmit() {
  if (!shipTarget.value || shipping.value) return;
  const company = shipForm.trackingCompany.trim();
  const trackingNo = shipForm.trackingNo.trim();
  if (!company) {
    toast.warning('请选择或输入物流公司');
    return;
  }
  if (!trackingNo) {
    toast.warning('请填写物流单号');
    return;
  }
  shipping.value = true;
  try {
    const updated = await adminApi.orderShip(shipTarget.value.id, {
      trackingCompany: company,
      trackingNo,
    });
    toast.success(`订单 ${updated.orderNo} 已发货`);
    shipDialogOpen.value = false;
    if (activeOrder.value?.id === updated.id) {
      activeOrder.value = updated;
    }
    await fetchOrders();
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '订单发货失败');
  } finally {
    shipping.value = false;
  }
}

async function handleMarkCompleted(order: OrderData) {
  if (completingId.value === order.id) return;
  completingId.value = order.id;
  try {
    const updated = await adminApi.orderUpdateStatus(order.id, 'COMPLETED');
    toast.success(`订单 ${updated.orderNo} 已标记为完成`);
    if (activeOrder.value?.id === updated.id) {
      activeOrder.value = updated;
    }
    await fetchOrders();
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '更新订单状态失败');
  } finally {
    completingId.value = null;
  }
}

async function copyText(text: string, key: string, label: string) {
  try {
    await navigator.clipboard.writeText(text);
    copiedKey.value = key;
    toast.success(`${label}已复制`);
    window.setTimeout(() => {
      if (copiedKey.value === key) copiedKey.value = '';
    }, 1800);
  } catch {
    toast.error('复制失败，请手动选中复制');
  }
}

function goToPage(target: number) {
  if (target < 0 || target >= totalPages.value || target === page.value) return;
  page.value = target;
  fetchOrders();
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

function syncQueryFilters() {
  const qOrderNo = typeof route.query.orderNo === 'string' ? route.query.orderNo : '';
  const qStatus = typeof route.query.status === 'string' ? route.query.status : '';
  if (qOrderNo) filters.orderNo = qOrderNo;
  if (['UNPAID', 'PAID', 'SHIPPED', 'COMPLETED', 'CANCELLED'].includes(qStatus)) {
    filters.status = qStatus;
  }
}

watch(
  () => route.query,
  () => {
    syncQueryFilters();
    page.value = 0;
    fetchOrders();
  },
);

onMounted(() => {
  syncQueryFilters();
  fetchOrders();
});
</script>

<template>
  <div class="space-y-6">
    <!-- 页头 -->
    <div>
      <h1 class="font-serif text-2xl font-semibold tracking-tight text-foreground">
        订单管理
      </h1>
      <p class="mt-1 text-sm text-muted-foreground tabular-nums">
        共 {{ totalElements.toLocaleString('zh-CN') }} 笔订单，支持履约筛选、物流发货、激活码核验与状态流转追踪
      </p>
    </div>

    <!-- 筛选栏 -->
    <Card>
      <CardContent class="p-4">
        <form class="grid gap-3 md:grid-cols-12" @submit.prevent="handleSearch">
          <div class="relative md:col-span-4">
            <Search
              class="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
            />
            <Input
              v-model="filters.orderNo"
              placeholder="输入订单号搜索..."
              class="pl-9 font-mono text-sm"
            />
          </div>

          <div class="md:col-span-3">
            <Select :model-value="filters.status" @update:model-value="handleStatusFilterChange">
              <SelectTrigger>
                <SelectValue placeholder="全部状态" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">全部订单状态</SelectItem>
                <SelectItem value="UNPAID">待支付</SelectItem>
                <SelectItem value="PAID">待发货</SelectItem>
                <SelectItem value="SHIPPED">已发货</SelectItem>
                <SelectItem value="COMPLETED">已完成</SelectItem>
                <SelectItem value="CANCELLED">已取消</SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="md:col-span-3">
            <Select
              :model-value="filters.deliveryMode"
              @update:model-value="handleDeliveryModeChange"
            >
              <SelectTrigger>
                <SelectValue placeholder="全部履约模式" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">全部履约模式</SelectItem>
                <SelectItem value="DIGITAL">纯数字订单</SelectItem>
                <SelectItem value="PHYSICAL">纯实体订单</SelectItem>
                <SelectItem value="MIXED">混合订单</SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="flex items-center gap-2 md:col-span-2 md:justify-end">
            <Button type="submit" size="sm" class="flex-1 md:flex-none">
              查询
            </Button>
            <Button type="button" variant="outline" size="sm" @click="handleReset">
              <RotateCcw class="size-3.5" />
              <span>重置</span>
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>

    <!-- 订单列表 -->
    <Card>
      <CardContent class="p-0">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead class="pl-6">订单号</TableHead>
              <TableHead>买家与收货摘要</TableHead>
              <TableHead>履约模式</TableHead>
              <TableHead class="text-right">件数</TableHead>
              <TableHead class="text-right">实付金额</TableHead>
              <TableHead>状态</TableHead>
              <TableHead>物流单号</TableHead>
              <TableHead>下单时间</TableHead>
              <TableHead class="pr-6 text-right">操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <template v-if="loading">
              <TableRow v-for="i in 6" :key="i">
                <TableCell class="pl-6"><Skeleton class="h-4 w-36" /></TableCell>
                <TableCell><Skeleton class="h-4 w-40" /></TableCell>
                <TableCell><Skeleton class="h-5 w-16" /></TableCell>
                <TableCell><Skeleton class="ml-auto h-4 w-8" /></TableCell>
                <TableCell><Skeleton class="ml-auto h-4 w-16" /></TableCell>
                <TableCell><Skeleton class="h-5 w-14" /></TableCell>
                <TableCell><Skeleton class="h-4 w-28" /></TableCell>
                <TableCell><Skeleton class="h-4 w-24" /></TableCell>
                <TableCell class="pr-6"><Skeleton class="ml-auto h-8 w-28" /></TableCell>
              </TableRow>
            </template>

            <TableEmpty v-else-if="!orders.length" :colspan="9">
              暂无符合条件的订单记录
            </TableEmpty>

            <TableRow v-for="order in orders" v-else :key="order.id">
              <TableCell class="pl-6 font-mono text-xs font-medium text-foreground tabular-nums">
                {{ order.orderNo }}
              </TableCell>

              <TableCell>
                <div class="max-w-44">
                  <div class="truncate text-sm font-medium text-foreground">
                    {{ order.receiverName || '未填写收货人' }}
                    <span v-if="order.receiverPhone" class="ml-1 font-normal text-xs text-muted-foreground tabular-nums">
                      {{ order.receiverPhone }}
                    </span>
                  </div>
                  <div
                    class="truncate text-xs text-muted-foreground"
                    :title="order.receiverAddress"
                  >
                    {{ order.receiverAddress || (order.deliveryMode === 'DIGITAL' ? '数字商品免收货地址' : '-') }}
                  </div>
                </div>
              </TableCell>

              <TableCell>
                <Badge :variant="order.deliveryMode === 'DIGITAL' ? 'secondary' : 'outline'">
                  {{ deliveryModeLabel(order.deliveryMode) }}
                </Badge>
              </TableCell>

              <TableCell class="text-right tabular-nums">
                {{ totalItemCount(order) }} 件
              </TableCell>

              <TableCell class="text-right font-medium text-foreground tabular-nums">
                {{ formatCurrency(order.totalAmount) }}
              </TableCell>

              <TableCell>
                <Badge :variant="orderStatusVariant(order.status)">
                  {{ orderStatusLabel(order.status) }}
                </Badge>
              </TableCell>

              <TableCell>
                <div v-if="order.trackingNo" class="max-w-36">
                  <div class="truncate text-xs text-muted-foreground">
                    {{ order.trackingCompany || '快递物流' }}
                  </div>
                  <div class="truncate font-mono text-xs text-foreground tabular-nums">
                    {{ order.trackingNo }}
                  </div>
                </div>
                <span
                  v-else-if="order.deliveryMode === 'DIGITAL'"
                  class="text-xs text-muted-foreground"
                >
                  自动发码
                </span>
                <span v-else class="text-xs text-muted-foreground">-</span>
              </TableCell>

              <TableCell class="text-xs text-muted-foreground tabular-nums whitespace-nowrap">
                {{ formatDateTime(order.createdAt) }}
              </TableCell>

              <TableCell class="pr-6 text-right">
                <div class="flex items-center justify-end gap-1">
                  <Button variant="ghost" size="sm" @click="openDetailSheet(order)">
                    <Eye class="size-3.5" />
                    <span>详情</span>
                  </Button>
                  <Button
                    v-if="order.status === 'PAID'"
                    size="sm"
                    @click="openShipDialog(order)"
                  >
                    <Truck class="size-3.5" />
                    <span>发货</span>
                  </Button>
                  <Button
                    v-else-if="order.status === 'SHIPPED'"
                    variant="outline"
                    size="sm"
                    :disabled="completingId === order.id"
                    @click="handleMarkCompleted(order)"
                  >
                    <Loader2 v-if="completingId === order.id" class="size-3.5 animate-spin" />
                    <CheckCircle2 v-else class="size-3.5" />
                    <span>标记完成</span>
                  </Button>
                </div>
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
            共 {{ totalElements.toLocaleString('zh-CN') }} 条订单，当前第 {{ page + 1 }} / {{ Math.max(totalPages, 1) }} 页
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

    <!-- 订单详情侧边抽屉 -->
    <Sheet v-model:open="detailSheetOpen">
      <SheetContent side="right" class="w-full overflow-y-auto sm:max-w-xl">
        <SheetHeader class="text-left">
          <div class="flex flex-wrap items-center gap-2 pr-8">
            <SheetTitle class="font-mono text-base tabular-nums">
              {{ activeOrder?.orderNo || '订单详情' }}
            </SheetTitle>
            <Badge v-if="activeOrder" :variant="orderStatusVariant(activeOrder.status)">
              {{ orderStatusLabel(activeOrder.status) }}
            </Badge>
            <Badge v-if="activeOrder" variant="outline">
              {{ deliveryModeLabel(activeOrder.deliveryMode) }}
            </Badge>
          </div>
          <SheetDescription>
            查看收货与物流详情、商品清单、数字激活码及状态流转时间线
          </SheetDescription>
        </SheetHeader>

        <div v-if="detailLoading && !activeOrder" class="mt-4 space-y-4">
          <Skeleton class="h-24 w-full" />
          <Skeleton class="h-36 w-full" />
          <Skeleton class="h-32 w-full" />
        </div>

        <div v-else-if="activeOrder" class="mt-2 space-y-5 pb-4">
          <!-- 金额与时间概览 -->
          <div class="grid grid-cols-2 gap-3 rounded-lg border border-border bg-muted/35 p-3.5 text-sm">
            <div>
              <div class="text-xs text-muted-foreground">订单实付总额</div>
              <div class="mt-1 text-lg font-semibold text-primary tabular-nums">
                {{ formatCurrency(activeOrder.totalAmount) }}
              </div>
            </div>
            <div>
              <div class="text-xs text-muted-foreground">下单时间</div>
              <div class="mt-1 font-medium text-foreground tabular-nums">
                {{ formatDateTime(activeOrder.createdAt) }}
              </div>
            </div>
            <div>
              <div class="text-xs text-muted-foreground">支付时间</div>
              <div class="mt-0.5 text-xs text-foreground tabular-nums">
                {{ formatDateTime(activeOrder.paidAt) }}
              </div>
            </div>
            <div>
              <div class="text-xs text-muted-foreground">发货 / 完成时间</div>
              <div class="mt-0.5 text-xs text-foreground tabular-nums">
                {{ formatDateTime(activeOrder.completedAt || activeOrder.shippedAt) }}
              </div>
            </div>
          </div>

          <!-- 收货与物流信息 -->
          <div class="space-y-3 rounded-lg border border-border p-4">
            <div class="flex items-center gap-2 text-sm font-semibold text-foreground">
              <MapPin class="size-4 text-primary" />
              <span>收货与物流信息</span>
            </div>
            <div class="space-y-1.5 text-sm">
              <div class="flex justify-between gap-4">
                <span class="shrink-0 text-muted-foreground">收货人</span>
                <span class="text-right font-medium text-foreground">
                  {{ activeOrder.receiverName || '-' }}
                  <span v-if="activeOrder.receiverPhone" class="ml-1.5 font-normal text-muted-foreground tabular-nums">
                    {{ activeOrder.receiverPhone }}
                  </span>
                </span>
              </div>
              <div class="flex justify-between gap-4">
                <span class="shrink-0 text-muted-foreground">收货地址</span>
                <span class="text-right text-foreground">
                  {{ activeOrder.receiverAddress || '数字商品无需物流收货地址' }}
                </span>
              </div>
              <Separator v-if="activeOrder.trackingNo" class="my-2" />
              <div v-if="activeOrder.trackingNo" class="flex items-center justify-between gap-4">
                <span class="shrink-0 text-muted-foreground">物流信息</span>
                <div class="flex items-center gap-2">
                  <span class="text-xs text-muted-foreground">{{ activeOrder.trackingCompany }}</span>
                  <span class="font-mono text-xs font-medium text-foreground tabular-nums">
                    {{ activeOrder.trackingNo }}
                  </span>
                  <Button
                    variant="ghost"
                    size="icon"
                    class="size-6"
                    aria-label="复制物流单号"
                    @click="copyText(activeOrder.trackingNo!, 'tracking', '物流单号')"
                  >
                    <Check v-if="copiedKey === 'tracking'" class="size-3.5 text-primary" />
                    <Copy v-else class="size-3.5" />
                  </Button>
                </div>
              </div>
            </div>
          </div>

          <!-- 商品明细与数字激活码 -->
          <div class="space-y-3">
            <div class="text-sm font-semibold text-foreground">
              商品明细 ({{ totalItemCount(activeOrder) }} 件)
            </div>
            <div class="divide-y divide-border rounded-lg border border-border">
              <div
                v-for="item in activeOrder.items"
                :key="item.id"
                class="space-y-2.5 p-3.5"
              >
                <div class="flex items-start gap-3">
                  <img
                    v-if="item.productImage"
                    :src="resolveAssetUrl(item.productImage)"
                    :alt="item.productName"
                    class="size-12 shrink-0 rounded-md border border-border object-cover bg-muted"
                  />
                  <div
                    v-else
                    class="flex size-12 shrink-0 items-center justify-center rounded-md border border-border bg-muted text-xs text-muted-foreground"
                  >
                    无图
                  </div>
                  <div class="min-w-0 flex-1">
                    <div class="truncate text-sm font-medium text-foreground">
                      {{ item.productName }}
                    </div>
                    <div class="mt-1 flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
                      <Badge variant="outline" class="h-5 px-1.5 text-[11px]">
                        {{ item.deliveryType === 'DIGITAL' ? '数字发码' : '实体物流' }}
                      </Badge>
                      <span class="tabular-nums">
                        {{ formatCurrency(item.salePrice) }} × {{ item.quantity }}
                      </span>
                    </div>
                  </div>
                  <div class="shrink-0 text-sm font-semibold text-foreground tabular-nums">
                    {{ formatCurrency(item.subtotal) }}
                  </div>
                </div>

                <!-- 数字激活码块 -->
                <div
                  v-if="item.digitalCode"
                  class="flex items-center justify-between gap-2 rounded-md border border-border bg-secondary/45 px-3 py-2"
                >
                  <div class="flex min-w-0 items-center gap-2">
                    <KeyRound class="size-3.5 shrink-0 text-primary" />
                    <span class="truncate font-mono text-xs font-medium text-foreground tabular-nums">
                      {{ item.digitalCode }}
                    </span>
                  </div>
                  <Button
                    variant="ghost"
                    size="sm"
                    class="h-7 shrink-0 px-2 text-xs text-primary"
                    @click="copyText(item.digitalCode!, `code-${item.id}`, '激活码')"
                  >
                    <Check v-if="copiedKey === `code-${item.id}`" class="size-3.5" />
                    <Copy v-else class="size-3.5" />
                    <span>{{ copiedKey === `code-${item.id}` ? '已复制' : '复制激活码' }}</span>
                  </Button>
                </div>
              </div>
            </div>
          </div>

          <!-- 状态流转时间线 -->
          <div class="space-y-3">
            <div class="text-sm font-semibold text-foreground">状态流转记录</div>
            <div
              v-if="detailLoading"
              class="space-y-2"
            >
              <Skeleton class="h-10 w-full" />
              <Skeleton class="h-10 w-full" />
            </div>
            <div
              v-else-if="!activeOrder.statusLogs?.length"
              class="rounded-lg border border-border p-4 text-center text-xs text-muted-foreground"
            >
              暂无状态流转日志
            </div>
            <ol v-else class="relative ml-2.5 space-y-4 border-l border-border pl-5">
              <li
                v-for="(log, idx) in activeOrder.statusLogs"
                :key="log.id"
                class="relative"
              >
                <span
                  :class="[
                    'absolute top-1.5 -left-[25px] size-2.5 rounded-full border-2 border-card',
                    idx === 0 ? 'bg-primary' : 'bg-muted-foreground/50',
                  ]"
                />
                <div class="flex flex-wrap items-center justify-between gap-2">
                  <span class="text-sm font-medium text-foreground">
                    <template v-if="log.fromStatus">
                      {{ orderStatusLabel(log.fromStatus) }} → {{ orderStatusLabel(log.toStatus) }}
                    </template>
                    <template v-else>
                      {{ orderStatusLabel(log.toStatus) }}
                    </template>
                  </span>
                  <span class="text-xs text-muted-foreground tabular-nums">
                    {{ formatDateTime(log.createdAt) }}
                  </span>
                </div>
                <p v-if="log.note" class="mt-1 text-xs text-muted-foreground">
                  {{ log.note }}
                </p>
              </li>
            </ol>
          </div>

          <!-- 抽屉快捷操作 -->
          <div
            v-if="activeOrder.status === 'PAID' || activeOrder.status === 'SHIPPED'"
            class="flex items-center justify-end gap-2 border-t border-border pt-4"
          >
            <Button
              v-if="activeOrder.status === 'PAID'"
              @click="openShipDialog(activeOrder)"
            >
              <Truck class="size-4" />
              <span>填写物流发货</span>
            </Button>
            <Button
              v-else-if="activeOrder.status === 'SHIPPED'"
              :disabled="completingId === activeOrder.id"
              @click="handleMarkCompleted(activeOrder)"
            >
              <Loader2 v-if="completingId === activeOrder.id" class="size-4 animate-spin" />
              <CheckCircle2 v-else class="size-4" />
              <span>标记订单完成</span>
            </Button>
          </div>
        </div>
      </SheetContent>
    </Sheet>

    <!-- 填写物流发货弹窗 -->
    <Dialog v-model:open="shipDialogOpen">
      <DialogContent class="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>填写物流发货</DialogTitle>
          <DialogDescription>
            为订单 <span class="font-mono text-foreground">{{ shipTarget?.orderNo }}</span> 录入快递公司与运单号，提交后订单将更新为已发货状态。
          </DialogDescription>
        </DialogHeader>

        <form class="space-y-4 py-2" @submit.prevent="handleShipSubmit">
          <div class="space-y-2">
            <Label>常用物流公司</Label>
            <Select v-model="shipForm.trackingCompany">
              <SelectTrigger>
                <SelectValue placeholder="选择物流公司" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem
                  v-for="carrier in CARRIER_PRESETS"
                  :key="carrier.name"
                  :value="carrier.name"
                >
                  {{ carrier.name }}
                </SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="space-y-2">
            <Label for="ship-company-input">或手动填写物流公司名称 *</Label>
            <Input
              id="ship-company-input"
              v-model="shipForm.trackingCompany"
              placeholder="例如：顺丰速运 / EMS"
              required
            />
          </div>

          <div class="space-y-2">
            <div class="flex items-center justify-between">
              <Label for="ship-tracking-no">物流单号 *</Label>
              <Button
                type="button"
                variant="ghost"
                size="sm"
                class="h-7 px-2 text-xs text-primary"
                @click="generateDemoTrackingNo"
              >
                <Sparkles class="size-3.5" />
                <span>生成运单号</span>
              </Button>
            </div>
            <Input
              id="ship-tracking-no"
              v-model="shipForm.trackingNo"
              placeholder="输入快递运单号"
              class="font-mono tabular-nums"
              required
            />
          </div>

          <DialogFooter class="pt-2">
            <Button
              type="button"
              variant="outline"
              :disabled="shipping"
              @click="shipDialogOpen = false"
            >
              取消
            </Button>
            <Button type="submit" :disabled="shipping">
              <Loader2 v-if="shipping" class="size-4 animate-spin" />
              <Truck v-else class="size-4" />
              <span>{{ shipping ? '提交中...' : '确认发货' }}</span>
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  </div>
</template>
