<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import {
  Check,
  ChevronDown,
  ChevronUp,
  Copy,
  KeyRound,
  Package,
  Star,
  Truck,
} from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Textarea } from '@/components/ui/textarea';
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
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { orderApi, productApi, resolveAssetUrl } from '@/api';
import { useToastStore } from '@/stores/toast';
import type { DeliveryMode, OrderData, OrderItemData, OrderStatus } from '@/types/api';

const router = useRouter();
const toast = useToastStore();

const activeStatus = ref<string>('ALL');
const loading = ref(true);
const orders = ref<OrderData[]>([]);
const expandedLogIds = ref<number[]>([]);
const copiedKeyId = ref<number | null>(null);

const cancelTarget = ref<OrderData | null>(null);
const confirmingOrderId = ref<number | null>(null);

const reviewDialogOpen = ref(false);
const reviewTarget = ref<OrderItemData | null>(null);
const reviewForm = reactive({
  rating: 5,
  content: '',
});
const submittingReview = ref(false);

const statusTabs = [
  { value: 'ALL', label: '全部订单' },
  { value: 'UNPAID', label: '待支付' },
  { value: 'PAID', label: '待发货' },
  { value: 'SHIPPED', label: '已发货' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'CANCELLED', label: '已取消' },
];

const progressSteps: Array<{ key: OrderStatus; label: string }> = [
  { key: 'UNPAID', label: '待支付' },
  { key: 'PAID', label: '已支付' },
  { key: 'SHIPPED', label: '已发货' },
  { key: 'COMPLETED', label: '已完成' },
];

function statusLabel(status: OrderStatus) {
  switch (status) {
    case 'UNPAID':
      return '待支付';
    case 'PAID':
      return '待发货';
    case 'SHIPPED':
      return '已发货';
    case 'COMPLETED':
      return '已完成';
    case 'CANCELLED':
      return '已取消';
  }
}

function statusBadgeVariant(status: OrderStatus): 'default' | 'secondary' | 'outline' | 'destructive' | 'sakura' {
  switch (status) {
    case 'UNPAID':
      return 'sakura';
    case 'PAID':
    case 'SHIPPED':
      return 'default';
    case 'COMPLETED':
      return 'secondary';
    case 'CANCELLED':
      return 'outline';
  }
}

function deliveryModeLabel(mode: DeliveryMode) {
  switch (mode) {
    case 'DIGITAL':
      return '数字发码';
    case 'MIXED':
      return '混合履约';
    default:
      return '实体物流';
  }
}

function stepIndex(status: OrderStatus) {
  switch (status) {
    case 'UNPAID':
      return 0;
    case 'PAID':
      return 1;
    case 'SHIPPED':
      return 2;
    case 'COMPLETED':
      return 3;
    default:
      return -1;
  }
}

function formatDateTime(value?: string | null) {
  if (!value) return '-';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
}

function toggleLogs(orderId: number) {
  if (expandedLogIds.value.includes(orderId)) {
    expandedLogIds.value = expandedLogIds.value.filter((id) => id !== orderId);
  } else {
    expandedLogIds.value = [...expandedLogIds.value, orderId];
  }
}

async function fetchOrders() {
  loading.value = true;
  try {
    const statusParam = activeStatus.value === 'ALL' ? undefined : activeStatus.value;
    orders.value = await orderApi.list(statusParam);
  } catch (err: any) {
    orders.value = [];
    toast.error(err?.message || '获取订单列表失败');
  } finally {
    loading.value = false;
  }
}

async function handleConfirmCancel() {
  if (!cancelTarget.value) return;
  const target = cancelTarget.value;
  cancelTarget.value = null;
  try {
    await orderApi.cancel(target.id);
    toast.info(`订单 ${target.orderNo} 已取消`);
    await fetchOrders();
  } catch (err: any) {
    toast.error(err?.message || '取消订单失败');
  }
}

async function handleConfirmReceive(order: OrderData) {
  confirmingOrderId.value = order.id;
  try {
    await orderApi.confirm(order.id);
    toast.success('已确认收货，订单完成');
    await fetchOrders();
  } catch (err: any) {
    toast.error(err?.message || '确认收货失败');
  } finally {
    confirmingOrderId.value = null;
  }
}

async function copyCode(itemId: number, code: string) {
  try {
    await navigator.clipboard.writeText(code);
    copiedKeyId.value = itemId;
    toast.success('激活码已复制');
    window.setTimeout(() => {
      if (copiedKeyId.value === itemId) copiedKeyId.value = null;
    }, 2000);
  } catch {
    toast.error('复制失败，请手动选中复制');
  }
}

function openReviewDialog(item: OrderItemData) {
  reviewTarget.value = item;
  reviewForm.rating = 5;
  reviewForm.content = '';
  reviewDialogOpen.value = true;
}

async function handleSubmitReview() {
  if (!reviewTarget.value) return;
  const content = reviewForm.content.trim();
  if (!content) {
    toast.warning('请输入评价内容');
    return;
  }
  submittingReview.value = true;
  try {
    await productApi.createReview(reviewTarget.value.productId, {
      rating: reviewForm.rating,
      content,
    });
    toast.success('评价已发布，感谢分享');
    reviewDialogOpen.value = false;
  } catch (err: any) {
    toast.error(err?.message || '提交评价失败');
  } finally {
    submittingReview.value = false;
  }
}

watch(activeStatus, () => {
  fetchOrders();
});

onMounted(() => {
  fetchOrders();
});
</script>

<template>
  <div class="bg-sakura-paper flex-1">
    <div class="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-8 sm:px-6 lg:px-8">
      <!-- 顶部标题与状态筛选 -->
      <div class="flex flex-col gap-4 border-b border-border/80 pb-5 md:flex-row md:items-end md:justify-between">
        <div class="flex flex-col gap-1">
          <h1 class="font-serif text-2xl font-semibold text-foreground sm:text-3xl">我的订单</h1>
          <p class="text-sm text-muted-foreground">查看订单状态、物流单号与已发放的数字激活码</p>
        </div>

        <Tabs v-model="activeStatus">
          <TabsList class="flex flex-wrap h-auto">
            <TabsTrigger v-for="tab in statusTabs" :key="tab.value" :value="tab.value">
              {{ tab.label }}
            </TabsTrigger>
          </TabsList>
        </Tabs>
      </div>

      <!-- 加载中 -->
      <div v-if="loading" class="flex flex-col gap-4">
        <Skeleton v-for="i in 3" :key="i" class="h-48 w-full rounded-2xl" />
      </div>

      <!-- 空状态 -->
      <div
        v-else-if="orders.length === 0"
        class="flex flex-col items-center justify-center gap-3 rounded-2xl border border-dashed border-border bg-card/85 px-6 py-16 text-center"
      >
        <Package class="size-10 text-muted-foreground/70" />
        <div class="flex flex-col gap-1">
          <p class="font-serif text-lg font-semibold text-foreground">当前分类下暂无订单</p>
          <p class="text-sm text-muted-foreground">去探索精选正版游戏、番剧或官方手办吧</p>
        </div>
        <Button variant="outline" size="sm" class="mt-1" @click="router.push('/search')">浏览馆藏</Button>
      </div>

      <!-- 订单列表 -->
      <div v-else class="flex flex-col gap-4">
        <Card v-for="order in orders" :key="order.id" class="border-border/85 bg-card/95">
          <CardContent class="flex flex-col gap-4 p-5">
            <!-- 头部信息 -->
            <div class="flex flex-wrap items-center justify-between gap-3 border-b border-border/70 pb-3">
              <div class="flex flex-wrap items-center gap-2.5 text-xs">
                <span class="font-medium text-foreground tabular-nums">单号：{{ order.orderNo }}</span>
                <span class="text-muted-foreground tabular-nums">{{ formatDateTime(order.createdAt) }}</span>
                <Badge variant="outline" class="border-border/90 text-muted-foreground">
                  {{ deliveryModeLabel(order.deliveryMode) }}
                </Badge>
              </div>
              <Badge :variant="statusBadgeVariant(order.status)">
                {{ statusLabel(order.status) }}
              </Badge>
            </div>

            <!-- 订单进度条（非取消状态） -->
            <div v-if="order.status !== 'CANCELLED'" class="grid grid-cols-4 gap-2 py-1">
              <div
                v-for="(step, idx) in progressSteps"
                :key="step.key"
                class="flex flex-col gap-1.5"
              >
                <div
                  class="h-1.5 w-full rounded-full"
                  :class="idx <= stepIndex(order.status) ? 'bg-primary' : 'bg-muted'"
                />
                <span
                  class="text-[11px]"
                  :class="idx <= stepIndex(order.status) ? 'font-medium text-primary' : 'text-muted-foreground'"
                >
                  {{ step.label }}
                </span>
              </div>
            </div>

            <!-- 商品项列表 -->
            <div class="flex flex-col gap-3">
              <div
                v-for="item in order.items"
                :key="item.id"
                class="flex flex-col gap-3 rounded-xl border border-border/70 bg-background/60 p-3.5"
              >
                <div class="flex flex-wrap items-center justify-between gap-3">
                  <div class="flex items-center gap-3 min-w-0 flex-1">
                    <RouterLink :to="`/product/${item.productId}`" class="shrink-0 overflow-hidden rounded-lg bg-muted">
                      <img
                        :src="resolveAssetUrl(item.productImage)"
                        :alt="item.productName"
                        class="h-14 w-20 object-cover"
                      />
                    </RouterLink>
                    <div class="flex min-w-0 flex-col gap-1">
                      <RouterLink
                        :to="`/product/${item.productId}`"
                        class="truncate text-sm font-medium text-foreground hover:text-primary transition-colors"
                      >
                        {{ item.productName }}
                      </RouterLink>
                      <div class="flex flex-wrap items-center gap-2 text-xs text-muted-foreground tabular-nums">
                        <span>{{ item.deliveryType === 'DIGITAL' ? '数字发码' : '实体包邮' }}</span>
                        <span>¥{{ Number(item.salePrice).toFixed(2) }} × {{ item.quantity }}</span>
                      </div>
                    </div>
                  </div>

                  <div class="flex items-center gap-3">
                    <span class="text-sm font-semibold text-foreground tabular-nums">
                      ¥{{ Number(item.subtotal).toFixed(2) }}
                    </span>
                    <Button
                      v-if="order.status === 'COMPLETED'"
                      variant="outline"
                      size="sm"
                      class="h-7 gap-1 px-2.5 text-xs"
                      @click="openReviewDialog(item)"
                    >
                      <Star class="size-3" />
                      <span>去评价</span>
                    </Button>
                  </div>
                </div>

                <!-- 激活码直显区 -->
                <div
                  v-if="item.digitalCode"
                  class="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-primary/25 bg-secondary/45 px-3 py-2"
                >
                  <div class="flex items-center gap-2 min-w-0">
                    <KeyRound class="size-3.5 shrink-0 text-primary" />
                    <span class="text-xs text-muted-foreground shrink-0">激活码</span>
                    <code class="font-mono text-xs font-semibold text-primary select-all break-all">
                      {{ item.digitalCode }}
                    </code>
                  </div>
                  <Button
                    variant="secondary"
                    size="sm"
                    class="h-7 gap-1 px-2.5 text-xs"
                    @click="copyCode(item.id, item.digitalCode)"
                  >
                    <Check v-if="copiedKeyId === item.id" class="size-3" />
                    <Copy v-else class="size-3" />
                    <span>{{ copiedKeyId === item.id ? '已复制' : '复制' }}</span>
                  </Button>
                </div>
              </div>
            </div>

            <!-- 快递物流信息 -->
            <div
              v-if="order.trackingCompany || order.trackingNo"
              class="flex flex-wrap items-center gap-2 rounded-xl border border-border/75 bg-muted/45 px-3.5 py-2.5 text-xs"
            >
              <Truck class="size-4 text-primary shrink-0" />
              <span class="font-medium text-foreground">{{ order.trackingCompany || '快递物流' }}</span>
              <span class="text-muted-foreground tabular-nums">运单号：{{ order.trackingNo }}</span>
              <span v-if="order.receiverAddress" class="text-muted-foreground">
                · 收货地址：{{ order.receiverName }}（{{ order.receiverAddress }}）
              </span>
            </div>

            <Separator />

            <!-- 底部操作与金额 -->
            <div class="flex flex-wrap items-center justify-between gap-3">
              <div class="flex items-center gap-3">
                <Button
                  v-if="order.statusLogs && order.statusLogs.length > 0"
                  variant="ghost"
                  size="sm"
                  class="h-8 gap-1 px-2 text-xs text-muted-foreground"
                  @click="toggleLogs(order.id)"
                >
                  <span>流转记录（{{ order.statusLogs.length }}）</span>
                  <ChevronUp v-if="expandedLogIds.includes(order.id)" class="size-3.5" />
                  <ChevronDown v-else class="size-3.5" />
                </Button>
              </div>

              <div class="flex flex-wrap items-center gap-3">
                <div class="flex items-baseline gap-1.5 text-sm tabular-nums">
                  <span class="text-xs text-muted-foreground">实付总额</span>
                  <span class="font-serif text-lg font-semibold text-primary">
                    ¥{{ Number(order.totalAmount).toFixed(2) }}
                  </span>
                </div>

                <template v-if="order.status === 'UNPAID'">
                  <Button variant="outline" size="sm" @click="cancelTarget = order">取消订单</Button>
                  <Button size="sm" @click="router.push(`/payment/${order.id}`)">立即支付</Button>
                </template>

                <template v-else-if="order.status === 'SHIPPED'">
                  <Button
                    size="sm"
                    :disabled="confirmingOrderId === order.id"
                    @click="handleConfirmReceive(order)"
                  >
                    {{ confirmingOrderId === order.id ? '确认中...' : '确认收货' }}
                  </Button>
                </template>
              </div>
            </div>

            <!-- 状态流转记录展开区 -->
            <div
              v-if="expandedLogIds.includes(order.id) && order.statusLogs && order.statusLogs.length > 0"
              class="flex flex-col gap-2 rounded-xl border border-border/70 bg-muted/35 p-3.5 text-xs"
            >
              <div
                v-for="log in order.statusLogs"
                :key="log.id"
                class="flex flex-wrap items-center justify-between gap-2 border-b border-border/50 pb-1.5 last:border-b-0 last:pb-0"
              >
                <div class="flex items-center gap-2">
                  <Badge variant="outline" class="px-1.5 py-0 text-[10px]">
                    {{ statusLabel(log.toStatus) }}
                  </Badge>
                  <span class="text-foreground">{{ log.note || '状态更新' }}</span>
                </div>
                <span class="text-muted-foreground tabular-nums">{{ formatDateTime(log.createdAt) }}</span>
              </div>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>

    <!-- 取消订单二次确认 -->
    <AlertDialog :open="Boolean(cancelTarget)" @update:open="(val) => { if (!val) cancelTarget = null; }">
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle class="font-serif">取消订单</AlertDialogTitle>
          <AlertDialogDescription>
            确定要取消订单 {{ cancelTarget?.orderNo }} 吗？取消后库存将释放，无法再继续支付。
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel>再想想</AlertDialogCancel>
          <AlertDialogAction @click="handleConfirmCancel">确认取消</AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>

    <!-- 订单商品评价弹窗 -->
    <Dialog v-model:open="reviewDialogOpen">
      <DialogContent class="sm:max-w-md">
        <DialogHeader>
          <DialogTitle class="font-serif">发表商品评价</DialogTitle>
          <DialogDescription class="truncate">
            {{ reviewTarget?.productName }}
          </DialogDescription>
        </DialogHeader>

        <div class="flex flex-col gap-4 pt-2">
          <div class="flex items-center gap-2">
            <span class="text-sm text-muted-foreground">综合评分</span>
            <div class="flex items-center gap-1">
              <button
                v-for="s in 5"
                :key="s"
                type="button"
                class="p-0.5 cursor-pointer"
                :aria-label="`评 ${s} 星`"
                @click="reviewForm.rating = s"
              >
                <Star
                  class="size-5 transition-colors"
                  :class="s <= reviewForm.rating ? 'fill-primary text-primary' : 'text-muted-foreground/40'"
                />
              </button>
            </div>
            <span class="text-xs text-muted-foreground tabular-nums">{{ reviewForm.rating }}.0 分</span>
          </div>

          <Textarea
            v-model="reviewForm.content"
            rows="4"
            placeholder="分享你对这款正版作品的真实体验与评价..."
          />
        </div>

        <DialogFooter>
          <Button variant="outline" @click="reviewDialogOpen = false">取消</Button>
          <Button :disabled="submittingReview" @click="handleSubmitReview">
            {{ submittingReview ? '发布中...' : '发布评价' }}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  </div>
</template>
