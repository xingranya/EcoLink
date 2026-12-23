<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  ArrowLeft,
  Check,
  CheckCircle2,
  Copy,
  CreditCard,
  KeyRound,
  MapPin,
  Package,
  ShieldCheck,
  Smartphone,
  Wallet,
} from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import { orderApi, resolveAssetUrl } from '@/api';
import { useToastStore } from '@/stores/toast';
import type { DeliveryMode, OrderData } from '@/types/api';

const route = useRoute();
const router = useRouter();
const toast = useToastStore();

const loading = ref(true);
const paying = ref(false);
const order = ref<OrderData | null>(null);
const selectedChannel = ref('微信支付');
const copiedItemId = ref<number | null>(null);

const payChannels = [
  {
    id: '微信支付',
    title: '微信支付',
    desc: '推荐使用，支持实时确认到账',
    icon: Smartphone,
  },
  {
    id: '支付宝',
    title: '支付宝',
    desc: '支持扫码或快捷余额支付',
    icon: CreditCard,
  },
  {
    id: '樱绘阁余额',
    title: '樱绘阁余额支付',
    desc: '使用馆内储值余额一键完成结算',
    icon: Wallet,
  },
];

const orderId = computed(() => Number(route.params.id));

const digitalItemsWithCode = computed(() =>
  (order.value?.items || []).filter((item) => Boolean(item.digitalCode)),
);

const hasPhysicalItems = computed(() =>
  (order.value?.items || []).some((item) => item.deliveryType === 'PHYSICAL'),
);

const isPaidOrDone = computed(() =>
  Boolean(order.value && ['PAID', 'SHIPPED', 'COMPLETED'].includes(order.value.status)),
);

function deliveryModeLabel(mode: DeliveryMode) {
  switch (mode) {
    case 'DIGITAL':
      return '数字自动发码';
    case 'MIXED':
      return '数字发码 + 实体物流';
    default:
      return '实体物流包邮';
  }
}

async function loadOrder(id: number) {
  if (!Number.isFinite(id) || id <= 0) {
    order.value = null;
    loading.value = false;
    return;
  }
  loading.value = true;
  try {
    order.value = await orderApi.detail(id);
  } catch (err: any) {
    order.value = null;
    toast.error(err?.message || '获取订单信息失败');
  } finally {
    loading.value = false;
  }
}

async function handlePay() {
  if (!order.value || order.value.status !== 'UNPAID') return;
  paying.value = true;
  try {
    const updated = await orderApi.pay(order.value.id, selectedChannel.value);
    order.value = updated;
    const hasCodes = updated.items.some((i) => Boolean(i.digitalCode));
    toast.success(hasCodes ? '支付成功，数字激活码已自动发放' : '支付成功，已通知仓库打包发货');
  } catch (err: any) {
    toast.error(err?.message || '支付失败，请重试');
  } finally {
    paying.value = false;
  }
}

async function copyCode(itemId: number, code: string) {
  try {
    await navigator.clipboard.writeText(code);
    copiedItemId.value = itemId;
    toast.success('激活码已复制到剪贴板');
    window.setTimeout(() => {
      if (copiedItemId.value === itemId) copiedItemId.value = null;
    }, 2000);
  } catch {
    toast.error('复制失败，请手动选中复制');
  }
}

watch(
  orderId,
  (id) => {
    loadOrder(id);
  },
  { immediate: true },
);
</script>

<template>
  <div class="bg-sakura-paper flex-1">
    <div class="mx-auto flex max-w-4xl flex-col gap-6 px-4 py-8 sm:px-6">
      <div class="flex items-center justify-between gap-3">
        <Button variant="ghost" size="sm" class="gap-1.5 text-muted-foreground" @click="router.push('/orders')">
          <ArrowLeft class="size-4" />
          <span>返回我的订单</span>
        </Button>
      </div>

      <!-- 加载态 -->
      <div v-if="loading" class="flex flex-col gap-4">
        <Skeleton class="h-32 w-full rounded-2xl" />
        <Skeleton class="h-56 w-full rounded-2xl" />
      </div>

      <!-- 订单不存在 -->
      <div
        v-else-if="!order"
        class="flex flex-col items-center justify-center gap-3 rounded-2xl border border-dashed border-border bg-card/85 px-6 py-16 text-center"
      >
        <p class="font-serif text-xl font-semibold text-foreground">未找到该订单</p>
        <p class="text-sm text-muted-foreground">订单可能已被取消或不存在</p>
        <Button variant="outline" @click="router.push('/orders')">查看我的订单</Button>
      </div>

      <!-- 订单已取消 -->
      <Card v-else-if="order.status === 'CANCELLED'" class="border-border/85 bg-card">
        <CardContent class="flex flex-col items-center gap-4 py-12 text-center">
          <Badge variant="outline">订单已取消</Badge>
          <h1 class="font-serif text-2xl font-semibold text-foreground">该订单已取消，无需支付</h1>
          <p class="text-sm text-muted-foreground tabular-nums">订单编号：{{ order.orderNo }}</p>
          <div class="flex items-center gap-3 pt-2">
            <Button variant="outline" @click="router.push('/orders')">查看订单列表</Button>
            <Button @click="router.push('/search')">继续选购</Button>
          </div>
        </CardContent>
      </Card>

      <!-- 支付成功交付结果页 -->
      <template v-else-if="isPaidOrDone">
        <Card class="border-primary/35 bg-card">
          <CardContent class="flex flex-col gap-6 p-6 sm:p-8">
            <div class="flex flex-col items-center gap-3 text-center">
              <span class="flex size-12 items-center justify-center rounded-full bg-secondary text-primary">
                <CheckCircle2 class="size-6" />
              </span>
              <div class="flex flex-col gap-1">
                <h1 class="font-serif text-2xl font-semibold text-foreground">
                  {{
                    digitalItemsWithCode.length > 0
                      ? '数字激活码已自动发放'
                      : '支付成功，已通知仓库打包发货'
                  }}
                </h1>
                <p class="text-sm text-muted-foreground tabular-nums">
                  订单编号 {{ order.orderNo }} · 实付金额 ¥{{ Number(order.totalAmount).toFixed(2) }}
                </p>
              </div>
            </div>

            <!-- 数字激活码交付清单 -->
            <div v-if="digitalItemsWithCode.length > 0" class="flex flex-col gap-3">
              <div class="flex items-center justify-between">
                <span class="inline-flex items-center gap-1.5 text-sm font-medium text-foreground">
                  <KeyRound class="size-4 text-primary" />
                  <span>您的正版数字激活码</span>
                </span>
                <span class="text-xs text-muted-foreground">已同步归档至个人激活码库</span>
              </div>

              <div class="flex flex-col gap-2.5">
                <div
                  v-for="item in digitalItemsWithCode"
                  :key="item.id"
                  class="flex flex-col gap-3 rounded-xl border border-primary/25 bg-secondary/45 p-4 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div class="flex flex-col gap-1 min-w-0">
                    <span class="text-sm font-medium text-foreground truncate">{{ item.productName }}</span>
                    <code class="font-mono text-sm font-semibold tracking-wide text-primary select-all break-all">
                      {{ item.digitalCode }}
                    </code>
                  </div>

                  <Button
                    size="sm"
                    variant="default"
                    class="shrink-0 gap-1.5"
                    @click="copyCode(item.id, item.digitalCode!)"
                  >
                    <Check v-if="copiedItemId === item.id" class="size-3.5" />
                    <Copy v-else class="size-3.5" />
                    <span>{{ copiedItemId === item.id ? '已复制' : '一键复制' }}</span>
                  </Button>
                </div>
              </div>
            </div>

            <!-- 实体物流提示 -->
            <div
              v-if="hasPhysicalItems"
              class="flex items-start gap-3 rounded-xl border border-border/80 bg-muted/50 p-4 text-sm"
            >
              <Package class="mt-0.5 size-4 shrink-0 text-primary" />
              <div class="flex flex-col gap-1">
                <span class="font-medium text-foreground">实体周边已通知仓库打包</span>
                <span class="text-xs text-muted-foreground">
                  收货人：{{ order.receiverName }}（<span class="tabular-nums">{{ order.receiverPhone }}</span>）· {{ order.receiverAddress }}
                </span>
              </div>
            </div>

            <div class="flex flex-wrap items-center justify-center gap-3 pt-2">
              <Button variant="outline" @click="router.push('/orders')">前往我的订单</Button>
              <Button
                v-if="digitalItemsWithCode.length > 0"
                @click="router.push({ path: '/profile', query: { tab: 'codes' } })"
              >
                打开我的激活码库
              </Button>
              <Button v-else @click="router.push('/search')">继续逛逛馆藏</Button>
            </div>
          </CardContent>
        </Card>
      </template>

      <!-- 待支付收银台 -->
      <template v-else>
        <!-- 订单概览 -->
        <Card class="border-border/85 bg-card">
          <CardHeader class="flex flex-row flex-wrap items-center justify-between gap-3 pb-4">
            <div class="flex flex-col gap-1">
              <CardTitle class="font-serif text-xl">确认支付</CardTitle>
              <p class="text-xs text-muted-foreground tabular-nums">订单编号：{{ order.orderNo }}</p>
            </div>
            <div class="flex items-baseline gap-2 tabular-nums">
              <span class="text-xs text-muted-foreground">应付金额</span>
              <span class="font-serif text-2xl font-semibold text-primary">
                ¥{{ Number(order.totalAmount).toFixed(2) }}
              </span>
            </div>
          </CardHeader>

          <CardContent class="flex flex-col gap-5">
            <div class="flex flex-wrap items-center gap-2 text-xs">
              <Badge variant="sakura">{{ deliveryModeLabel(order.deliveryMode) }}</Badge>
              <span v-if="order.deliveryMode !== 'PHYSICAL'" class="text-muted-foreground">
                支付完成后将立即自动派发正版激活码
              </span>
            </div>

            <!-- 收货信息（含实体商品时显示） -->
            <div
              v-if="hasPhysicalItems && order.receiverAddress"
              class="flex items-start gap-2.5 rounded-xl border border-border/80 bg-muted/40 p-3.5 text-xs"
            >
              <MapPin class="mt-0.5 size-4 shrink-0 text-primary" />
              <div class="flex flex-col gap-0.5">
                <span class="font-medium text-foreground">
                  {{ order.receiverName }} <span class="tabular-nums text-muted-foreground">{{ order.receiverPhone }}</span>
                </span>
                <span class="text-muted-foreground">{{ order.receiverAddress }}</span>
              </div>
            </div>

            <!-- 商品清单 -->
            <div class="flex flex-col gap-2.5">
              <div
                v-for="item in order.items"
                :key="item.id"
                class="flex items-center justify-between gap-3 rounded-xl border border-border/70 bg-background/60 p-3"
              >
                <div class="flex items-center gap-3 min-w-0">
                  <img
                    :src="resolveAssetUrl(item.productImage)"
                    :alt="item.productName"
                    class="h-12 w-18 shrink-0 rounded-md object-cover bg-muted"
                  />
                  <div class="flex min-w-0 flex-col gap-0.5">
                    <span class="truncate text-sm font-medium text-foreground">{{ item.productName }}</span>
                    <div class="flex items-center gap-2 text-xs text-muted-foreground tabular-nums">
                      <span>{{ item.deliveryType === 'DIGITAL' ? '数字发码' : '实体包邮' }}</span>
                      <span>×{{ item.quantity }}</span>
                    </div>
                  </div>
                </div>
                <span class="shrink-0 text-sm font-semibold text-foreground tabular-nums">
                  ¥{{ Number(item.subtotal).toFixed(2) }}
                </span>
              </div>
            </div>

            <Separator />

            <!-- 支付渠道选择 -->
            <div class="flex flex-col gap-3">
              <h2 class="text-sm font-medium text-foreground">选择支付方式</h2>
              <div class="grid gap-3 sm:grid-cols-3">
                <button
                  v-for="ch in payChannels"
                  :key="ch.id"
                  type="button"
                  class="flex flex-col gap-2 rounded-xl border p-4 text-left transition-colors cursor-pointer"
                  :class="
                    selectedChannel === ch.id
                      ? 'border-primary bg-secondary/50'
                      : 'border-border/80 bg-background/60 hover:border-primary/40'
                  "
                  @click="selectedChannel = ch.id"
                >
                  <div class="flex items-center justify-between">
                    <component :is="ch.icon" class="size-5 text-primary" />
                    <span
                      class="flex size-4 items-center justify-center rounded-full border"
                      :class="selectedChannel === ch.id ? 'border-primary bg-primary text-primary-foreground' : 'border-border'"
                    >
                      <Check v-if="selectedChannel === ch.id" class="size-3" />
                    </span>
                  </div>
                  <span class="text-sm font-medium text-foreground">{{ ch.title }}</span>
                  <span class="text-xs text-muted-foreground">{{ ch.desc }}</span>
                </button>
              </div>
            </div>

            <div class="flex flex-wrap items-center justify-between gap-4 pt-2">
              <span class="inline-flex items-center gap-1.5 text-xs text-muted-foreground">
                <ShieldCheck class="size-4 text-primary" />
                <span>支付完成后立即自动发码或安排发货</span>
              </span>

              <Button size="lg" class="min-w-44 gap-2" :disabled="paying" @click="handlePay">
                <span>{{ paying ? '支付处理中...' : `立即支付 ¥${Number(order.totalAmount).toFixed(2)}` }}</span>
              </Button>
            </div>
          </CardContent>
        </Card>
      </template>
    </div>
  </div>
</template>
